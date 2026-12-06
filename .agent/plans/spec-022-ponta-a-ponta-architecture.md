# Architecture: SPEC-022 — Teste ponta a ponta do núcleo

> Revisão do architect em 2026-12-04, depois do merge do PR #87 (permissão `NFC` no `app`). **Nenhuma decisão de comportamento muda.** O que a revisão fixa:
> - as ferramentas propostas no plano: runner com `HiltTestApplication`, `androidx.test` 1.7.0 e `ext-junit` 1.3.0, e a action do emulador por SHA;
> - o argumento das variantes esperadas;
> - um script de shell para montar, instalar e rodar, usado pelo CI e à mão;
> - a constatação de que **a isenção do detekt para `src/androidTest` já existe** (abaixo).
>
> A estimativa do BATCH-01 sobe de ~410 para ~460, e a da spec de 795 para 845 (emenda 1.1 da spec).

## Summary

Os testes instrumentados ficam em `app/src/androidTest` e rodam no build de debug do `app`, o único com o banco fictício. Um runner próprio troca a aplicação pelo `HiltTestApplication`, e o teste recebe o `ScanDevice` do grafo real (`DetectionModule`, `InventoryModule` real, `Room` do app). Cada teste acha uma isca pelo pacote escrito à mão e confere sinais, nível, score e instalador.

As iscas são instaladas por `adb install` por um script do repositório, `.github/scripts/ponta-a-ponta.sh`. O CI usa o script dentro do emulador; o roteiro manual usa o mesmo script com o A54 ou o emulador local. O job “Ponta a ponta” roda a matriz das APIs 26, 31 e 34 e só faz o trabalho pesado quando o PR muda código, como o “Build e testes”.

## Pattern Analysis

- **Grafo do Hilt em teste:** `DetectionModuleTest` e `TestBanksTest` (`@HiltAndroidTest`, `HiltAndroidRule`, `@Inject` de `List<SignalCollector>`) e `ScanDeviceEndToEndTest` (o `ScanDevice` do grafo com o Room). O teste novo segue os três, sem trocar módulo: aqui o inventário é o real.
- **Valores escritos à mão:** `LookalikeManifestTest`, `TestBanksTest` e `FullManifestTest` escrevem pacotes, rótulos e conjuntos à mão, com comentário cruzado entre módulos. As iscas seguem esse padrão num `enum` de teste.
- **Variantes lidas dos `create("...")`:** os passos “APK de cada variante da isca publicado” e “Lint de cada variante no check” leem as variantes com o mesmo `awk`. O script reaproveita esse `awk`.
- **Detecção de mudança de código:** o passo “Detecta se o PR muda codigo” do “Build e testes”, repetido no job novo com a mesma lista.
- **Actions por SHA:** `wrapper-validation`, `actions/cache` e `upload-artifact` têm o SHA e a versão em comentário; a action do emulador segue esse padrão.
- **Scripts de shell:** `.agent/scripts/validate-spec.sh`, com final de linha LF pelo `.gitattributes` (`*.sh text eol=lf`) e conferido pelo passo “Scripts shell com final de linha LF”.

## Decisions

| Ponto | Decisão | Justificativa |
| --- | --- | --- |
| Runner | `HiltTestRunner` (`AndroidJUnitRunner` que cria o `HiltTestApplication` em `newApplication`), em `app/src/androidTest/kotlin/io/github/valossa515/tapguard/`; `testInstrumentationRunner = "io.github.valossa515.tapguard.HiltTestRunner"` no `defaultConfig` | É a forma do Hilt para testes instrumentados (`skills/android/testing.md` › grafo). Sem ele, o processo sobe com o `TapGuardApplication` e o `@HiltAndroidTest` falha |
| Dependências | `androidx.test:runner` 1.7.0 e `androidx.test.ext:junit` 1.3.0 (versões novas no catálogo: `testRunner`, `testExtJunit`); no `androidTestImplementation` também `junit4`, `hilt-android-testing` e `kotlinx-coroutines-test`; `kspAndroidTest(hilt-compiler)` | Mesmo trem de versões do `androidx.test:core` 1.7.0 que o projeto já usa; as outras já estão no catálogo. Dependências de teste aprovadas pelo usuário em 2026-12-04 |
| Varredura | `@Inject lateinit var scanDevice: ScanDevice` e `scanDevice(ScanTrigger.MANUAL)` dentro de `runTest`; uma varredura por teste | Prova o caminho real (inventário, coletores, motor, gravação). A retenção mantém 10 varreduras |
| Iscas esperadas | Enum `DecoyVariant` (variante, pacote, sinais esperados, sinais proibidos, score sem o S6, nível), escrito à mão | Os valores não saem da produção nem do `decoy-app`; trocar um valor derruba o teste |
| Argumento das variantes | `decoys`: variantes separadas por vírgula, com os nomes dos flavors (`nfcOnly,hce,hceDisabled,full,lookalike`). Ausente ou em branco: as cinco. Nome desconhecido: o teste falha | Passado por `-Pandroid.testInstrumentationRunnerArguments.decoys=...`. No A54: as quatro sem a `full` |
| Variante fora do argumento | `assumeTrue` com a mensagem “variante X fora do argumento decoys”: o relatório a mostra como ignorada, com o motivo | É uma escolha de quem roda, e o relatório mostra o motivo. **Variante esperada e não instalada falha** (AC-010) |
| Regra dos sinais | Contém os esperados; não contém os proibidos (S6 aceito); nível exato; score igual a `min(100, base + 10 se S6)` | S6 sempre presente, porque a isca foi instalada há minutos (plano) |
| Instalador | Asserção de S1, e o instalador em `{null, "com.android.shell"}`; o valor vai ao log com a tag `TapGuardE2E`, a variante e a API | O registro por API (C-11) sai do logcat que o AGP guarda nos resultados do teste. Só as iscas aparecem no log (`skills/shared/observability`) |
| Script | `.github/scripts/ponta-a-ponta.sh` com dois comandos. `montar`: `:app:assembleDebug`, `:app:assembleDebugAndroidTest` e `:decoy-app:assemble<Variante>Debug` de cada variante. `rodar [variantes]`: `adb install -r` de cada isca (falha com mensagem se o APK não existir) e `./gradlew :app:connectedDebugAndroidTest` com o argumento `decoys`. O `adb` vem de `$ADB`, com padrão `adb` | Um só lugar lê as variantes e instala as iscas. O CI monta antes de subir o emulador, e o roteiro roda o mesmo script no A54 e no emulador local. `script:` da action roda cada linha separada, por isso o script |
| Job do CI | `e2e`, nome “Ponta a ponta”, matriz `api-level: [26, 31, 34]`, `fail-fast: false`, `timeout-minutes: 45`. Passos: checkout; detecção de código (mesma lista do “Build e testes”); `wrapper-validation`; JDK 21; KVM; `ponta-a-ponta.sh montar`; `reactivecircus/android-emulator-runner@a421e43855164a8197daf9d8d40fe71c6996bb0d # v2.38.0` com `target: google_apis`, `arch: x86_64` e `script: bash .github/scripts/ponta-a-ponta.sh rodar`; relatórios de cada API com `if: always()` | Mesmo padrão de pinagem e de detecção. Sem `needs`: roda em paralelo com o build. Não é obrigatório na ruleset (decisão do usuário) |
| detekt em `src/androidTest` | **Sem mudança no `app/detekt.yml`.** A lista padrão do detekt 1.23.8, repetida nas nove regras, já tem `**/androidTest/**`, e o `fileTree("src")` do SPEC-021 já lê `src/androidTest/kotlin` | O plano propunha acrescentar a isenção, mas ela já existe. A conferência de qualidade do BATCH-01 confirma: um número mágico em `src/androidTest` passa, e em `src/main` derruba o detekt |
| ktlint e lint | O ktlint do `app` já analisa o conjunto `androidTest`. O lint não analisa testes (padrão do AGP) | Sem mudança |

## Dependencies

- **Reusa:**
  - `ScanDevice`, `ScanTrigger`, `ScanReport` e `ScannedApp` (`core-domain`);
  - `DetectionModule` e `InventoryModule` (o real) e o `RepositoryModule` e o `DataModule` do `core-data`;
  - `Signal` e `RiskLevel`;
  - o `TestBanks` de debug;
  - o `awk` dos `create("...")`;
  - `actions/checkout@v4`, `actions/setup-java@v4`, `gradle/actions/wrapper-validation@8da46b5...` e `actions/upload-artifact@cf430e0...`, já usados no `ci.yml`.
- **Novas:**
  - `androidx.test:runner` 1.7.0 e `androidx.test.ext:junit` 1.3.0, só para teste instrumentado;
  - `reactivecircus/android-emulator-runner` v2.38.0, por SHA, só no CI.

  Nenhuma dependência de produção nova.

## Database Changes

Nenhuma. A varredura grava no Room do Tap Guard de debug, com o schema 1 de sempre; a retenção apaga as antigas.

## Test Strategy Rationale

- **BATCH-01:** `DecoyScanTest`, um teste por variante (AC-001, AC-002, AC-003, AC-006, AC-008, AC-009 e AC-010). O “nunca S7” da `hce` e da `hceDisabled` (C-16) e a varredura terminando sem `SecurityException` (C-13 e C-14) estão nesses testes.
- **BATCH-02**, detalhado no início do batch como nas SPEC-020 e SPEC-021:
  - `HceCasesTest` (casos 2 e 3: AC-004 e AC-005);
  - `FullAccessibilityScanTest` (AC-007);
  - `DeviceScanTest` (AC-012, AC-013 e AC-014), excluído do CI por um filtro da instrumentação no script.
- **Conferência no CI:** o próprio job (AC-011). O passo de detecção é o mesmo do build.
- **Fora:**
  - o `HiltTestRunner`, que não tem lógica;
  - o lint de `src/androidTest`;
  - as imagens das APIs 26, 31 e 34 no Windows, porque não há `sdkmanager` nesta máquina. Elas rodam no CI quando o BATCH-01 for enviado.

## Trade-offs & Alternatives Considered

- **Testes sem Hilt, montando o `DefaultScanDevice` à mão:** recusado. Não provaria o grafo real (o `TestBanks` de debug no S9, os três conjuntos do S1 e o Room do app), que é o ponto da spec.
- **`@EntryPoint` no `TapGuardApplication` real, sem runner próprio:** recusado. Exigiria uma interface de entrada no código de produção ou no `androidTest` e misturaria o processo real com o teste. O `HiltTestApplication` é o padrão da skill.
- **Instalar as iscas pelo Gradle (`:decoy-app:install<Variante>Debug`):** recusado. O plano manda `adb install`, o caminho do runbook, e o script fica com um caminho só para o CI e o aparelho. A mutação 3 do BATCH-01 mostrou que o Gradle grava o mesmo instalador (`null` na API 37), então a troca não tira o S1. Quem tira é um instalador confiável (`adb install -i com.android.vending`, mutação 3b).
- **Script dentro do `script:` da action:** recusado. A action roda cada linha num shell separado, então laços e variáveis não passam de uma linha para outra.
- **Job do emulador com `needs: build`:** recusado. Dobraria o tempo total e deixaria de reportar resultado quando o build falha.

## Emenda 1.1 do contrato — detalhe do BATCH-02

O contrato deixava os arquivos do BATCH-02 para serem detalhados quando o batch começasse, como nas SPEC-020 e SPEC-021. Relidos o plano, este documento, a spec, o aceite e o runbook, **nada muda no comportamento**. A estimativa continua ~385.

- **Tarefas, um commit cada:**
  1. **Script (`rodar`), tarefa 8 do plano:**
     - um terceiro argumento opcional, `testes` (classes ou `Classe#metodo`, separados por vírgula). Quando ele vem, vai no argumento `class` da instrumentação, e um nome sem ponto ganha o pacote `io.github.valossa515.tapguard.scan`. Quando não vem, o script passa `notClass=io.github.valossa515.tapguard.scan.DeviceScanTest`: **os testes de aparelho saem do CI** sem mudar o `ci.yml`, que já chama `rodar` sem argumentos;
     - `INSTALAR=0` pula o `adb install`, o que vale para o roteiro do A54. As iscas são instaladas uma vez, no passo 5, com a reação do Play Protect anotada. Reinstalar a cada rodada faria o Play Protect verificar de novo e misturaria o C-24.
     - O `ci.yml` não muda: o script basta, como o contrato previa.
  2. **Casos 2 e 3 da #17 (C-04 e C-05):** `HceCasesTest`.
  3. **S4 da `full` pela chave (C-07):** `FullAccessibilityScanTest`.
  4. **Testes de aparelho (C-20, C-21 e C-23):** `DeviceScanTest`.
  5. **Documentação:** roteiro no runbook e resultados, conforme o plano (tarefas 9 e 10).
- **Ajudante comum, `DecoyScan.kt`** (`app/src/androidTest/.../scan`):
  - acha a isca no relatório (falha com a mensagem do BATCH-01);
  - confere a regra “contém e nunca” com o score e o instalador, aceitando sinais esperados, proibidos e score base diferentes dos do `DecoyVariant` (o S4 da `full`);
  - roda um comando pelo shell da instrumentação (`UiAutomation.executeShellCommand`, com a saída lida até o fim para esperar o comando).

  O `DecoyScanTest` passa a usá-lo, sem mudar o que confere.
- **Devolução do estado:**
  - o estado anterior é lido antes, pelo `PackageManager` (`getComponentEnabledSetting` e `getApplicationEnabledSetting`) ou pelo `Settings.Secure`;
  - no `finally`, o estado é devolvido com o comando que corresponde a ele:
    - `pm default-state`, `pm enable`, `pm disable` ou `pm disable-user`;
    - `settings put secure enabled_accessibility_services <antes>`, ou `settings delete` se a chave estava vazia;
  - depois, uma asserção exige o valor igual ao de antes (STATE_NOT_RESTORED).

  O teste da `full` não mexe em `accessibility_enabled`, porque o S4 lê só a chave (runbook). Variante fora do argumento `decoys`: `assumeTrue` **antes de qualquer comando**. Assim, no A54, sem a `full`, a chave nunca é tocada.
- **Testes de aparelho:**
  - **C-21:** bancos (`KnownBanks`) e carteiras (`KnownWallets`) com instalador em `TrustedStores` têm de estar em `GREEN`;
  - **C-20:** um imitador com pacote fictício e o rótulo real de cada banco da `KnownBanks` instalado passa pelo `BankLookalikeCollector` do grafo e tem de ganhar o S9;
  - **C-23:** a primeira varredura, medida com `SystemClock.elapsedRealtime`, até 5 s.

  Sem banco ou carteira da loja no aparelho, o C-20 e o C-21 são ignorados com `assumeTrue` e o motivo. O log (`TapGuardE2E`) leva só contagens e tempos. A mensagem de falha leva só o que precisa ser corrigido:
  - no C-20, a marca e o rótulo real;
  - no C-21, o pacote da lista pública, o instalador, os sinais e o nível.
- **Cenários:** os seis do `test-strategy` do contrato, um teste cada, com os nomes em camelCase.

## Emenda 1.2 do contrato — caso 2 sem `pm disable`

No emulador da API 37, `pm disable` do serviço da `hce` falhou com `SecurityException: Shell cannot change component state … to 2`. O shell só muda o estado de um componente de app `testOnly`, e a isca de debug não é. O `pm disable-user` do app inteiro é permitido.

**Decisão do usuário:** o caso 2 chama `setComponentEnabledSetting` com `CHANGE_COMPONENT_ENABLED_STATE` adotada do shell (`UiAutomation.adoptShellPermissionIdentity`, API 29+). É o mesmo estado que um app de golpe põe no próprio serviço.
- Abaixo da API 29, o caso é ignorado com o motivo; o C-04 fica sem conferência na API 26.
- O nome do teste passa a `hceServiceDisabledAtRuntimeKeepsS3AndIsRestored`.
- A devolução usa o mesmo caminho, com o valor lido antes.
- A BR-004 e o AC-004 da spec, que dizem `pm disable`, ficam registrados no plano como a rever.

**Alternativas recusadas pelo usuário:**
- marcar a isca como `testOnly` (muda o `decoy-app`, fora do escopo);
- deixar o C-04 sem conferência em todo lugar.

## Risks

- **A API 26 no runner:** a imagem antiga pode ser lenta ou instável. Mitigação: `fail-fast: false`, `timeout-minutes: 45` e o tempo de cada API registrado no primeiro envio (BATCH-01 ou BATCH-02).
- **Emulador local diferente do CI:** só a API 37 com Play Store existe nesta máquina. Ela é a mais próxima do A54, mas não testa as APIs do CI. Fica registrado no PR.
- **HCE no emulador sem o recurso:** se o `PackageManager` não achar o serviço, os testes de S3 falham no emulador; isso vira divergência (plano).
- **Memória local:** 3,7 GB livres. O emulador (2 GB) e o Gradle rodam um de cada vez, como nas mutações da SPEC-021.

## Estimativa revista (arquivos do contrato)

| Arquivo | BATCH-01 | BATCH-02 |
| --- | ---: | ---: |
| `gradle/libs.versions.toml` | 4 | — |
| `app/build.gradle.kts` | 10 | — |
| `HiltTestRunner.kt` | 22 | — |
| `.github/scripts/ponta-a-ponta.sh` | 70 | 5 (filtro dos testes de aparelho) |
| `.github/workflows/ci.yml` (job `e2e`) | 85 | 5 |
| **Código, configuração e CI** | **191** | **10** |
| `DecoyVariant.kt` | 85 | — |
| `DecoyScanTest.kt` | 130 | — |
| `HceCasesTest`, `FullAccessibilityScanTest`, `DeviceScanTest` | — | 300 |
| **Testes** | **215** | **300** |
| Margem (25% dos testes) | 54 | 75 |
| **Total** | **~460** | **~385** |

- **Spec:** 845 (era 795). O BATCH-01 subiu porque o plano não previa o script (~70 linhas) e porque o job do CI ficou com a detecção de código repetida.
- **Isenção do detekt:** a do plano (~5 linhas) não entra.
- **Limite:** os dois batches continuam abaixo de 500.
