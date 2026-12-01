# Architecture: SPEC-020 — App isca básico (`nfcOnly` e `hce`)

> Entrada: `.agent/plans/spec-020-app-isca.md`, `.agent/specs/features/spec-020-app-isca.spec.toon` (FT-020 v1.1), `.agent/specs/acceptance/spec-020-app-isca.acceptance.toon` (v1.1).
> Contrato: `.agent/specs/contracts/spec-020-app-isca.contract.toon` (v1.1) · revisão do architect em 2026-12-01 · emenda 1.1 no BATCH-01.

**Resultado da revisão: aprovada sem mudança de comportamento.** As quatro decisões do usuário e os dois batches ficam. Mudam a configuração de build (detekt e lint nas pastas das variantes), os nomes, a estimativa (580 → 660, cada batch abaixo de 500) e entra uma verificação no CI para a mutação "tirar o passo de artefato". Pela instrução do usuário, o fluxo segue direto para o BATCH-01.

## Summary

O `decoy-app` ganha uma dimensão de product flavors (`signals`) com `nfcOnly` (BATCH-01) e `hce` (BATCH-02), cada uma com `applicationIdSuffix`. A tela é uma `android.app.Activity` do framework com um layout XML, sem nenhuma dependência de produção. O serviço de HCE da `hce` fica em `src/hce/kotlin`, para que o APK da `nfcOnly` não leve código de HCE. Os testes são Robolectric (JUnit 4) por variante. O build passa a analisar com detekt e lint as pastas das variantes, que hoje escapam. O CI publica um APK por variante, e o job "Regras do projeto" confere que cada variante tem o seu passo de artefato.

## Pattern Analysis

| Padrão existente | Exemplos | Seguido em |
| --- | --- | --- |
| Teste do manifesto mesclado com Robolectric `@Config(sdk = [36])` e conjunto esperado escrito à mão | `app/.../MergedManifestTest.kt`, `core-detection/.../LibraryManifestTest.kt` | `decoy-app/src/test/.../MergedManifestTest.kt` |
| Valores esperados escritos à mão, nunca lidos da produção | `ExpectedKnownWallets`, `ExpectedKnownBankApps`, `ExpectedKnownCloneApps`, `RiskScoreConfig` nunca lido nos testes | rótulos, applicationIds, textos da tela e AID literais nos testes |
| `source.from(...)` no bloco `detekt` para pasta que a tarefa não lê | `core-domain/build.gradle.kts` (`src/testFixtures/kotlin`) | `decoy-app/build.gradle.kts` (todas as pastas `src/*/kotlin`) |
| Passo de CI que confere arquivos do repositório em "Regras do projeto" | "Nenhum manifesto declara INTERNET", "Regras de backup no manifesto", "Scripts shell com final de linha LF" | "APK de cada variante da isca publicado" |
| Upload de artefato por SHA com `if-no-files-found: error` | "Publica o APK de debug" (`app-debug`) | um passo por variante |
| Strings pt-BR em recurso | `app/src/main/res/values/strings.xml` | `decoy-app/src/main/res/values/strings.xml` e por variante |

## Provas no projeto descartável

Clone local do repositório em `main` (334ba0e), no scratchpad, com as duas variantes montadas como o plano propõe. Uma sonda de cada vez e o `./gradlew :decoy-app:build` completo (JDK 21, Windows):

| Ferramenta | Sem configuração | Resultado | Correção | Com a correção |
| --- | --- | --- | --- | --- |
| **detekt** | Violação (`FunctionOnlyReturningConstant`) em `src/hce/kotlin`, `src/nfcOnly/kotlin`, `src/testHce/kotlin`, `src/testNfcOnly/kotlin` | **Build passa** nas quatro (tarefa `detekt` "UP-TO-DATE"). Controle: a mesma violação em `src/main/kotlin` derruba | `detekt { source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") }) }` | **Build falha** nas quatro, com a regra citada; build limpo verde. A mesma correção já achou uma linha longa demais numa sonda de `src/testHce`, que antes passava |
| **ktlint** | Violação (`no-multi-spaces`) nas mesmas quatro pastas | **Build falha** em todas: o ktlint-gradle 14.2.0 cria `ktlint<Pasta>SourceSetCheck` por pasta Android (`ktlintHceSourceSetCheck`, `ktlintTestNfcOnlySourceSetCheck`...) | nenhuma | — |
| **lint** | Erro `NewApi` (`windowInsetsController`, API 30) em `src/main`, `src/hce` e `src/nfcOnly` | `main` e `hce` derrubam (`lintHceDebug`); **`nfcOnly` passa**: o `lint` do `check` só analisa a variante padrão (`hceDebug`); os `lintVital*Release` só olham problemas fatais | `tasks.named("check") { dependsOn(<lint de cada flavor em debug>) }`, gerado de `android.productFlavors` | `check` roda `lintNfcOnlyDebug` e `lintHceDebug`; `NewApi` derruba nas três pastas; build limpo verde |

O ktlint-gradle guarda em cache o resultado de arquivos já apagados: depois de remover uma sonda, o relatório antigo continua falhando até um `clean`. Não afeta o CI (que começa do zero), mas a conferência por mutação roda com `clean` entre os casos que tocam o ktlint.

Outras respostas do clone (Robolectric 4.18, SDK 36):

| Pergunta | Resposta | Uso |
| --- | --- | --- |
| `context.packageName` num teste de variante | Já com o sufixo (`…decoy.nfconly`, `…decoy.hce`) | teste do applicationId |
| `uses-feature` não obrigatório | `PackageInfo.reqFeatures` com `GET_CONFIGURATIONS`: `android.hardware.nfc`, `flags = 0` (sem `FLAG_REQUIRED`) | teste do `uses-feature` |
| Consulta do ADR-018 sobre o próprio manifesto | `queryIntentServices(HOST_APDU_SERVICE, MATCH_DISABLED_COMPONENTS)` acha o serviço, com `BIND_NFC_SERVICE` e exportado (sem o `installService` da SPEC-013) | BATCH-02 |
| Meta-data do serviço | `getServiceInfo(…, GET_META_DATA)` + `loadXmlMetaData(pm, "android.nfc.cardemulation.host_apdu_service")` devolve o XML com `aid-group category=other` e o `aid-filter` | BATCH-02 |
| `sendResponseApdu` aparece no log? | Só depois de rodar o looper principal: `ApduService` / ERROR "Response not sent; service was deactivated." | BATCH-02: o teste roda `shadowOf(getMainLooper()).idle()` antes de exigir o `ShadowLog` vazio |
| Pastas do app no Robolectric | `dataDir` com `databases` e `files` criadas vazias pelo próprio Robolectric | o teste confere `fileList()`, `databaseList()` e a pasta `shared_prefs`, não o `dataDir` inteiro |
| Quais testes o `./gradlew build` roda | Só `testNfcOnlyDebugUnitTest` e `testHceDebugUnitTest` (AGP 9) | corrige o plano ("quatro variantes") |
| Pasta de teste sem nenhum teste | O Gradle 9 falha (`failOnNoDiscoveredTests`) | o BATCH-01 não cria `src/testHce` |
| APKs | `build/outputs/apk/<flavor>/debug/decoy-app-<flavor>-debug.apk`; `aapt2 dump badging`: pacote com sufixo, só `android.permission.NFC`, `uses-feature-not-required: android.hardware.nfc`, rótulo certo | caminhos do CI |

## Revisão dos nomes

| Nome | Veredito | Motivo |
| --- | --- | --- |
| Dimensão `sinais` | **`signals`** | Identificadores de build e de código ficam em inglês (`RiskScoreConfig`, `InstallSourceCollector`); textos em pt-BR ficam nos recursos |
| Flavors `nfcOnly`, `hce` | Mantidos | Nomes da §11 |
| Sufixos `.nfconly`, `.hce` | Mantidos | Decisão do usuário; pacote em minúsculas |
| `DecoyActivity` | Mantido | Prefixo do módulo; uma tela só |
| `DecoyApduService` | Mantido | "Apdu" diz o que recebe; o `HostApduService` do Android já diz que é HCE |
| `activity_decoy`, `decoy_screen_title`, `app_name`, `decoy_service_description`, `decoy_apdu_service` | Novos | Convenção de recursos do Android (`activity_*`, `app_name`) |
| `ic_launcher`, `ic_launcher_foreground`, `ic_launcher_background` | Novos | Nomes padrão do ícone adaptativo |
| `MergedManifestTest` (src/test), `DecoyActivityTest`, `NfcOnlyManifestTest`, `HceManifestTest`, `DecoyApduServiceTest` | Novos | Mesmo nome do teste de manifesto do `app`; um teste por variante para o que só ela tem |
| Artefatos `decoy-nfcOnly-debug`, `decoy-hce-debug` | Mantidos | Mesmo formato de `app-debug` (módulo-variante-tipo) |

## Layer Decisions

| Parte | Decisão | Justificativa |
| --- | --- | --- |
| Build | `flavorDimensions += "signals"`; `nfcOnly` e `hce` com `applicationIdSuffix`; `defaultConfig.applicationId` e `namespace` ficam `…decoy` | ADR-011 continua valendo para a base; sufixo pela decisão do usuário |
| Build | `testOptions.unitTests.isIncludeAndroidResources = true`; `testImplementation` de `robolectric` e `androidx-test-core`; nenhuma dependência de produção | Igual ao `app`; o módulo "depende de nada" (§7) |
| Build | detekt lê `fileTree("src") { include("*/kotlin/**/*.kt") }`; `check` depende do lint de cada flavor em debug, gerado de `android.productFlavors` | Provas acima. A forma genérica cobre as variantes da SPEC-021 sem editar a lista |
| Tela | `android.app.Activity` com `setContentView(R.layout.activity_decoy)`; o layout tem `fitsSystemWindows` e dois `TextView`: `@string/decoy_screen_title` e `@string/app_name` | Sem código de interface; com targetSdk 36 a tela é de borda a borda e o `fitsSystemWindows` afasta o texto das barras |
| Manifesto `main` | `uses-permission NFC`; `uses-feature android.hardware.nfc required=false`; `application` com `label=@string/app_name` e `icon=@mipmap/ic_launcher`; `DecoyActivity` exportada com `MAIN`/`LAUNCHER` | BR-003 e BR-004 |
| Ícone | Adaptativo em `mipmap-anydpi` (minSdk 26 dispensa PNG e o sufixo `-v26`): frasco branco (vetor) em `main`, fundo `@color/ic_launcher_background` por variante (âmbar na `nfcOnly`, vermelho na `hce`) | Proposta do plano |
| Serviço (BATCH-02) | Classe em `src/hce/kotlin`; manifesto em `src/hce/AndroidManifest.xml`; meta-data em `src/hce/res/xml/decoy_apdu_service.xml` | O APK da `nfcOnly` não leva código de HCE; o detekt já lê a pasta |
| CI | Um `upload-artifact` por variante no job "Build e testes" (BATCH-01: `nfcOnly`; BATCH-02: `hce`); passo novo "APK de cada variante da isca publicado" em "Regras do projeto": para cada `create("<flavor>")` do `decoy-app/build.gradle.kts`, exige no `ci.yml` o `name: decoy-<flavor>-debug` e o caminho do APK | Pega a mutação "tirar o passo de artefato", que nenhum teste pegaria, e uma variante nova sem artefato na SPEC-021 |

## Dependencies

- **Reusing:** catálogo (`robolectric`, `androidx-test-core`, `junit4`), o SHA do `actions/upload-artifact` v7.0.2 já usado no CI.
- **New:** nenhuma no catálogo; `decoy-app` passa a usar duas bibliotecas de teste que já existem lá.

## Database Changes

Nenhuma.

## Test Strategy Rationale

- Tudo em Robolectric (JUnit 4), `@Config(sdk = [36])`: a isca não tem ramo por versão, então só o targetSdk (`conventions.md`).
- `src/test` roda nas duas variantes: o que vale para qualquer isca (permissões, `INTERNET`, `uses-feature`, `Application` do framework, receptores e provedores, a tela). `src/testNfcOnly` e `src/testHce` cobrem o que só a variante tem (applicationId, rótulo, serviços, exportados).
- O texto da tela é conferido contra o rótulo carregado do pacote no teste comum e contra o literal no teste da variante: juntos provam que a tela da `nfcOnly` mostra "Teste Tap Guard NFC" sem ler `R.string` como valor esperado.
- O `Activity` não tem lógica; o teste dele existe pelo AC-003 (tela identifica o app de teste).
- Fica fora: instalação por `adb`, detecção pelo `ScanDevice` e casos da #17 (SPEC-022).

## Estimativa contra os arquivos do contrato

| Arquivo | BATCH-01 | BATCH-02 |
| --- | ---: | ---: |
| `decoy-app/build.gradle.kts` | 32 | 4 |
| Manifestos (`main`; `hce`) | 22 | 18 |
| `DecoyActivity.kt` | 14 | — |
| `activity_decoy.xml` | 24 | — |
| Strings e cores por variante e `main` | 16 | 10 |
| Ícone (`ic_launcher.xml`, `ic_launcher_foreground.xml`) | 24 | — |
| Meta-data e `DecoyApduService.kt` | — | 36 |
| `ci.yml` (artefato; verificação das variantes) | 30 | 9 |
| **Código e recursos** | **162** | **77** |
| `MergedManifestTest` (comum) | 85 | — |
| `DecoyActivityTest` | 40 | — |
| `NfcOnlyManifestTest` / `HceManifestTest` | 55 | 95 |
| `DecoyApduServiceTest` | — | 100 |
| `DecoyAppSmokeTest` removido | −9 | — |
| **Testes** | **171** | **195** |
| Margem de testes (~25%) | 43 | 49 |
| **Total** | **~376** | **~321** |

Total da feature: 697, arredondado para **`estimate-lines: 700`** (emenda 1.1 da feature; era 580). O BATCH-01 sobe de ~280 para ~376 pelo layout, pelo ícone e pela verificação do CI; continua abaixo de 500. Dois batches mantidos.

## Trade-offs & Alternatives Considered

- **Classe do serviço em `src/main`, declarada só no manifesto da `hce`** (rejeitada): resolveria o detekt só para o código de produção (os testes em `src/testHce` continuariam fora) e poria código de HCE no APK da `nfcOnly`.
- **Lista explícita de pastas no detekt** (`source.from(files("src/hce/kotlin", ...))`, como o `core-domain`): rejeitada porque a SPEC-021 traz três variantes e uma pasta esquecida passaria em silêncio; o `fileTree` pega qualquer `src/*/kotlin`.
- **`lint` com uma variante padrão escolhida (`isDefault`)**: continuaria analisando uma só.
- **Um `upload-artifact` com os dois caminhos**: o `if-no-files-found: error` só falha se nenhum arquivo existir (plano).
- **Conferir o passo de artefato por teste Gradle**: o teste não vê o `ci.yml` de forma natural; o passo em "Regras do projeto" segue o padrão dos outros guardas.
- **Tela em código (`TextView` criado no `onCreate`)**: igual em linhas, mas o layout dispensa código e deixa o `fitsSystemWindows` declarado.

## Emenda 1.1 — detekt nas pastas de teste das variantes (BATCH-01)

Com a correção do detekt, os testes da `nfcOnly` falharam na regra `FunctionNaming` (nomes entre crases). Na configuração padrão do detekt 1.23.8, nove regras ativas isentam só caminhos como `**/test/**` e `**/androidTest/**`: `TooManyFunctions`, `InstanceOfCheckForException`, `ThrowingExceptionsWithoutMessageOrCause`, `TooGenericExceptionCaught`, `FunctionNaming`, `ForEachOnRange`, `SpreadOperator`, `UnsafeCallOnNullableType` e `MagicNumber` (listas lidas do `default-detekt-config.yml` do jar). `src/testNfcOnly` não casa com nenhum, e seria analisada como produção.

Decisão: `decoy-app/detekt.yml` repete a lista padrão de cada uma dessas regras e acrescenta `**/src/test*/**`; o bloco `detekt` passa a usar `buildUponDefaultConfig = true` com esse arquivo, como `app` e `core-domain`. Conferido: em `src/testNfcOnly`, `FunctionOnlyReturningConstant` (fora da lista) continua derrubando; em `src/nfcOnly`, `MagicNumber` continua derrubando. Alternativas rejeitadas: `@Suppress` nos testes (proibido); nomes de teste sem crases só nas pastas das variantes (divergiria do resto do projeto); tirar as pastas de teste do detekt (voltaria ao problema da revisão).

Estimativa: +27 linhas no BATCH-01 (~403); feature ~724.

## Risks

- Tirar um `create("...")` sem tirar o passo de artefato não falha a verificação (ela só exige artefato para as variantes que existem); o `if-no-files-found: error` do passo órfão falha o build. Coberto.
- O lint passa a rodar duas vezes no `decoy-app` (uma por variante): alguns segundos a mais no CI.
- O ktlint-gradle em cache incremental (acima): só no ciclo local.
