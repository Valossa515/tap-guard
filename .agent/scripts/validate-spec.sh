#!/usr/bin/env bash
# validate-spec.sh — Validates TOON specification files against the SDD schemas
#
# Checks .spec.toon, .acceptance.toon and .contract.toon files for the
# structural rules defined in specs/*.schema.md: required blocks and fields,
# ID formats (FT-NNN, BR-NNN, AC-NNN), unique IDs, declared row counts,
# allowed enum values, and cross-file feature references.
#
# A feature spec may declare `feature.interface` (http, command, ui, library or
# background; default http). It decides how the `status` column of
# outputs.errors is checked: a 3-digit HTTP status, an integer exit code, or an
# outcome identifier (a result type or UI state).
#
# Files with Windows line endings (CRLF) are read the same as LF files.
#
# Usage:
#   bash validate-spec.sh <file-or-directory> [...]
#
# Examples:
#   bash validate-spec.sh specs/examples
#   bash validate-spec.sh .agent/specs/features/create-order.spec.toon

set -euo pipefail

# Lines of code and tests one pull request may carry (SDD artifacts excluded).
PR_LINE_BUDGET=500

[ "$#" -ge 1 ] || { echo "Usage: $0 <file-or-directory> [...]"; exit 2; }

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RESET='\033[0m'

ERRORS=0
FILES_CHECKED=0
KNOWN_FEATURE_IDS=""

fail() {
  # fail <file> <message>
  echo -e "  ${RED}✘${RESET} $1 — $2"
  ERRORS=$((ERRORS + 1))
}

warn() {
  echo -e "  ${YELLOW}⚠${RESET}  $1 — $2"
}

# Print the rows of every tabular array named <tbl> (columns still comma-joined).
table_rows() {
  # table_rows <file> <table-name>
  awk -v tbl="$2" '
    function ind(s) { match(s, /[^ ]/); return RSTART - 1 }
    { sub(/\r$/, "") }
    inTable {
      if ($0 ~ /^[ ]*$/ || $0 ~ /^[ ]*#/ || ind($0) <= tIndent) { inTable = 0 }
      else { row = $0; sub(/^[ ]*/, "", row); print row; next }
    }
    $0 ~ ("^[ ]*" tbl "\\[[0-9]+\\](\\{[^}]*\\})?:[ ]*$") {
      inTable = 1; tIndent = ind($0)
    }
  ' "$1"
}

# Every "name[N]{...}:" or "name[N]:" header must be followed by exactly N rows.
check_row_counts() {
  local file="$1" rel="$2"
  local mismatches
  mismatches=$(awk '
    function ind(s) { match(s, /[^ ]/); return RSTART - 1 }
    function flush() {
      if (inTable && rows != expected)
        printf "line %d: %s declares [%d] but has %d row(s)\n", tLine, tName, expected, rows
      inTable = 0
    }
    {
      sub(/\r$/, "")
      if (inTable) {
        if ($0 ~ /^[ ]*$/ || $0 ~ /^[ ]*#/ || ind($0) <= tIndent) flush()
        else { rows++; next }
      }
      if ($0 ~ /^[ ]*[A-Za-z0-9_-]+\[[0-9]+\](\{[^}]*\})?:[ ]*$/) {
        tIndent = ind($0); tLine = NR; rows = 0
        tName = $0; sub(/^[ ]*/, "", tName); sub(/\[.*/, "", tName)
        expected = $0; sub(/^[^[]*\[/, "", expected); sub(/\].*/, "", expected)
        expected = expected + 0
        inTable = 1
      }
    }
    END { flush() }
  ' "$file")

  if [ -n "$mismatches" ]; then
    while IFS= read -r m; do fail "$rel" "$m"; done <<< "$mismatches"
  fi
}

# check_ids <file> <rel> <table> <column-index> <pattern> <label>
# Validates format and uniqueness of an ID column in a tabular array.
check_ids() {
  local file="$1" rel="$2" tbl="$3" col="$4" pattern="$5" label="$6"
  local ids id
  ids=$(table_rows "$file" "$tbl" | cut -d',' -f"$col")
  [ -n "$ids" ] || return 0

  while IFS= read -r id; do
    id="${id%$'\r'}"
    if ! [[ $id =~ $pattern ]]; then
      fail "$rel" "$tbl: invalid $label id '$id' (expected pattern: $pattern)"
    fi
  done <<< "$ids"

  local dupes
  dupes=$(echo "$ids" | sort | uniq -d)
  if [ -n "$dupes" ]; then
    while IFS= read -r id; do
      fail "$rel" "$tbl: duplicate $label id '$id'"
    done <<< "$dupes"
  fi
}

# Lines of the file being validated, loaded once by validate_file without
# trailing carriage returns. Checks below run as bash builtins over this array
# instead of starting grep, sed or cut once per check: on Windows (Git Bash)
# each new process costs milliseconds, and a large spec folder took minutes.
FILE_LINES=()

load_lines() {
  mapfile -t FILE_LINES < "$1"
  # One element at a time: in Git Bash (bash 5.3), "${FILE_LINES[@]%$'\r'}"
  # does not remove the carriage return from an array filled by mapfile.
  local i
  for i in "${!FILE_LINES[@]}"; do
    FILE_LINES[i]=${FILE_LINES[i]%$'\r'}
  done
}

# has_line <regex>: true when any line of the current file matches.
has_line() {
  local line
  for line in "${FILE_LINES[@]}"; do
    [[ $line =~ $1 ]] && return 0
  done
  return 1
}

# first_value <key>: sets REPLY to the value after "<key>:" on the first
# indented line with that key, or to "". REPLY instead of $(...) because a
# command substitution starts a subshell.
first_value() {
  local line re="^[ ]+$1:[ ]*(.*)$"
  REPLY=""
  for line in "${FILE_LINES[@]}"; do
    if [[ $line =~ $re ]]; then
      REPLY="${BASH_REMATCH[1]}"
      return 0
    fi
  done
}

# first_line <regex>: sets REPLY to the first line that matches, or to "".
first_line() {
  local line
  REPLY=""
  for line in "${FILE_LINES[@]}"; do
    if [[ $line =~ $1 ]]; then
      REPLY="$line"
      return 0
    fi
  done
}

require_line() {
  # require_line <file> <rel> <regex> <message>
  has_line "$3" || fail "$2" "$4"
}

check_feature_ref() {
  local file="$1" rel="$2" ref
  first_value feature-ref
  ref="${REPLY// /}"
  if [ -z "$ref" ]; then
    fail "$rel" "missing 'feature-ref:' field"
    return
  fi
  if ! [[ $ref =~ ^FT-[0-9]+$ ]]; then
    fail "$rel" "feature-ref '$ref' is not a valid feature id (FT-NNN)"
    return
  fi
  # Cross-file check: only when we discovered feature specs alongside this file
  if [ -n "$KNOWN_FEATURE_IDS" ] && [[ $'\n'"$KNOWN_FEATURE_IDS"$'\n' != *$'\n'"$ref"$'\n'* ]]; then
    fail "$rel" "feature-ref '$ref' does not match any .spec.toon feature id found ($(echo "$KNOWN_FEATURE_IDS" | tr '\n' ' ' | sed 's/ $//'))"
  fi
}

validate_feature() {
  local file="$1" rel="$2"

  require_line "$file" "$rel" '^feature:' "missing 'feature:' block"
  require_line "$file" "$rel" '^[ ]+id:[ ]*FT-[0-9]+[ ]*$' "missing or invalid 'feature.id' (expected FT-NNN)"
  require_line "$file" "$rel" '^[ ]+name:[ ]*[^ ]' "missing 'feature.name'"
  require_line "$file" "$rel" '^requirement:' "missing 'requirement:' block"
  require_line "$file" "$rel" '^[ ]+summary:[ ]*[^ ]' "missing 'requirement.summary'"
  require_line "$file" "$rel" '^inputs\[[0-9]+\]\{' "missing 'inputs' tabular array"
  require_line "$file" "$rel" '^outputs:' "missing 'outputs:' block"
  require_line "$file" "$rel" '^[ ]+success:' "missing 'outputs.success'"
  require_line "$file" "$rel" '^[ ]+errors\[[0-9]+\]\{' "missing 'outputs.errors' tabular array"
  require_line "$file" "$rel" '^business-rules\[[0-9]+\]\{' "missing 'business-rules' tabular array"

  # inputs must declare name, type and required columns
  local inputs_header
  first_line '^inputs\[[0-9]+\]\{'
  inputs_header="$REPLY"
  if [ -n "$inputs_header" ]; then
    for col in name type required; do
      [[ $inputs_header =~ [{,]${col}[},] ]] || \
        fail "$rel" "inputs: missing required column '$col'"
    done
  fi

  # feature.interface is optional and defaults to http
  local iface check_status=1
  first_value interface
  iface="${REPLY// /}"
  [ -n "$iface" ] || iface="http"
  case "$iface" in
    http|command|ui|library|background) ;;
    *)
      fail "$rel" "invalid 'feature.interface' '$iface' (expected: http, command, ui, library or background)"
      check_status=0
      ;;
  esac

  # errors rows must have code, status and when (3 non-empty columns)
  local row
  while IFS= read -r row; do
    [ -n "$row" ] || continue
    row="${row%$'\r'}"
    local code status when
    IFS=',' read -r code status when _ <<< "$row"
    if [ -z "$code" ] || [ -z "$status" ] || [ -z "$when" ]; then
      fail "$rel" "errors: row '$row' must have code, status and when"
    fi
    [ "$check_status" -eq 1 ] || continue
    case "$iface" in
      http)
        [[ $status =~ ^[0-9]{3}$ ]] || \
          fail "$rel" "errors: '$code' has invalid HTTP status '$status'"
        ;;
      command)
        [[ $status =~ ^[0-9]+$ ]] || \
          fail "$rel" "errors: '$code' has invalid exit code '$status' (interface: command expects an integer)"
        ;;
      *)
        [[ $status =~ ^[A-Za-z][A-Za-z0-9_.-]*$ ]] || \
          fail "$rel" "errors: '$code' has invalid outcome '$status' (interface: $iface expects an identifier such as a result type or UI state)"
        ;;
    esac
  done < <(table_rows "$file" "errors")

  check_ids "$file" "$rel" "business-rules" 1 '^BR-[0-9]+$' "business rule"

  # feature.estimate-lines: lines of code and tests the feature is expected to
  # add or change (SDD artifacts excluded). Above the PR budget, the spec must
  # be split into batches or say why it ships as one PR.
  local estimate has_batches waiver
  first_value estimate-lines
  estimate="${REPLY// /}"
  has_batches=0
  has_line '^batches\[[0-9]+\]\{' && has_batches=1
  first_value single-pr-reason
  waiver="$REPLY"
  if [ -z "$estimate" ]; then
    warn "$rel" "no 'feature.estimate-lines' (planner declares the estimated lines of code and tests)"
  elif ! [[ $estimate =~ ^[1-9][0-9]*$ ]]; then
    fail "$rel" "invalid 'feature.estimate-lines' '$estimate' (expected a positive integer)"
  elif [ "$estimate" -gt "$PR_LINE_BUDGET" ] && [ "$has_batches" -eq 0 ] && [ -z "$waiver" ]; then
    fail "$rel" "estimate-lines $estimate exceeds the PR budget of $PR_LINE_BUDGET: add 'batches' or 'feature.single-pr-reason'"
  fi
  if [ "$has_batches" -eq 1 ]; then
    check_ids "$file" "$rel" "batches" 1 '^BATCH-[0-9]+$' "batch"
  fi

  # If no assumptions block, remind (schema says assumptions must be explicit)
  has_line '^assumptions\[[0-9]+\]' || \
    warn "$rel" "no 'assumptions' block (schema recommends flagging assumptions explicitly)"
}

validate_acceptance() {
  local file="$1" rel="$2"

  require_line "$file" "$rel" '^acceptance:' "missing 'acceptance:' block"
  check_feature_ref "$file" "$rel"
  require_line "$file" "$rel" '^criteria\[[0-9]+\]\{' "missing 'criteria' tabular array"

  local header
  first_line '^criteria\[[0-9]+\]\{'
  header="$REPLY"
  if [ -n "$header" ]; then
    for col in id scenario given when "then" priority; do
      [[ $header =~ [{,]${col}[},] ]] || \
        fail "$rel" "criteria: missing required column '$col'"
    done
  fi

  check_ids "$file" "$rel" "criteria" 1 '^AC-[0-9]+$' "criterion"

  # priority must be a known value; business-rule-ref (col 7) is optional
  local row
  while IFS= read -r row; do
    [ -n "$row" ] || continue
    row="${row%$'\r'}"
    local id priority br_ref
    IFS=',' read -r id _ _ _ _ priority br_ref _ <<< "$row"
    [[ $priority =~ ^(must-have|should-have|nice-to-have)$ ]] || \
      fail "$rel" "criteria: '$id' has invalid priority '$priority' (must-have | should-have | nice-to-have)"
    if [ -n "$br_ref" ] && ! [[ $br_ref =~ ^BR-[0-9]+$ ]]; then
      fail "$rel" "criteria: '$id' has invalid business-rule-ref '$br_ref' (expected BR-NNN)"
    fi
  done < <(table_rows "$file" "criteria")
}

validate_contract() {
  local file="$1" rel="$2"

  require_line "$file" "$rel" '^contract:' "missing 'contract:' block"
  check_feature_ref "$file" "$rel"
  require_line "$file" "$rel" '^layers:' "missing 'layers:' block"
  require_line "$file" "$rel" 'files\[[0-9]+\]\{' "layers must declare at least one 'files' tabular array"
  require_line "$file" "$rel" '^migrations\[[0-9]+\]' "missing 'migrations' array (declare [0] if none)"
  require_line "$file" "$rel" '^dependencies:' "missing 'dependencies:' block"
  require_line "$file" "$rel" '^[ ]+uses\[[0-9]+\]' "missing 'dependencies.uses' (declare [0] if none)"
  require_line "$file" "$rel" '^[ ]+introduces\[[0-9]+\]' "missing 'dependencies.introduces' (declare [0] if none)"
  require_line "$file" "$rel" '^test-strategy:' "missing 'test-strategy:' block"
  require_line "$file" "$rel" '^[ ]+unit-tests:' "missing 'test-strategy.unit-tests'"
  require_line "$file" "$rel" '^[ ]+integration-tests:' "missing 'test-strategy.integration-tests'"
  require_line "$file" "$rel" '^[ ]+excluded\[[0-9]+\]' "missing 'test-strategy.excluded' (declare [0] if none)"

  # every file row needs action create|modify; paths must not repeat across layers
  local row paths=""
  while IFS= read -r row; do
    [ -n "$row" ] || continue
    row="${row%$'\r'}"
    local path action
    IFS=',' read -r path action _ <<< "$row"
    [[ $action =~ ^(create|modify)$ ]] || \
      fail "$rel" "layers: file '$path' has invalid action '$action' (create | modify)"
    paths="$paths$path"$'\n'
  done < <(table_rows "$file" "files")

  local dupes
  dupes=$(printf '%s' "$paths" | sort | uniq -d)
  if [ -n "$dupes" ]; then
    while IFS= read -r row; do
      fail "$rel" "layers: file '$row' appears in more than one layer"
    done <<< "$dupes"
  fi

  # excluded rows must carry a reason
  while IFS= read -r row; do
    [ -n "$row" ] || continue
    row="${row%$'\r'}"
    local target reason
    IFS=',' read -r target reason _ <<< "$row"
    [ -n "$reason" ] || fail "$rel" "test-strategy.excluded: '$target' has no reason"
  done < <(table_rows "$file" "excluded")
}

validate_file() {
  local file="$1"
  local rel="$file"
  local before=$ERRORS

  if [ ! -s "$file" ]; then
    fail "$rel" "file is empty"
    return
  fi

  FILES_CHECKED=$((FILES_CHECKED + 1))
  load_lines "$file"
  check_row_counts "$file" "$rel"

  case "$file" in
    *.spec.toon)       validate_feature "$file" "$rel" ;;
    *.acceptance.toon) validate_acceptance "$file" "$rel" ;;
    *.contract.toon)   validate_contract "$file" "$rel" ;;
    *) warn "$rel" "unknown spec type (expected .spec.toon, .acceptance.toon or .contract.toon)" ;;
  esac

  if [ "$ERRORS" -eq "$before" ]; then
    echo -e "  ${GREEN}✔${RESET} $rel"
  fi
}

# ─── Collect files ────────────────────────────────────────────────────────────
FILES=()
for arg in "$@"; do
  if [ -d "$arg" ]; then
    while IFS= read -r -d '' f; do FILES+=("$f"); done \
      < <(find "$arg" -name "*.toon" -print0 | sort -z)
  elif [ -f "$arg" ]; then
    FILES+=("$arg")
  else
    echo -e "${RED}✘ Not found: $arg${RESET}"
    exit 2
  fi
done

if [ "${#FILES[@]}" -eq 0 ]; then
  echo -e "${YELLOW}No .toon spec files found — nothing to validate.${RESET}"
  exit 0
fi

# Feature ids discovered across all inputs enable cross-file feature-ref checks
KNOWN_FEATURE_IDS=$(for f in "${FILES[@]}"; do
  case "$f" in
    *.spec.toon) grep -hE '^[ ]+id:[ ]*FT-[0-9]+' "$f" 2>/dev/null | sed 's/.*id:[ ]*//' | tr -d ' \r' ;;
  esac
done | sort -u)

echo ""
echo "Validating TOON specs..."
echo "───────────────────────────────────────"
for f in "${FILES[@]}"; do
  validate_file "$f"
done
echo "───────────────────────────────────────"
echo "Files checked: $FILES_CHECKED"

if [ "$ERRORS" -gt 0 ]; then
  echo -e "${RED}Errors: $ERRORS — fix the specs above before proceeding.${RESET}"
  exit 1
fi

echo -e "${GREEN}All specs valid!${RESET}"
