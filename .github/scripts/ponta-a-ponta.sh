#!/usr/bin/env bash
# Teste ponta a ponta (SPEC-022). "montar" monta o app de debug, o APK dos testes instrumentados e o APK de
# debug de cada variante do app isca. "rodar" instala as iscas com adb install e roda os testes
# instrumentados do app no aparelho ou emulador conectado, com o argumento decoys (variantes esperadas).
#
# adb install grava o instalador como null ou com.android.shell, o que da o S1: e o caminho do runbook,
# por isso o script instala com ele (o Gradle grava o mesmo instalador; um instalador confiavel, como
# adb install -i com.android.vending, tira o S1). Usado pelo job "Ponta a ponta" do CI e pelo roteiro
# do aparelho. No Windows, ADB aponta para o adb.exe do Android SDK; com mais de um aparelho conectado,
# ANDROID_SERIAL escolhe qual (vale para o adb e para o Gradle).
#
#
# Sem o argumento testes, o DeviceScanTest (bancos, rotulos reais e tempo com os apps do aparelho) fica
# de fora: e assim que o CI roda. Com ele, rodam so as classes ou Classe#metodo dados, separados por
# virgula (nome sem ponto: pacote io.github.valossa515.tapguard.scan). INSTALAR=0 pula o adb install:
# no roteiro do aparelho, as iscas sao instaladas uma vez, com a reacao do Play Protect anotada.
#
#   bash .github/scripts/ponta-a-ponta.sh montar
#   bash .github/scripts/ponta-a-ponta.sh rodar [variante,...] [teste,...]   (padrao: todas as variantes)
set -euo pipefail

cd "$(dirname "$0")/../.."
ADB="${ADB:-adb}"

usage() {
  echo "Uso: bash .github/scripts/ponta-a-ponta.sh montar | rodar [variante,...] [teste,...]"
}

# As variantes da isca sao os create("...") de productFlavors, lidos como nos passos do CI.
mapfile -t ALL < <(awk '/productFlavors \{/ { inside = 1; next } inside && /^    \}/ { inside = 0 } inside' \
  decoy-app/build.gradle.kts | grep -oE 'create\("[A-Za-z0-9]+"\)' | sed -E 's/create\("([A-Za-z0-9]+)"\)/\1/')
if [ "${#ALL[@]}" -eq 0 ]; then
  echo "Nenhuma variante encontrada em productFlavors do decoy-app/build.gradle.kts."
  exit 1
fi

case "${1:-}" in
  montar)
    TASKS=(:app:assembleDebug :app:assembleDebugAndroidTest)
    for FLAVOR in "${ALL[@]}"; do
      TASKS+=(":decoy-app:assemble${FLAVOR^}Debug")
    done
    ./gradlew --console=plain "${TASKS[@]}"
    ;;
  rodar)
    if [ -n "${2:-}" ]; then
      IFS=',' read -r -a SELECTED <<< "$2"
    else
      SELECTED=("${ALL[@]}")
    fi
    for FLAVOR in "${SELECTED[@]}"; do
      if ! printf '%s\n' "${ALL[@]}" | grep -qx -- "$FLAVOR"; then
        echo "Variante desconhecida: $FLAVOR (variantes: ${ALL[*]})."
        exit 1
      fi
    done
    for FLAVOR in "${SELECTED[@]}"; do
      if [ "${INSTALAR:-1}" = "0" ]; then
        echo "INSTALAR=0: a isca $FLAVOR nao e instalada (tem de estar no aparelho)"
        continue
      fi
      APK="decoy-app/build/outputs/apk/$FLAVOR/debug/decoy-app-$FLAVOR-debug.apk"
      if [ ! -f "$APK" ]; then
        echo "APK da isca $FLAVOR nao encontrado em $APK. Rode antes: bash .github/scripts/ponta-a-ponta.sh montar"
        exit 1
      fi
      echo "Instalando a isca $FLAVOR com adb install"
      "$ADB" install -r "$APK"
    done
    DECOYS=$(IFS=','; echo "${SELECTED[*]}")
    if [ -n "${3:-}" ]; then
      IFS=',' read -r -a TESTS <<< "$3"
      for I in "${!TESTS[@]}"; do
        [[ "${TESTS[$I]}" == *.* ]] || TESTS[I]="io.github.valossa515.tapguard.scan.${TESTS[$I]}"
      done
      FILTER="class=$(IFS=','; echo "${TESTS[*]}")"
    else
      FILTER="notClass=io.github.valossa515.tapguard.scan.DeviceScanTest"
    fi
    ./gradlew --console=plain :app:connectedDebugAndroidTest \
      "-Pandroid.testInstrumentationRunnerArguments.decoys=$DECOYS" \
      "-Pandroid.testInstrumentationRunnerArguments.$FILTER"
    ;;
  *)
    usage
    exit 2
    ;;
esac
