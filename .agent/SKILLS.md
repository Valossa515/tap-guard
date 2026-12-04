---
# .agent/SKILLS.md
# ─────────────────────────────────────────────────────────
# SDD — Skill-Driven Development entry point
# This file is read by the AI agent BEFORE every task.
# Commit this folder alongside your source code.
# ─────────────────────────────────────────────────────────
name: tap-guard
stack: android
sdd-version: "1.9.1"
---

# Project Agent Skills

This is **Tap Guard**, an **Android / Kotlin** app (Jetpack Compose, Material 3, Hilt, Room, DataStore, WorkManager — planned; the six-module Gradle monorepo exists since SPEC-001, with no features yet) that detects installed apps with the profile of NFC card-relay scam apps. Before writing any code,
read and follow all the skills listed below.

## Active Skills

### Stack Skills

| Skill | File | Scope |
|-------|------|-------|
| Architecture & patterns | [skills/android/SKILL.md](skills/android/SKILL.md) | All code |
| Testing | [skills/android/testing.md](skills/android/testing.md) | Test files |
| Database | [skills/shared/database/SKILL.md](skills/shared/database/SKILL.md) | Room (`scan_run`, `app_snapshot`, `user_decision`, `alert_event`) and DataStore in `core-data` (planned) |
| Security | [skills/shared/security/SKILL.md](skills/shared/security/SKILL.md) | Permissions (never `INTERNET`), card data in memory only, data at rest |
| Observability | [skills/shared/observability/SKILL.md](skills/shared/observability/SKILL.md) | Logging without personal or card data; no telemetry |
| Bootstrap | [skills/shared/bootstrap/SKILL.md](skills/shared/bootstrap/SKILL.md) | Project context setup and maintenance |
| Refactor | [skills/shared/refactor/SKILL.md](skills/shared/refactor/SKILL.md) | Convention-aligned refactoring |

> The shared `api-design` and `error-handling` skills describe HTTP services. They apply only if this
> app also ships or talks to a backend the team owns; otherwise follow the error handling section of
> the Android skill.

### Commands

Workflow commands are handled directly by the agent roles:

| Command | Agent | What it does |
|---------|-------|--------------|
| `@planning` | [agents/planner.md](agents/planner.md) | Plan a feature — produces plan.md + .spec.toon + .acceptance.toon |
| `@implementation` | [agents/builder.md](agents/builder.md) | Execute a plan — implements tasks following conventions |
| `@test-plan` | [agents/tester.md](agents/tester.md) | Design the testing strategy + test plan document |
| `@test` | [agents/tester.md](agents/tester.md) | Implement the tests from the test plan |
| `@review` | [agents/reviewer.md](agents/reviewer.md) | Structured code review with 🔴🟡🔵 severity classification |

### Agent Guardrails

| Skill | File | Scope |
|-------|------|-------|
| Anti-invention | [skills/shared/anti-invention/SKILL.md](skills/shared/anti-invention/SKILL.md) | All tasks — prevents hallucination |
| Pattern analysis | [skills/shared/pattern-analysis/SKILL.md](skills/shared/pattern-analysis/SKILL.md) | All generation — 3-example rule |
| Gap analysis | [skills/shared/gap-analysis/SKILL.md](skills/shared/gap-analysis/SKILL.md) | Planning — detects missing info |
| Spec validation | [skills/shared/spec-validation/SKILL.md](skills/shared/spec-validation/SKILL.md) | Specs — validates structure |
| Definition of Ready | [skills/shared/dor/SKILL.md](skills/shared/dor/SKILL.md) | Pre-implementation gate |
| Definition of Done | [skills/shared/dod/SKILL.md](skills/shared/dod/SKILL.md) | Post-implementation gate |

### Agent Roles

For pipeline-driven development, see [agents/README.md](agents/README.md):

| Role | File | When to use |
|------|------|-------------|
| Planner | [agents/planner.md](agents/planner.md) | Convert requirement → spec |
| Architect | [agents/architect.md](agents/architect.md) | Convert spec → contract |
| Builder | [agents/builder.md](agents/builder.md) | Generate production code |
| Tester | [agents/tester.md](agents/tester.md) | Generate tests |
| Reviewer | [agents/reviewer.md](agents/reviewer.md) | Validate + review |
| Conductor | [agents/conductor.md](agents/conductor.md) | Run full pipeline |

## Project Overrides

> Rules here take precedence over the base skills above.
> Source: `docs/especificacao.md` (13/11/2026). The Gradle build and the six empty modules exist since SPEC-001;
> everything else below is **(planned)**. Items only the code can settle are marked `TODO: no code yet`.

### Context documents
- [project-reference.md](project-reference.md) — consolidated reference (start here)
- [context.md](context.md)
- [architecture.md](architecture.md)
- [runbook.md](runbook.md)
- [glossary.md](glossary.md)
- [conventions.md](conventions.md), [decisions.md](decisions.md), [backlog_rules.md](backlog_rules.md)
- Full product spec: [../docs/especificacao.md](../docs/especificacao.md)

### Modules (created in SPEC-001, no features yet)
```
core-domain/     ← pure Kotlin: models (app, signal, score, level), score engine, collector interfaces — depends on nothing
core-detection/  ← Android library: signal collectors over Android APIs, ScanDevice use case — depends on core-domain
core-nfc/        ← Android library: EMV contactless reading + TLV parser — depends on core-domain
core-data/       ← Android library: Room, DataStore, repositories, history — depends on core-domain
app/             ← screens, navigation, scheduled monitoring, notifications, Hilt — depends on all core-*
decoy-app/       ← harmless test app with a scam-app profile — depends on nothing
```
- No score logic outside `core-domain`. No Android API inside `core-domain`.
- `core-domain` and `core-detection` must never depend on `app` (future bank SDK).

### SDK levels
- **minSdk**: 26 (Android 8.0)
- **targetSdk**: 36 (the level the Play Store currently requires); raise it when the Play Store requirement changes
- **compileSdk**: 37 (`platforms;android-37.0`, stable), separate from targetSdk: Compose 1.12 (BOM 2026.09.00), `navigation-compose` 2.10.2 and `lifecycle-*-compose` 2.11.0 require compileSdk ≥ 37. compileSdk only exposes APIs at build time; runtime behavior follows targetSdk (ADR-013)
- **Application id**: `io.github.valossa515.tapguard` (`app`) and `io.github.valossa515.tapguard.decoy` (`decoy-app` base). Namespaces: `io.github.valossa515.tapguard.core.domain`, `.core.detection`, `.core.nfc`, `.core.data`; `app` and `decoy-app` use their application id (ADR-011). Each `decoy-app` variant adds an `applicationIdSuffix` (`.nfconly`, `.hce`, `.hcedisabled`, `.full`, `.lookalike`), so variants install side by side (ADR-024)

### Build and toolchain
- **Versions** (only in `gradle/libs.versions.toml` — never a literal version in a `build.gradle.kts`): Gradle 9.7.0, AGP 9.3.3, Kotlin 2.4.21, ktlint-gradle 14.2.0 with ktlint 1.8.0, detekt 1.23.8, JUnit 5.14.4 (+ `junit-platform-launcher` 1.14.4) in `core-domain`, JUnit 4.13.2 in Android modules. In `app`: Compose BOM 2026.09.00 (Material 3), `activity-compose` 1.13.0, `navigation-compose` 2.10.2 (brings the `kotlinx-serialization-core` used by type-safe routes; do not add `kotlinx-serialization-json` unless code needs JSON), Compose and serialization compiler plugins 2.4.21; tests: Robolectric 4.18, `androidx.test:core` 1.7.0, `ui-test-junit4` (BOM) and, since SPEC-018 BATCH-04, `hilt-android-testing` (with `kspTest(hilt-compiler)`), `kotlinx-coroutines-test` and the domain test fixtures. In `core-detection` (SPEC-011): `kotlinx-coroutines-core` 1.11.0 as `api` (the catalog version `coroutines` is shared with `kotlinx-coroutines-test`); tests: Robolectric, `androidx.test:core`, `kotlinx-coroutines-test`.
- **JDK 21** is required: it is the toolchain of every module (`kotlin { jvmToolchain(...) }`), the CI JDK, and the Gradle daemon JDK. `gradle/gradle-daemon-jvm.properties` (`toolchainVersion=21`) makes the daemon run on an installed JDK 21 regardless of `JAVA_HOME`. It was written by hand because `./gradlew updateDaemonJvm` needs a JDK download repository (foojay plugin), which the project does not configure. Reason: detekt 1.23.8 runs inside the Gradle process and fails on JDK 25.
- **No `build-logic`, no convention plugins, no `subprojects {}` / `allprojects {}` configuration**: each module declares its own plugins, `android {}` block, SDKs and dependencies using catalog aliases.
- **Kover** (0.9.11) is applied **only in `core-domain`**, with a verification rule of at least 80% line coverage; `check` depends on `koverVerify`, so `./gradlew build` and CI enforce it. Interfaces do not count, `data class` does. Since SPEC-010 the module has production code (domain models): line coverage 98.8%. The `testFixtures` source set is excluded (`excludedSourceSets.add("testFixtures")`, SPEC-012). Do not apply Kover to Android modules (no coverage target there; open bug `Kotlin/kotlinx-kover#815` with AGP 9).
- **CI**: new GitHub Actions are pinned by commit SHA with the version in a comment on the same line (e.g. `uses: owner/action@<sha> # vX.Y.Z`). New CI steps go into the existing jobs "Regras do projeto" or "Build e testes", which are the required checks of the `main` ruleset. Since SPEC-020, "Build e testes" publishes one `decoy-<variant>-debug` APK per `decoy-app` variant (one step per APK), and "Regras do projeto" step "APK de cada variante da isca publicado" fails when a variant in `productFlavors` has no artifact step, or its step lacks the APK path or `if-no-files-found: error` (checked inside that step, ADR-024). Since SPEC-021, "Build e testes" step "Banco de teste só no APK de debug" (after the build, before the artifact steps) reads the `classes*.dex` of `app-debug.apk` and `app-release-unsigned.apk` with `unzip -p` and `grep -a -c`: it fails when the release holds "Tap Guard Teste" or `tapguard.testbank`, when the debug lacks either (positive control), or when the release lacks `Nubank` (proof the dex was read). It relies on the release having no R8 (ADR-020).
- **Composable names**: `@Composable` functions use PascalCase. `.editorconfig` (`ktlint_function_naming_ignore_when_annotated_with = Composable`) and `app/detekt.yml` (`naming > FunctionNaming > ignoreAnnotated: ['Composable']`, applied with `buildUponDefaultConfig = true`) exempt only composables; plain functions are still checked. In detekt, write colors as named `const val` ARGB values and pass `dp` sizes as named arguments (`MagicNumber` ignores both by default) instead of suppressing the rule.
- **Hilt providers:** `app/detekt.yml` exempts `@Provides` from `LongParameterList` as in `skills/android/SKILL.md` › Dependency Injection — Hilt (the `ScanDevice` provider has 6 parameters; SPEC-018, ADR-023). `@Suppress` stays forbidden.
- **Compose test rules**: use the rules from `androidx.compose.ui.test.junit4.v2` (`createEmptyComposeRule`, `createAndroidComposeRule`); the ones outside `v2` are deprecated in Compose 1.12. The rest of the Compose test setup follows `skills/android/testing.md`.
- **Tests skipped on Windows** (as `skills/android/testing.md` › DataStore prescribes): the PR description names the tests that only run in CI.
- **ktlint and detekt** are applied in every module; `./gradlew build` runs both plus Android lint and tests. ktlint also checks `*.gradle.kts` (break chained calls such as `libs.versions.minSdk.get().toInt()` before each `.`).
- **Product flavors (`decoy-app`, ADR-024):** the plain `detekt` task only reads `src/main` and `src/test`, and `lint` only checks the default variant. `decoy-app` sets `detekt { source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") }) }`, a `detekt.yml` that adds `**/src/test*/**` to the test excludes of the nine default rules that have them, and makes `check` depend on `lint<Variant>Debug` for every flavor. ktlint already has one task per source set. Only debug unit tests run in `./gradlew build` (AGP 9). Code shared by some flavors lives in its own folder added to each of them with `kotlin.directories.add` / `res.directories.add` (never `srcDir`, deprecated in AGP 9.3.3): `src/hceService` (the HCE service class, meta-data and description) goes into `hce`, `hceDisabled` and `full`, and `src/testHceService` (the meta-data reader `aidGroups`) into their test source sets (SPEC-021). Every flavor needs its own CI artifact step (`decoy-<flavor>-debug`), enforced by CI step "APK de cada variante da isca publicado".
- **Build types (`app`, SPEC-021, ADR-023):** `app` has `src/debug` and `src/release` only for `TestBanks`, and `src/testDebug` for its test. Same rule as the flavors: `detekt { source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") }) }`, `app/detekt.yml` adds `**/src/test*/**` to the test excludes of the same nine rules (keeping `ignoreAnnotated` for `Composable` and `Provides`), and `check` depends on `lintRelease` (plain `lint` only checks debug). Upgrading detekt means updating both `decoy-app/detekt.yml` and `app/detekt.yml`. Only debug unit tests run in `./gradlew build`; a test in `src/testDebug` sees the debug `TestBanks`. CI step "Lint de cada variante no check" ("Build e testes", after the build) runs `./gradlew :app:check :decoy-app:check --dry-run` and fails when the graph lacks `:app:lintDebug`, `:app:lintRelease` or `:decoy-app:lint<Flavor>Debug` for a flavor read from the `create("...")` calls, as the artifact step does (SPEC-021, contract amendment 1.5).

### Persistence (infrastructure since SPEC-004; repositories since SPEC-018)
- **Database**: Room 2.8.5 (`androidx.room`, not Room 3) in `core-data` — `TapGuardDatabase` version 1, file `tapguard.db`, tables `scan_run`, `app_snapshot`, `user_decision`, `alert_event` (see project-reference.md §5). DAOs insert and read; the only delete is the scan retention (SPEC-018).
- **Settings**: DataStore Preferences 1.3.0 — file `settings`, keys `onboardingDone` (default false), `monitoringEnabled` (true), `scanIntervalHours` (6), `lastDefaultPaymentComponent` (null when never recorded), read through `SettingsDataSource`
- **Annotation processing**: KSP 2.3.14 only (Room and Hilt). **Never kapt**.
- **Divergence from `skills/shared/database/SKILL.md`**: column names are the exact camelCase names of the spec (section 9), not `snake_case`; ids are `Long` autoincrement, not UUID; no generic `created_at`/`updated_at`.
- **Divergence from `skills/android/SKILL.md` › DataStore**: until the first spec that consumes preferences (SPEC-051 or SPEC-054), they are read through a thin `SettingsDataSource` in `core-data`, without a repository interface in `core-domain` (ADR-023). Since SPEC-018 BATCH-02 its four reads go through one private flow that emits `emptyPreferences()` on `IOException` (including `CorruptionException`) and rethrows anything else; writes are unchanged. Tests use a real DataStore: corrupted file, directory in place of the file, and a file producer that throws `IllegalStateException` (rethrown).
- **Schema rule (ADR-014)**: until the first public release, version 1 may change with the regenerated `1.json` committed alongside, without a `Migration`. After it, a published schema is frozen: a change bumps the version and ships a `Migration` and a migration test, and CI must block edits to an existing `N.json` on `main` (step planned for SPEC-073). Today CI step "Schema do Room commitado" fails when `./gradlew build` regenerates `core-data/schemas` with a diff (the build rewrites the schema on every compile, so the migration test alone cannot catch it).
- **Scan repository (SPEC-018 BATCH-01, ADR-023):** port `ScanRepository.save(report)` in `core-domain` (`scan`); `RoomScanRepository` in `core-data` (`repository`), public with `@Inject constructor(database, scanRunDao, appSnapshotDao)`, bound by `@Binds` in `RepositoryModule`. One `database.withTransaction` inserts `scan_run`, the `app_snapshot` rows and then applies retention; any failure rolls back all three. `finishedAt` is always set; `redCount`/`yellowCount` count the final level (a trusted app counts as green); `signals` via `toBitMask()`. Permissions, services and the default payment are not stored.
- **Trusted apps (SPEC-018 BATCH-02, ADR-023):** port `TrustedAppRepository.trustedPackages()` in `core-domain` (`risk`); `RoomTrustedAppRepository` in `core-data` (`repository`), bound in `RepositoryModule`, reads `UserDecisionDao.getTrustedPackageNames()` (`decision = 'TRUSTED'`, exact match) into an unmodifiable set. Read-only; marking and undoing are SPEC-033.
- **Retention**: as in `skills/android/SKILL.md` › Persistence — Room › Retention, keeping the 10 most recent scans (`ScanRunDao.deleteOlderThanLatest(keep)`, `RETAINED_SCANS` in `RoomScanRepository`); `app_snapshot` rows go with the FK cascade. `keep` below 1 throws `IllegalArgumentException` with a fixed message; `ScanRunDao` is the only `abstract class` DAO, for that `require`. No new index; `1.json` unchanged (ADR-023). Alerts are kept for 90 days by SPEC-053
- **Migrations / schema export**: Room schema exported to `core-data/schemas` and versioned. Every version change ships a `Migration` and a migration test. `fallbackToDestructiveMigration()` is forbidden in release.
- No card data ever enters the database or preferences

### Domain models (SPEC-010)
- **Immutable models:** `data class` with `val` only, enforced by detekt `DataClassShouldBeImmutable` in `core-domain/detekt.yml` (applied with `buildUponDefaultConfig = true`, same shape as `app/detekt.yml`). No arrays in models.
- **Collections in models:** private constructor, private `copy()` (`@ConsistentCopyVisibility`) and a `companion operator fun invoke` with the same name and parameters that copies each collection with `unmodifiableCopy()` (`Collections.unmodifiableSet/List` over a copy). The exposed collection rejects mutation even through a cast to `MutableSet`/`MutableList`, and the tests check it. Never `Set.copyOf`/`List.copyOf` (API 30 on Android) nor `toSet()`/`toList()` as a defensive copy.
- **`@Suppress` — two closed exceptions:**
  - `@Suppress("LongParameterList")` **only** on a factory that mirrors exactly the constructor of a `data class` (detekt already exempts the constructor through `ignoreDataClasses`, but not the factory). Today: `InstalledApp` (ADR-015).
    - **Extended by ADR-019 (SPEC-014) to test fixtures that pass through to such a data class factory, with default values**, in `src/testFixtures`. Today: `anInstalledApp` (8 parameters; detekt's `LongParameterList` already fires at 6), with a KDoc saying why. It does **not** cover any other test function: a test helper with too many parameters is split or simplified.
  - `@Suppress("DEPRECATION")` as in `skills/android/SKILL.md` › Reading installed packages, and only in `core-detection`'s `PackageManagerVersionCompat.kt` and in the test fixture that sets `versionCode` for API 26 (ADR-016).
  - Anywhere else, no `@Suppress`: fix the code, and test fixtures expose only the parameters the tests override.
- **Rule 1 (system apps ignored)** is enforced by `AppInventory`, which never returns system apps (SPEC-011; definition in `skills/android/SKILL.md` › Reading installed packages). `InstalledApp` has no system flag. The "100% of the adjustment rules" criterion of SPEC-017 covers rules 2 to 4.
- **Signal bitmask** conversion lives in `core-domain` (`toBitMask()`, `signalsFromBitMask()`); the bit is `Signal.bit`, never the `ordinal`. An invalid mask (negative or with a bit above 8) throws `IllegalArgumentException`. `core-data` only calls these functions.
- **`NfcTagHandle`** is an opaque marker with no members: `core-domain` never sees the Android `Tag` nor card commands; `core-nfc` wraps and unwraps the `Tag` (SPEC-041).
- **Full card number barred by type:** `CardReadResult.Success` holds `LastFourDigits` (exactly four ASCII digits), `applicationLabel` and `expiry` only. `toString()` of `Success` and `LastFourDigits` shows no value, and the validation message never repeats the input. `CardReadResult` is `Success`, `UnsupportedCard` or `ReadInterrupted`; missing or disabled NFC is not a result of `read`.
- **`ScoringContext`** holds only `trustedPackages`; weights are configuration of the `RiskScorer` implementation (SPEC-017). This replaces the `rules` parameter shown in the skill example, and `RiskScorer` is an interface (spec §7), not the class of the skill example.

### Score engine (SPEC-017, ADR-022)
- **`WeightedRiskScorer`** (public, no parameters, no state) implements `RiskScorer` in `core.domain.risk`: sum of weights capped at 100, then rule 3 (no S1, S7 or S9 → cap 29) and rule 4 (not S1 with S2, S3 or S7 → cap 59); level from the band, or `GREEN` when the package is in `trustedPackages` (exact match). **Rule 2 only sets the level**: the score of a trusted app still goes through rules 3 and 4 (user decision). Rules 3 and 4 are caps and commute; an app without S1 is never red. Only `app.packageName` is read.
- **`RiskScoreConfig`** (`internal object`) is the single configuration file: nine weights, `MAX_SCORE`, `TRUSTED_STORE_CAP`, `NO_NFC_SIGNAL_CAP`, `YELLOW_FROM`, `RED_FROM` as `const val`, `weightOf` with an exhaustive `when` (a new signal without a weight does not compile) and `levelFor`. Which signals count as NFC and the rule 3 exceptions stay in the scorer.
- **Tests:** JUnit 5 `@ParameterizedTest(name = "{0}")` with `@MethodSource` in a `companion object` with `@JvmStatic` (`junit-jupiter` already brings `junit-jupiter-params`). The table writes signals as in §5 (`"S1 S2 S3"`) and maps them with a hand-written map: tests never read `RiskScoreConfig` weights, so changing a weight fails cases. Changing a weight means updating the five §5 examples and the table in the same spec.
- **Phone-clone rule:** not in the score. It lives in the S1 collector (SPEC-019, #73).

### Detection (SPEC-011, SPEC-013, SPEC-014, SPEC-016)
> Reading, dispatcher and version-branch rules: `skills/android/SKILL.md` › Reading installed packages and Dispatchers in adapters. Only what is specific to this project is listed here.
- **`PackageManagerAppInventory(context, ioDispatcher)`** in `core.detection.inventory`. No Hilt annotations: bound in the `app` by `InventoryModule` (SPEC-018 BATCH-04).
- **Three steps (SPEC-013):** the skill's two-step read plus one `queryIntentServices` per scan, between the light list and the details: action `HostApduService.SERVICE_INTERFACE`, flag `MATCH_DISABLED_COMPONENTS`, kept when `ServiceInfo.permission == BIND_NFC_SERVICE`, grouped by package into `InstalledApp.cardEmulationServices`. Off-host and NFC-F are left out; exported, meta-data and the package's `NFC` permission are not required (ADR-018).
- **Fourth step (SPEC-014):** one read of `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` per scan, after the HCE query: split on `:`, skip empty entries, `ComponentName.unflattenFromString` (full and short `pkg/.Cls` forms), skip nulls, group class names by package into `InstalledApp.enabledAccessibilityServices`. Packages outside the light list are ignored; not cross-checked with `services`. Null or empty key = no service enabled (also what the framework returns when the settings provider fails). No permission (API 26 to 36), no package-visibility filter, no `try` (ADR-019).
- **Default-payment step (SPEC-016), before the details (five steps in all):** skipped when no user app has an HCE service; skipped when `NfcAdapter.getDefaultAdapter` is null or `CardEmulation.getInstance` throws `UnsupportedOperationException` (no NFC, no HCE). Otherwise a **second** `queryIntentServices` with the HCE action and **no** `MATCH_DISABLED_COMPONENTS` gives the enabled services (why: `skills/android/SKILL.md` › Platform settings and component state); kept when `exported`, `BIND_NFC_SERVICE` and in the user app's `cardEmulationServices`. For each, `isDefaultServiceForCategory(component, CATEGORY_PAYMENT)`; class names grouped by package into `InstalledApp.defaultPaymentServices`. `RuntimeException` caused by `RemoteException` (dead NFC service, API 36) → every app empty, as `catch (expected: RuntimeException)` that rethrows when the cause is not a `RemoteException`; `SecurityException` (host app without `android.permission.NFC`) propagates. The `Settings.Secure` key `nfc_payment_default_component` is not read: it has no `@Readable` (same section of the skill; ADR-021).
- **Public API of `core-detection`:** `PackageManagerAppInventory`, `InstallSourceCollector`, `TrustedStores` (SPEC-012), `NfcPermissionCollector`, `CardEmulationServiceCollector` (SPEC-013), `OverlayPermissionCollector`, `SmsPermissionCollector`, `RecentInstallOrUpdateCollector` and `EnabledAccessibilityServiceCollector` (SPEC-014), `KnownWallets`, `KnownBankApp` and `KnownBanks` (SPEC-015 BATCH-01), `BankLookalikeCollector` (SPEC-015 BATCH-03), `DefaultPaymentAppCollector` (SPEC-016), `KnownCloneApps` (SPEC-019) and `DefaultScanDevice` (SPEC-018): sixteen classes. Everything else is `internal` or `private`.
- **`DefaultScanDevice` (SPEC-018 BATCH-03, ADR-023)** in `core.detection.scan`: public, no `android.*`, no Hilt or `javax.inject`. Constructor `(inventory, collectors, trustedApps, scans, clock, dispatcher)`: six parameters, the most `LongParameterList` allows for a constructor. It copies the collector list and creates the `WeightedRiskScorer` itself (ADR-022). Order: start from the clock, inventory, trusted apps once, then in `withContext(dispatcher)` for each app `ensureActive()`, the collectors in sequence and the score; finish = `maxOf(start, clock.instant())`; save once; return the report. No `try`: errors propagate and nothing is saved. Tests: JUnit 4 on the JVM with hand-written fakes, cancellation by cancelling the caller's job from a collector that returns normally.
- **Hilt wiring of detection (SPEC-018 BATCH-04, ADR-023)** in `app` (`di`), following `skills/android/SKILL.md` › Dependency Injection — Hilt: `DispatcherQualifiers.kt`, `DispatchersModule`, `ClockModule` (one clock for S6 and the scan), `InventoryModule` (alone, so a test can `@UninstallModules` it) and `DetectionModule` (the nine collectors in S1 to S9 order, with the three S1 sets built inside the provider, S9 built with `KnownBanks.apps + TestBanks.apps`, and the `ScanDevice` with `@DefaultDispatcher`). No scopes. Tests in `app`, as in `skills/android/testing.md` › Hilt graph and Performance: `DetectionModuleTest` (graph, nine classes, S1 sets not swapped, S7 and S9 lists) and `ScanDeviceEndToEndTest` (`@UninstallModules(InventoryModule::class)` plus a `@BindValue` field typed `AppInventory`, because Hilt binds the declared type: 300 apps within 5 s, nine signals give 100 and `RED`). **Fictitious bank (SPEC-021, ADR-020):** `TestBanks` (`internal object`, `di` package) has `KnownBankApp("Tap Guard Teste", "io.github.valossa515.tapguard.testbank")` in `app/src/debug` and `emptySet()` in `app/src/release` (no multibinding); only S9 adds it, S1 keeps `KnownBanks.apps`. `TestBanksTest` (`app/src/testDebug`, Hilt graph) checks the hand-written list, S9 flags the `lookalike` decoy and not the fictitious package, and S1 still flags the fictitious package installed by a clone app; `FictitiousBankNameTest` (`app/src/test`, plain JUnit 4) checks the fictitious names match no real bank. The release proof is the CI dex step, not a `src/testRelease` test (user decision). Which qualifier the `ScanDevice` provider receives cannot be seen without reflection; review checks it.
- **Version branches:** `PackageManagerVersionCompat.kt`, tested with `@Config(sdk = [26, 28, 30, 33, 36])` (`skills/android/testing.md` › Adapter Tests — Robolectric).
- **Lint:** besides `tools:ignore="QueryAllPackagesPermission"` (skill › Permissions and Manifest), `@SuppressLint("QueryPermissionsNeeded")` on `installedPackagesCompat` and `queryIntentServicesCompat`, with a comment (ADR-016, ADR-018).
- **`api`:** `core-detection` exposes `core-domain` and `kotlinx-coroutines-core` as `api` (skill › `api` or `implementation` in library modules).
- **Robolectric hooks:** cancellation and "uninstalled during the read" are tested with a label `CharSequence` that acts on its second read (Robolectric parcels the `PackageInfo` it returns). If Robolectric stops parceling, those tests fail instead of passing.
- **Services in `queryIntentServices` (Robolectric 4.18, SPEC-013):** a service put in the `PackageInfo` given to `installPackage` shows in `getPackageInfo` but not in intent resolution (`addIntentFilterForService` throws "doesn't exist"). Install the package without it, then `addOrUpdateService(serviceInfo)` and `addIntentFilterForService(component, IntentFilter(action))` (helper `installService` in `PackageManagerAppInventoryTest`). Every HCE test expects at least one service found by the query, so a change in Robolectric fails them instead of passing.
- **`Settings.Secure` in Robolectric 4.18 (SPEC-014):** `Settings.Secure.putString(contentResolver, key, value)` is enough on the five API levels, with no reflection, and the key is back to `null` at the start of each test (helper `enableAccessibilityServices`). Readability of the key: `skills/android/SKILL.md` › Platform settings and component state (ADR-019). Tests write the key as a literal (`enabled_accessibility_services`), not the production constant.
- **NFC in Robolectric 4.18 (SPEC-016):** without `FEATURE_NFC`/`FEATURE_NFC_HOST_CARD_EMULATION`, `NfcAdapter.getDefaultAdapter` is null; with `FEATURE_NFC` only, the real `CardEmulation.getInstance` throws `UnsupportedOperationException`. Turn it on with both features and `ShadowNfcAdapter.setNfcHardwareExists(true)` (helper `enableCardEmulation`). `ShadowCardEmulation.setDefaultServiceForCategory(component, "payment")` sets the default; it compares with `equals` and answers `true` even for a disabled service (no NFC registration), so an empty field proves the inventory did not ask. `ServiceInfo.enabled` is the manifest value and the `setComponentEnabledSetting` state only filters the query without `MATCH_DISABLED_COMPONENTS`, as on a device. Errors and the wallet role use own shadows in `CardEmulationShadows.kt`, set with `@Config(shadows = [...])` on the test method (they do not leak): the method uses both parameters (detekt `UnusedParameter`) and throws `RemoteException(...).rethrowAsRuntimeException()` (detekt `TooGenericExceptionThrown` rejects `throw RuntimeException(...)` in tests too). Robolectric does not simulate NFC registration, the real wallet role or the `NFC` permission: device check in SPEC-022.
- Open (ADR-016): `explicitApi()` in `core-detection` when the SDK is published.

### Signal collectors (SPEC-012, SPEC-013, SPEC-014, SPEC-015, SPEC-016, SPEC-019)
- **Collectors live in `core-detection`**, package `core.detection.signal`, even when they use no Android API (ADR-017). They only return signals; score logic stays in `core-domain`.
- **S1 (SPEC-019):** `InstallSourceCollector(trustedInstallers, knownBankPackages, knownCloneApps)`: three required `Set<String>` parameters without defaults or legacy overload; independent unmodifiable copies. No S1 for installer in stores OR (package in banks AND installer in clone apps); otherwise only `UNTRUSTED_INSTALL_SOURCE`, including null installer. Exact case-sensitive matches. Empty banks or cloners disable only the exception; empty stores still allow bank + cloner; all empty flag every app. No Android API. SPEC-018 supplies sets in app Hilt; bank packages come from all `KnownBanks.apps.map { it.packageName }.toSet()` entries, deduplicated.
- **Clone apps (SPEC-019, ADR-017):** `KnownCloneApps.packageNames`, seven exact approved packages, public object with unmodifiable set and name/source comments per entry, same shape as SPEC-015. ShareMe, SHAREit, SHAREit Lite and MIUI Backup excluded. Never merge clone apps into stores; the bank AND cloner condition is mandatory. Borrowed bank/cloner package risk remains (#57/#65); actual installer attribution is checked in SPEC-022.
- **Trusted stores:** `TrustedStores.packageNames`, 11 packages, one comment per entry with the store name and the source. System package installers, `com.android.shell`, F-Droid, Aurora Store and phone-clone apps are not stores (ADR-017). An SDK user builds its own set from it (`+` or `-`).
- **Support lists (SPEC-015, ADR-020):** same shape as `TrustedStores` (one public `object` per type in `core.detection.signal`, unmodifiable, one comment per entry with the name and the source (in `KnownBanks`, one per institution, with each app's title), extended or reduced by the SDK user with `+` or `-`).
  - `KnownWallets.packageNames`: 6 packages that can be the default payment app without S7 (Google Wallet, Samsung Wallet and the bank apps with in-app NFC Pix: Nubank, Itaú, BB, Inter). Consumer: `DefaultPaymentAppCollector` (S7, SPEC-016).
  - `KnownBanks.apps`: 29 `KnownBankApp(displayName, packageName)` entries (26 packages) from the 14 institutions with the most clients in the Banco Central ranking (Dec 2025). One entry per name and package: a package may have aliases ("BB" and "Banco do Brasil"), and an institution may have several apps.
  - `KnownBankApp` is a public `data class` with no collection; a blank name or package throws `IllegalArgumentException` with a fixed message. `core-domain` does not know the type.
  - Tests compare each list with a hand-written one (`ExpectedKnownWallets`, `ExpectedKnownBankApps`).
- **S9 name matching (SPEC-015 BATCH-02, ADR-020):** `BankNameMatcher.kt`, all `internal`, no `android.*` (`java.text.Normalizer` is from the JDK): `BankNameMatcher(displayNames).matches(label)`, `bankNameSkeleton` (NFKC first, so full-width `：` and `｜` also cut; then cut at the first separator, `lowercase()`, NFD without `CharCategory.NON_SPACING_MARK`, look-alike letters, only `a-z0-9`; no regex). The look-alike map is a partial, hand-written list: a look-alike outside it is deleted, so a short name (threshold 0) escapes; generating it from the UTS #39 `confusables.txt` is issue #69. A mapped letter must use the skeleton convention (`ʟ` maps to `i`, as `l` does) and `editDistance` (OSA). Prefixes and suffixes go through `bankNameSkeleton` when the file loads (`BANK_NAME_PREFIXES`, `BANK_NAME_SUFFIXES`, `internal` for the test that checks each one is removed); they are declared after the separators and the look-alike map, because file properties initialize in text order. Thresholds 5 and 9 are `const val` (detekt `MagicNumber`). Tests write invisible or look-alike characters as `\uXXXX` escapes; the parameterized cases read hand-written names, and only the cross-institution test reads `KnownBanks.apps`.
- **Unmodifiable public collections outside `core-domain`:** `Collections.unmodifiableSet(LinkedHashSet(...))` (or `linkedSetOf`), the same idiom as `unmodifiableCopy()`, which stays `internal`.
- **Tests of a collector with no Android API:** JUnit 4 on the JVM, no Robolectric, no `@Config(sdk)`. A parameterized test (`Parameterized`, one class per parameter group) reads a list written by hand in the test, never the production list, so removing an entry fails its case.
- Known limitations of S1 (ADR-017): installer spoofed with shell or root; borrowed package name of a store missing from the device (issue #57).
- **S2:** `NfcPermissionCollector()` returns `NFC_PERMISSION` only for `android.permission.NFC` in `requestedPermissions` (exact match). `NFC_TRANSACTION_EVENT`, `NFC_PREFERRED_PAYMENT_INFO` and `BIND_NFC_SERVICE` do not count (ADR-018).
- **S3:** `CardEmulationServiceCollector()` returns `CARD_EMULATION_SERVICE` when `InstalledApp.cardEmulationServices` is not empty; it does not depend on S2 (ADR-018).
- **S4:** `EnabledAccessibilityServiceCollector()` returns `ACCESSIBILITY_SERVICE_ENABLED` when `InstalledApp.enabledAccessibilityServices` is not empty; a service only declared in `services` does not count (ADR-019).
- **S5:** `OverlayPermissionCollector()` returns `OVERLAY_PERMISSION` for `android.permission.SYSTEM_ALERT_WINDOW` in `requestedPermissions` (exact match). The declared permission counts, not the grant; `AppOpsManager` is not read (ADR-019).
- **S6:** `RecentInstallOrUpdateCollector(clock: Clock)` returns `RECENTLY_INSTALLED_OR_UPDATED` when `maxOf(firstInstallTime, lastUpdateTime)` is not before `clock.instant()` minus 7 days (`Duration.ofDays(7)`, no time zone). Inclusive bound; a time in the future counts (ADR-019).
- **S7:** `DefaultPaymentAppCollector(knownWallets)` returns `UNKNOWN_DEFAULT_PAYMENT_APP` when `InstalledApp.defaultPaymentServices` is not empty and the package is not in the set (exact, case-sensitive). The parameter is required, with no default value; the set is copied; an empty set gives S7 to every default app. Default list: `KnownWallets.packageNames`. A default service of a system app or of the own app gives no S7 to any app (not in the inventory). Format and recommendation for SPEC-052 in ADR-021: store `flattenToString()` (smallest), detect the change by package.
- **S8:** `SmsPermissionCollector()` returns `SMS_PERMISSION` for `android.permission.READ_SMS` or `android.permission.RECEIVE_SMS` (exact match). `SEND_SMS`, `RECEIVE_MMS`, `RECEIVE_WAP_PUSH`, `READ_CELL_BROADCASTS` and `BROADCAST_SMS` do not count (ADR-019).
- **S9:** `BankLookalikeCollector(knownBankApps)` returns `BANK_LOOKALIKE` when `BankNameMatcher` matches the label against a `displayName` and the package is not the package of any entry (exact, case-sensitive; any entry, not only the matching one, so an official app whose name resembles another app of the same bank gets no S9). The parameter is required, with no default value; the set is copied; an empty set never yields S9. Default list: `KnownBanks.apps`. Borrowed package of a bank missing from the device: no S9 (ADR-017, ADR-020, issue #65). Tests use a small hand-written list and a fictitious bank. The `app` debug build adds the fictitious bank "Tap Guard Teste" to S9 only (`TestBanks`, SPEC-021).
- **Clock in collectors (SPEC-014):** `java.time.Clock` as a required constructor parameter, no default value; never `Instant.now()` or `System.currentTimeMillis()` in the collector. Tests use `Clock.fixed(now, ZoneOffset.UTC)`. The binding is `ClockModule` in `app`, as in `skills/android/SKILL.md` › Dependency Injection — Hilt.
- **One collector per signal**, each returning its own signal or nothing. A collector with no parameters is still a `class`, the same shape as `InstallSourceCollector`. Collectors import nothing from `android.*`: Android constants they compare against are written as literals.

### Permissions
<!-- Anything not listed here must not be added. -->
- `android.permission.QUERY_ALL_PACKAGES` — list installed apps (restricted on Play Store: security-app declaration). Declared **only in the `app` manifest** since SPEC-011, never in `core-detection`, which will become an SDK (ADR-016; rule in `skills/android/SKILL.md` › Permissions and Manifest)
- `android.permission.NFC` — card test and default-payment lookup (S7: the NFC service enforces it on `isDefaultServiceForCategory`; declared in the `app` manifest, never in `core-detection`; an SDK user without it gets a `SecurityException`, ADR-021)
- `android.permission.POST_NOTIFICATIONS` — monitoring alerts (Android 13+)
- `uses-feature android.hardware.nfc` with `required=false`
- **Never** `android.permission.INTERNET`

Brought in by AndroidX dependencies (accepted in SPEC-003; not declared by the project):
- `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declared and used) — from `androidx.core`. Signature-level, held only by this app; `ContextCompat.registerReceiver` with `RECEIVER_NOT_EXPORTED` needs it below Android 13, so removing it would break that call.
- `androidx.profileinstaller.ProfileInstallReceiver` (exported, protected by `android.permission.DUMP`) — from `androidx.profileinstaller`. Only the shell and the system hold `DUMP`; it installs baseline profiles for faster cold start (RNF-03).
- `androidx.startup.InitializationProvider` (not exported) — from `androidx.startup`, used by AndroidX libraries to initialize at startup.
- `androidx.room.MultiInstanceInvalidationService` (not exported) — from Room (SPEC-004), used for multi-process invalidation; unused by the app but declared by the library.

Backup (SPEC-004): `android:allowBackup="false"`, `android:dataExtractionRules` (all nine domains excluded in `<cloud-backup>` and `<device-transfer>`, because on some devices `allowBackup` alone does not stop device-to-device transfer with targetSdk 31+) and `android:fullBackupContent` (all nine domains excluded, Android 11 and lower).

Enforced by `app/src/test/.../MergedManifestTest.kt`: it reads the merged manifest and fails on any permission outside `QUERY_ALL_PACKAGES`, `NFC`, `POST_NOTIFICATIONS` and `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; when `NFC` is not requested or `uses-feature android.hardware.nfc` is missing or required (fix of 2026-12-04: the app did not request `NFC`, and Robolectric does not enforce it on `isDefaultServiceForCategory`); on an `Application` other than `TapGuardApplication`; on any exported component (activity, service, receiver or provider) other than `MainActivity` and `androidx.profileinstaller.ProfileInstallReceiver`; on backup being enabled; or on either backup rules file leaving a domain out. The wiring of the two rules files in the manifest (not public API) is checked by CI step "Regras de backup no manifesto". Since SPEC-011 it also fails when `QUERY_ALL_PACKAGES` is not requested. `core-detection/src/test/.../LibraryManifestTest.kt` reads the library's merged manifest (`isIncludeAndroidResources`) and fails on any permission other than `REORDER_TASKS` (brought by `androidx.test:core`, test-only). A new permission or exported component needs a recorded decision here and an update to that list in the same spec.

`decoy-app` (SPEC-020, ADR-024) has its own `src/test/.../MergedManifestTest.kt`, run in every variant: `android.permission.NFC` requested (never `INTERNET`), `uses-feature android.hardware.nfc` not required, the framework `Application`, `DecoyActivity` as the exported launcher, no receiver or provider. **Decoy permissions:** `nfcOnly`, `hce`, `hceDisabled` and `lookalike` request only `NFC`; `full` (SPEC-021) also declares `SYSTEM_ALERT_WINDOW`, `READ_SMS` and `RECEIVE_SMS`, never requested at runtime nor used (no receiver), with `uses-feature android.hardware.telephony` not required (without it `lintFullDebug` fails with `PermissionImpliesUnsupportedChromeOsHardware`). `DecoyActivityTest` (every variant) requires no permission request and no started activity after the screen opens. Each variant's test folder (`src/testNfcOnly`, `src/testHce`, `src/testHceDisabled`, `src/testFull`, `src/testLookalike`) checks its application id, label, **exact requested permissions** (they differ per variant since SPEC-021, so the exact set never goes back to `src/test`), services and exported set. In `hce`, the ADR-018 HCE query must find exactly `DecoyApduService` with `BIND_NFC_SERVICE`, exported (the positive control of the same query in `nfcOnly`), and the same query without `MATCH_DISABLED_COMPONENTS` must find it enabled (the control of `hceDisabled`). In `hceDisabled`, the query with the flag finds exactly the service with `enabled == false`, `BIND_NFC_SERVICE` and exported, without the flag nothing; the service class name is a string literal and the test checks it loads and is a `HostApduService`, so dropping the shared folder fails an assertion instead of compilation; the `host-apdu-service` meta-data, read from the `ServiceInfo`, must hold one `other` group with only the proprietary AID `F05441504755415244484345` (every AID starts with `F`, 5 to 16 bytes, never PPSE or PSE); `DecoyApduServiceTest` sends hand-written APDUs and requires `null`, unchanged input, an empty `ShadowLog` after idling the main looper and no file, database, preference or cache; by reflection the class has no fields and no methods besides `processCommandApdu` and `onDeactivated`, ignoring synthetic members added by coverage tools (SPEC-021). In `full`, `FullManifestTest` also requires the accessibility query to find exactly `DecoyAccessibilityService` with `BIND_ACCESSIBILITY_SERVICE` (exported; only the system holds that permission), and `DecoyAccessibilityServiceTest` sends hand-written events and requires them unchanged, an empty `ShadowLog`, no global action (`globalActionsPerformed`), nothing written, no fields and only `onAccessibilityEvent` and `onInterrupt` by reflection, and meta-data with exactly `description` and `canRetrieveWindowContent="false"` (no `accessibilityEventTypes`, so no event is delivered). In `lookalike` ("Banco Tap Guard Teste"), `LookalikeManifestTest` requires no service (also through the ADR-018 query) and only the activity exported; its label and package are hand-written both there and in the `app`'s `TestBanksTest`, with a comment in each pointing to the other, because `app` does not depend on `decoy-app` (only SPEC-022 catches a change in one of them). The log check only catches a stray `sendResponseApdu` because Robolectric 4.18 logs its error when the main looper runs: when upgrading Robolectric, rerun mutation 7 of the SPEC-020 BATCH-02 check (`sendResponseApdu(9000)` returning `null`, in `.agent/plans/spec-020-app-isca-tests.md`); if the test no longer fails, only review of AC-012 catches that call. The decoy has no production dependency.

### How data and platform layers are tested (planned)
- `core-domain`: JUnit 5 on the JVM, MockK; minimum 80% line coverage, enforced by Kover (`:core-domain:koverVerify`, part of `./gradlew build`)
- Collectors: Robolectric (JUnit 4) with a simulated `PackageManager` when they call it; plain JUnit 4 when they only read `InstalledApp` (SPEC-012)
- **Domain fixtures (SPEC-012):** `anInstalledApp` and `aRiskResult` live in `core-domain/src/testFixtures` (`java-test-fixtures` plugin); other modules use `testImplementation(testFixtures(project(":core-domain")))`. The `detekt` task does not scan `src/testFixtures` by default, so `core-domain/build.gradle.kts` adds it with `source.from(files("src/testFixtures/kotlin"))`; `MagicNumber` applies there
- **Injected dispatcher (SPEC-011):** as in `skills/android/testing.md` › Code that must run on an injected dispatcher; the project's example is `CountingDispatcher` in `PackageManagerAppInventoryTest`
- Room repositories: Robolectric with an **in-memory** database — no real on-device database in integration tests
- Screens: Compose UI tests for each screen state and navigation; Turbine for Flows
- End-to-end: install `decoy-app` via `adb install`, run the scan, check level and notification — emulator in CI and physical device
- Manual: real contactless card reading on a physical NFC device
- Automated privacy checks: fail if the merged manifest declares `INTERNET`; search for the full synthetic card number in DB, preferences and logs after a read

### Custom rules
- No backend, login, telemetry or ads. All processing on-device.
- Card data: masked inside `core-nfc` (UI receives only the last 4 digits), memory only, discarded when leaving the screen, never logged or sent to crash reporting; card-test screen marked secure.
- Reader mode enabled only while the card-test screen is visible.
- Never uninstall or block apps automatically — only open the system screen.
- Background monitoring via WorkManager only; no permanent foreground service.
- Every screen with data has loading, empty, content and error states.
- Risk level is never conveyed by color alone: color + icon + text.
- Every user-visible string in Brazilian Portuguese in resource files; no technical terms (HCE, APDU) in the UI; use the exact texts fixed in the spec (see backlog_rules.md).
- Score weights live in a single configuration file.
- Tests never use real malware or real card data (synthetic TLV vectors only).
- One branch and one PR per spec, with the spec ID in the title. When the spec has batches (above 500 lines of code and tests), one PR per batch, with the spec ID and the `BATCH-NN` in the title; only the last batch's PR carries `Closes #N`. ktlint, detekt and the test suite must pass.
- The shared `api-design` and `error-handling` skills (HTTP / RFC 7807) do not apply: there is no backend.

## How to use

Point your agent at this file before each task:
> "Read `.agent/SKILLS.md` and follow all linked skills before writing any code."

Or configure your IDE plugin to auto-load context from `.agent/`.
