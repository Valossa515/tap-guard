# Runbook

> Build Gradle criado na SPEC-001. Desde a SPEC-003 o `app` abre: tema, componente de nível e as nove telas vazias ligadas pela navegação provisória. Desde a SPEC-022, testes instrumentados no `app` (`src/androidTest`): a varredura real das iscas, no emulador e no aparelho.

## Prerequisites
- **JDK 21 instalado (obrigatório).** `gradle/gradle-daemon-jvm.properties` (`toolchainVersion=21`) faz o daemon do Gradle rodar num JDK 21 instalado mesmo com outro `JAVA_HOME`. Sem JDK 21, o Gradle para.
- Android SDK com a plataforma 37 (`platforms;android-37.0`) e o Build Tools correspondente (minSdk 26, targetSdk 36, compileSdk 37; ADR-013).
- `local.properties` na raiz com `sdk.dir=<caminho do Android SDK>` (o Android Studio cria ao sincronizar; nunca vai para o Git). `ANDROID_HOME` também serve.
- Versões (todas em `gradle/libs.versions.toml`): Gradle 9.7.0 (wrapper), AGP 9.3.3, Kotlin 2.4.21, ktlint-gradle 14.2.0 com motor ktlint 1.8.0, detekt 1.23.8, Kover 0.9.11, JUnit 5.14.4 e JUnit 4.13.2; no `app`, Compose BOM 2026.09.00, `activity-compose` 1.13.0, `navigation-compose` 2.10.2, Robolectric 4.18 e `androidx.test:core` 1.7.0; no `core-data` (e Hilt no `app`), KSP 2.3.14, Hilt 2.60.1, Room 2.8.5, DataStore Preferences 1.3.0, `room-testing`, `hilt-android-testing` e `kotlinx-coroutines-test` 1.11.0; no `core-detection`, `kotlinx-coroutines-core` 1.11.0 (`api`), Robolectric, `androidx.test:core` e `kotlinx-coroutines-test`.
- `adb`, para instalar o `decoy-app` (simula origem fora da loja).
- Emulador Android (CI e testes ponta a ponta).
- Aparelho físico com NFC e um cartão Visa ou Mastercard por aproximação, para o teste manual do F2.

## How to Run
```bash
# APK de debug do app
./gradlew :app:assembleDebug
# instalar no aparelho/emulador conectado e abrir (ou tocar no ícone "Tap Guard")
./gradlew :app:installDebug
adb shell am start -n io.github.valossa515.tapguard/.MainActivity

# app isca (ADR-024): um APK por variante; instalar por adb simula a origem fora da loja (S1)
# (só em aparelho de teste; se o Play Protect avisar ou barrar, ver "App isca e Play Protect" abaixo)
./gradlew :decoy-app:assembleNfcOnlyDebug :decoy-app:assembleHceDebug :decoy-app:assembleHceDisabledDebug :decoy-app:assembleFullDebug :decoy-app:assembleLookalikeDebug
adb install decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk
adb install decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk
adb install decoy-app/build/outputs/apk/hceDisabled/debug/decoy-app-hceDisabled-debug.apk
adb install decoy-app/build/outputs/apk/full/debug/decoy-app-full-debug.apk
adb install decoy-app/build/outputs/apk/lookalike/debug/decoy-app-lookalike-debug.apk   # S9 só com o Tap Guard de debug (abaixo)
# conferir que o serviço de HCE da hceDisabled ficou desligado (enabled=false)
adb shell dumpsys package io.github.valossa515.tapguard.decoy.hcedisabled | grep -i -A3 DecoyApduService
# APK baixado de outra execução do CI (outra chave de debug): desinstalar antes
adb uninstall io.github.valossa515.tapguard.decoy.nfconly
adb uninstall io.github.valossa515.tapguard.decoy.hce
adb uninstall io.github.valossa515.tapguard.decoy.hcedisabled
adb uninstall io.github.valossa515.tapguard.decoy.full
adb uninstall io.github.valossa515.tapguard.decoy.lookalike
```

### `lookalike`: Tap Guard de debug contra o de release

A `lookalike` ("Banco Tap Guard Teste") só ganha S9 no **debug** do Tap Guard, o único build que conhece o banco fictício "Tap Guard Teste" (`app/src/debug/.../di/TestBanks.kt`; ADR-020). No release, o `TestBanks` é vazio.

| Tap Guard instalado | Sinais da `lookalike` | Nível |
| --- | --- | --- |
| Debug (`:app:installDebug`, ou o artefato `app-debug` do CI) | S1, S2, S9 (65; 75 com S6) | Vermelho |
| Release | S1, S2 (45; 55 com S6) | Amarelo |

- **O teste ponta a ponta (SPEC-022) usa o debug.** É o build que os testes instrumentados usam por padrão, e o único em que o S9 da isca aparece.
- **Para ver o release no aparelho:** o `./gradlew build` só monta `app-release-unsigned.apk`, que o Android não instala sem assinatura. Para um teste local, assine-o com a chave de debug. Debug e release têm o mesmo applicationId, então um substitui o outro:

```bash
./gradlew :app:assembleRelease
# build-tools do Android SDK (a versão pode ser outra); no Windows: apksigner.bat
"$ANDROID_HOME/build-tools/36.0.0/apksigner" sign --ks ~/.android/debug.keystore --ks-pass pass:android   --out app-release-debugkey.apk app/build/outputs/apk/release/app-release-unsigned.apk
adb install -r app-release-debugkey.apk   # substitui o Tap Guard de debug, se ele foi assinado com a mesma chave
```

  Esse APK é só para o aparelho de teste: nunca o distribua. Ele foi assinado e conferido com `apksigner verify` no BATCH-03, mas não chegou a ser instalado em aparelho.
- **Conferir o dex como o CI:** o passo "Banco de teste só no APK de debug" procura "Tap Guard Teste" e "tapguard.testbank" nos `classes*.dex` dos dois APKs. Esperado: 1 e 1 no debug, 0 e 0 no release, e `Nubank` 1 nos dois:

```bash
./gradlew :app:assembleDebug :app:assembleRelease
for APK in app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/release/app-release-unsigned.apk; do
  for NEEDLE in 'Tap Guard Teste' 'tapguard.testbank' 'Nubank'; do
    echo "$APK $NEEDLE: $(unzip -p "$APK" 'classes*.dex' | grep -a -c "$NEEDLE")"
  done
done
```

  O Git Bash do Windows pode vir sem `unzip`. Nesse caso, rode no WSL ou leia o APK com o `zipfile` do Python, que foi o que o BATCH-03 fez.

### Acessibilidade da `full` (S4)

O S4 só aparece com o serviço de acessibilidade da `full` **ligado** (ADR-019); instalar não liga. Ligado, ele continua sem fazer nada: não pede eventos nem o conteúdo das janelas.

- **Pela tela (preferível):**
  - para ligar: Configurações › Acessibilidade › "Teste Tap Guard Completo" (às vezes dentro de "Apps instalados" ou "Serviços baixados") › ligar e aceitar o aviso de controle total;
  - para desligar: o mesmo caminho;
  - os nomes dos menus variam com o fabricante e a versão.
- **Pelo `adb`:**
  - `settings put secure enabled_accessibility_services` **substitui a lista inteira** e desligaria os outros serviços do aparelho; por isso, acrescente o da isca à lista e guarde a anterior;
  - o S4 lê só essa chave, então o comando gera S4 mesmo que o sistema não chegue a ligar o serviço;
  - a SPEC-022 confere os dois caminhos em aparelho.
  - **rode o trecho abaixo numa sessão só de shell:** a variável `ANTES` guarda a lista anterior, e o passo de desligar depende dela. Em outro terminal, ou depois de fechar este, `ANTES` está vazia, e o desligar apagaria a lista inteira em vez de devolvê-la. Se a sessão se perdeu, desligue pela tela.

```bash
ISCA=io.github.valossa515.tapguard.decoy.full/io.github.valossa515.tapguard.decoy.DecoyAccessibilityService
ANTES=$(adb shell settings get secure enabled_accessibility_services | tr -d '\r')
if [ -z "$ANTES" ] || [ "$ANTES" = "null" ]; then NOVA="$ISCA"; else NOVA="$ANTES:$ISCA"; fi
adb shell settings put secure enabled_accessibility_services "$NOVA"   # liga (acrescenta a isca)
adb shell settings put secure accessibility_enabled 1
# desliga: devolve a lista de antes (ou apaga a chave, se ela estava vazia)
if [ -z "$ANTES" ] || [ "$ANTES" = "null" ]; then adb shell settings delete secure enabled_accessibility_services; else adb shell settings put secure enabled_accessibility_services "$ANTES"; fi
```

### App isca e Play Protect (aparelho de teste)

O Play Protect pode avisar, bloquear a instalação, desativar ou remover uma variante da isca. A `full` (acessibilidade, SMS, sobreposição e HCE) é a mais provável de ser barrada; as outras podem receber o aviso comum de app desconhecido. No Brasil, a proteção reforçada contra fraudes barra a instalação, vinda de navegador, mensageiro ou gerenciador de arquivos, de app que pede SMS, acesso a notificações ou acessibilidade; as fontes não dizem se vale para `adb install`.

1. **Nunca num aparelho pessoal** nem de quem não é da equipe. Use um aparelho de teste, sem contas e dados pessoais importantes.
2. **Aviso na instalação:** escolha "Instalar mesmo assim" (ou "Mais detalhes" e depois instalar). **Não envie o app para análise**: a isca não é malware, e não há por que mandá-la ao Google.
3. **Instalação bloqueada, ou app desativado ou removido depois:** em Play Store › foto do perfil › Play Protect › engrenagem, desligue "Verificar apps com o Play Protect"; se o `adb install` continuar barrado, desligue também "Verificar apps por USB" nas opções do desenvolvedor. Reinstale com `adb install`.
4. **No fim do teste,** religue as duas opções.
5. Os nomes dos menus variam com a versão do Android, o fabricante e o idioma.
6. Anote o que aconteceu com cada variante (aviso, bloqueio, desativação ou remoção, e o que foi preciso fazer): a SPEC-022 registra isso.

## How to Test
```bash
# todos os testes unitários (JUnit 5 no core-domain, JUnit 4 nos módulos Android)
./gradlew test

# só o domínio
./gradlew :core-domain:test

# Robolectric no app (JUnit 4, sem aparelho): navegação, níveis, tema, cores, manifesto mesclado, grafo do Hilt
# e, só no debug (src/testDebug), o banco fictício da lookalike (TestBanksTest). O build não roda testReleaseUnitTest.
./gradlew :app:testDebugUnitTest

# Robolectric no core-data: DAOs em memória, migração inicial, preferências e grafo do Hilt
# (no Windows, as duas escritas do SettingsDataSourceTest aparecem como ignoradas; rodam no CI)
./gradlew :core-data:testDebugUnitTest

# Robolectric no decoy-app (app isca): manifesto mesclado, tela e cada variante
# (só as variantes debug; o build também roda o lint de cada variante)
./gradlew :decoy-app:testNfcOnlyDebugUnitTest :decoy-app:testHceDebugUnitTest :decoy-app:testHceDisabledDebugUnitTest :decoy-app:testFullDebugUnitTest :decoy-app:testLookalikeDebugUnitTest

# Robolectric no core-detection: inventário de apps nas APIs 26, 28, 30, 33 e 36 e manifesto da biblioteca
# (o primeiro build baixa as imagens do Robolectric de cada API)
./gradlew :core-detection:testDebugUnitTest

# instrumentados / ponta a ponta (SPEC-022): aparelho ou emulador conectado, com adb no PATH
# (no Windows: ADB=/c/Users/<você>/AppData/Local/Android/Sdk/platform-tools/adb.exe).
# montar: app de debug, APK dos testes e as cinco iscas; rodar: instala as iscas com adb install e roda o DecoyScanTest.
bash .github/scripts/ponta-a-ponta.sh montar
bash .github/scripts/ponta-a-ponta.sh rodar                      # as cinco variantes esperadas
bash .github/scripts/ponta-a-ponta.sh rodar hce,lookalike        # só essas; as outras aparecem como ignoradas
ANDROID_SERIAL=emulator-5554 bash .github/scripts/ponta-a-ponta.sh rodar   # com mais de um aparelho conectado
# relatório: app/build/reports/androidTests/connected/debug/index.html
# logcat de cada teste (tag TapGuardE2E: instalador, sinais, score e nível de cada isca):
#   app/build/outputs/androidTest-results/connected/debug/<aparelho>/logcat-*.txt
# depois: desinstale as iscas no mesmo dia (adb uninstall io.github.valossa515.tapguard.decoy.<pacote>)
# Compose UI: TODO: no code yet

# lint
./gradlew ktlintCheck detekt
./gradlew ktlintFormat   # corrige o estilo automaticamente

# cobertura do core-domain (Kover, mínimo de 80% de linhas; o koverVerify também roda no build)
./gradlew :core-domain:koverVerify       # confere o mínimo de 80% de cobertura de linhas (também roda no build)
./gradlew :core-domain:koverHtmlReport   # relatório em core-domain/build/reports/kover/html/index.html
./gradlew :core-domain:koverXmlReport    # relatório em core-domain/build/reports/kover/report.xml
```

Verificações automáticas de privacidade **(planned)**:
- Teste que falha se o manifesto final declarar `INTERNET`.
- Teste que procura o número completo do cartão sintético em banco, preferências e logs depois de uma leitura.

## Build and Release
```bash
# build completo: compila, roda lint do Android, ktlint, detekt, testes e a cobertura do core-domain (é o que o CI roda)
./gradlew build

# release 1.0 (Etapa 7)
TODO: no code yet
```
- **CI (`.github/workflows/ci.yml`):** job "Regras do projeto" (sem `INTERNET` nos manifestos; regras de backup no manifesto do `app`; scripts com LF) e job "Build e testes" (valida o `gradle-wrapper.jar` com `gradle/actions/wrapper-validation` v6.4.1, roda `./gradlew build` no JDK 21, falha se o build regerar `core-data/schemas` com diferença do commitado, confere que o `check` roda o lint de cada variante do `app` e do `decoy-app` ("Lint de cada variante no check"), confere que o banco fictício está no dex do APK de debug do `app` e não no de release ("Banco de teste só no APK de debug"), e publica `app/build/outputs/apk/debug/app-debug.apk` no artefato `app-debug` e um APK por variante do `decoy-app` (`decoy-<variante>-debug`) com `actions/upload-artifact` v7.0.2). Os dois são checks obrigatórios da ruleset da `main`. Desde a SPEC-022, o job "Ponta a ponta" (`e2e`) roda `.github/scripts/ponta-a-ponta.sh` num emulador `google_apis` x86_64 de cada API da matriz (26, 31 e 34; `reactivecircus/android-emulator-runner` v2.38.0) e publica os relatórios e o logcat em `e2e-reports-api-<api>`, mesmo quando falha. Ele usa a mesma detecção de código do "Build e testes" e ainda **não é obrigatório**: entra na ruleset quando ficar estável (decisão do usuário). As actions novas são referenciadas pelo SHA do commit, com a versão em comentário.
- **Baixar o APK de debug:** na aba Actions, abrir o run do PR ou da `main` e baixar o artefato `app-debug` (zip com o `app-debug.apk`). Retenção: o padrão do repositório.
- Migrações Room: schema exportado em `core-data/schemas` e versionado (versão 1 desde a SPEC-004). Até a primeira versão pública, a versão 1 pode mudar com o schema regerado e commitado junto; depois, cada mudança sobe a versão e traz uma `Migration` e um teste de migração (ADR-014). `fallbackToDestructiveMigration()` é proibido em release. Teste de migração: `./gradlew :core-data:testDebugUnitTest --tests '*TapGuardDatabaseMigrationTest'`.
- Distribuição: Play Store (exige declaração de `QUERY_ALL_PACKAGES` como app de segurança) e GitHub enquanto isso. Publicar na Play Store já na 1.0 é decisão em aberto.

## Troubleshooting
Problemas previstos na especificação (seção 13):
- **Vigia atrasa ou não roda** -> fabricantes matam tarefas em segundo plano; a varredura também roda ao abrir o app; orientar o usuário sobre economia de bateria nas configurações.
- **S7 / RF-303 falham em versão nova do Android** -> a fonte é `CardEmulation.isDefaultServiceForCategory` por serviço de HCE ligado e exportado (ADR-021): até a API 34 responde pelo componente das configurações de NFC, da 35 em diante pelo papel de carteira. Sem NFC, sem HCE ou com o serviço NFC morto, nenhum app fica como padrão, sem erro; `SecurityException` na varredura quer dizer que o app não declara `android.permission.NFC`. Conferir em aparelho com Android 8, 12, 14 e a versão mais recente (SPEC-022).
- **Receptor de instalação não dispara** -> receptor no manifesto não é confiável desde o Android 8; a detecção confiável é a varredura periódica.
- **`compileSdk` 37 não encontrado** (`Failed to find target with hash string 'android-37.0'` ou `checkDebugAarMetadata` exigindo 37) -> instale a `Android SDK Platform 37.0` pelo SDK Manager, ou aceite as licenças do SDK para o AGP baixar sozinho. O targetSdk continua 36.
- **"Schema do Room commitado" falha no CI** -> uma entidade mudou e o `core-data/schemas/.../N.json` regerado não foi commitado. Rode `./gradlew build` e commite o schema.
- **"Regras de backup no manifesto" falha no CI** -> falta `android:allowBackup="false"`, `android:dataExtractionRules` ou `android:fullBackupContent` no `app/src/main/AndroidManifest.xml`.
- **`Unable to rename …settings.preferences_pb.tmp` num teste local no Windows** -> a JVM do Windows não renomeia o temporário do DataStore por cima do arquivo existente. Testes que gravam mais de uma vez usam `Assume.assumeFalse(<Windows>)` e rodam no CI.
- **`MergedManifestTest` falha com "Permissões fora da lista"** -> uma dependência nova trouxe permissão, ou alguém declarou uma. Ela só entra com decisão registrada no `SKILLS.md` › Permissions e na lista do teste, na mesma spec.
- **`MergedManifestTest` falha com "QUERY_ALL_PACKAGES não declarada"** -> a permissão saiu do manifesto do `app`; sem ela o inventário só vê os pacotes visíveis a partir da API 30.
- **`LibraryManifestTest` falha** -> o manifesto do `core-detection` (ou uma dependência de execução dele) passou a declarar permissão; todo app que usar o SDK a herdaria. Declare no manifesto do `app` (ADR-016).
- **`IllegalArgumentException: 25` no detekt** (ou outra versão nova em `JavaVersion.current()`) -> o Gradle está rodando num JDK mais novo que o 21. Confira se `gradle/gradle-daemon-jvm.properties` existe e se há um JDK 21 instalado; rode `./gradlew --stop` e tente de novo.
- **Gradle não acha um JVM compatível** -> não há JDK 21 instalado. Instale um (por exemplo, Temurin 21).
- **`SDK location not found`** -> falta o `local.properties` com `sdk.dir` (ou a variável `ANDROID_HOME`).
- **`Rule violated: lines covered percentage is …, but expected minimum is 80`** -> a cobertura do `core-domain` caiu abaixo de 80%. Rode `./gradlew :core-domain:koverHtmlReport` e veja as linhas descobertas em `core-domain/build/reports/kover/html/index.html`.
- **"Valida o wrapper do Gradle" falha no CI** -> o `gradle-wrapper.jar` não bate com um checksum oficial. Regere o wrapper com `./gradlew wrapper --gradle-version <versão>` a partir de uma distribuição oficial; nunca faça commit de um JAR de outra origem.
- **`Unable to load Robolectric native runtime library` (com `NoSuchFileException …robolectric-nativeruntime-assets\icu-…\icu`) no Windows** -> o cache do ICU do Robolectric em `%TEMP%\robolectric-nativeruntime-assets` ficou pela metade (visto depois de rodar várias APIs seguidas). Apague a pasta `icu-…` indicada na mensagem e rode de novo.
- **`lintFullDebug` falha com `PermissionImpliesUnsupportedChromeOsHardware`** -> falta, no manifesto da `full`, o `uses-feature android.hardware.telephony` com `required="false"`. As permissões de SMS fazem a Play supor que o app exige telefonia.
- **"Banco de teste só no APK de debug" falha no CI** -> "O APK de release contem …": o banco fictício foi para `app/src/main` ou `app/src/release`; ele só pode ficar em `app/src/debug/.../di/TestBanks.kt`. "O APK de debug nao contem …": o `TestBanks` do debug perdeu o banco, ou o nome ou o pacote mudou sem mudar o passo. "nao contem 'Nubank'" ou os dois controles falhando juntos: o release passou a usar R8 ou ofuscação, e a busca no dex precisa ser revista (ADR-020).
- **"Lint de cada variante no check" falha no CI** -> "O check nao roda :app:lintRelease" (ou `:app:lintDebug`): o `tasks.named("check") { dependsOn("lintRelease") }` saiu do `app/build.gradle.kts`. "O check nao roda :decoy-app:lint<Variante>Debug": o laço sobre `android.productFlavors` no `check` do `decoy-app/build.gradle.kts` deixou uma variante de fora. Para ver o grafo: `./gradlew :app:check :decoy-app:check --dry-run`.
- **`lookalike` fica amarela no Tap Guard** -> o Tap Guard instalado é o release, que não conhece o banco fictício. Instale o debug (ver "`lookalike`: Tap Guard de debug contra o de release").
- **detekt reclama de nome entre crases ou número mágico em `app/src/testDebug`** -> a isenção `**/src/test*/**` saiu do `app/detekt.yml` (o detekt do `app` lê todas as pastas `src/*/kotlin` desde a SPEC-021).
- **`DecoyScanTest` falha com "Isca <variante> (<pacote>) não instalada"** -> a variante está no argumento `decoys` (ou o argumento faltou, e as cinco são esperadas), mas não está no aparelho. Rode pelo script (`rodar`), que instala antes, ou passe só as variantes instaladas (`rodar hce,lookalike`). Num aparelho com Play Protect, veja se ele removeu a isca.
- **"Variante desconhecida" no script ou `IllegalArgumentException: Variante desconhecida no argumento decoys`** -> o nome não é um dos `create("...")` do `decoy-app` (`nfcOnly`, `hce`, `hceDisabled`, `full`, `lookalike`). Uma variante nova exige acrescentá-la ao `DecoyVariant` do `app/src/androidTest`.
- **`DecoyScanTest` falha com "sem [UNTRUSTED_INSTALL_SOURCE]" em todas** -> as iscas foram instaladas com um instalador confiável (`adb install -i com.android.vending`, ou outro). Desinstale e instale pelo script. Instalar pelo Gradle (`installNfcOnlyDebug`) dá o mesmo instalador do `adb install` e mantém o S1.
- **`full` falha com "sinal proibido [ACCESSIBILITY_SERVICE_ENABLED]"** -> o serviço da isca ficou ligado em Acessibilidade (ou na chave `enabled_accessibility_services`). Desligue antes de rodar; o S4 da `full` é conferido à parte, com a chave devolvida (BATCH-02).
- **`more than one device/emulator` no `adb install` ou o Gradle rodando em dois aparelhos** -> use `ANDROID_SERIAL=<serial>` antes do script: vale para o `adb` e para o `connectedDebugAndroidTest`.
- **`INSTALL_FAILED_UPDATE_INCOMPATIBLE` no `rodar`** -> há uma isca assinada por outra chave de debug (de outra máquina ou do artefato do CI). Desinstale a isca e rode de novo.
- **Job "Ponta a ponta" falha só numa API** -> baixe `e2e-reports-api-<api>`; o logcat dos testes mostra o instalador e os sinais de cada isca naquela versão. Uma diferença real entre versões é divergência: registre no plano da SPEC-022 com o ADR a rever, sem corrigir na spec.
- **Play Protect avisa, bloqueia, desativa ou remove uma variante do `decoy-app`** -> ver "App isca e Play Protect" em How to Run. Só em aparelho de teste.
- **ktlint reclama de `chain-method-continuation` nos `build.gradle.kts`** -> quebrar a linha antes de cada `.` em expressões como `libs.versions.minSdk.get().toInt()`, ou rodar `./gradlew ktlintFormat`.
