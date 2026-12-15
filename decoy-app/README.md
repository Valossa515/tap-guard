# decoy-app

App isca inofensivo com o perfil de um app de golpe. É o alvo dos testes de detecção: nunca se usa malware real. A isca existe só para disparar sinais de propósito, sem fazer nada de verdade (especificação, seção 11; ADR-009 e ADR-024).

> **Estado (SPEC-021 concluída):** as cinco variantes da seção 11 estão prontas: `nfcOnly` e `hce` (SPEC-020), `hceDisabled`, `full` e `lookalike` (SPEC-021, #16). O teste ponta a ponta (SPEC-022, #17) foi concluído em 2026-12-06, nos emuladores das APIs 26, 31, 34 e 37 e no A54.

## Variantes

Uma dimensão de product flavors (`signals`), uma variante por combinação de sinais. Cada uma tem `applicationIdSuffix`, para ficarem instaladas juntas no mesmo aparelho.

| Variante | applicationId | Nome | O que declara | Sinais esperados (instalada por `adb`) | Nível |
| --- | --- | --- | --- | --- | --- |
| `nfcOnly` | `io.github.valossa515.tapguard.decoy.nfconly` | Teste Tap Guard NFC | só `android.permission.NFC` | S1, S2 (score 45); mais S6 nos 7 dias depois de instalar (55) | Amarelo |
| `hce` | `io.github.valossa515.tapguard.decoy.hce` | Teste Tap Guard HCE | `NFC` e um serviço de HCE que não responde a nada | S1, S2, S3 (65); mais S6 (75) | Vermelho |
| `hceDisabled` | `io.github.valossa515.tapguard.decoy.hcedisabled` | Teste Tap Guard HCE Off | O mesmo da `hce`, com o serviço desligado no manifesto (`android:enabled="false"`) | S1, S2, S3 (65); mais S6 (75) | Vermelho |
| `full` | `io.github.valossa515.tapguard.decoy.full` | Teste Tap Guard Completo | `NFC`, o serviço de HCE da `hce`, um serviço de acessibilidade que não faz nada, e `SYSTEM_ALERT_WINDOW`, `READ_SMS` e `RECEIVE_SMS` só declaradas | S1, S2, S3, S5, S8 (85); mais S6 (95). Com a acessibilidade ligada à mão, mais S4: 100 (teto), com ou sem S6 | Vermelho |
| `lookalike` | `io.github.valossa515.tapguard.decoy.lookalike` | Banco Tap Guard Teste | só `NFC`; o nome lembra o do banco fictício "Tap Guard Teste" | **No debug do Tap Guard:** S1, S2, S9 (65); mais S6 (75). **No release:** S1, S2 (45); mais S6 (55) | Vermelho no debug; amarelo no release |

- **S1:** `adb install` grava como instalador `null` ou `com.android.shell`, conforme a versão do Android; os dois dão S1 (ADR-017). Na SPEC-022, apareceu `null` nas APIs 26, 31, 34 e 37 e no A54 (Android 17).
- **S6** aparece sozinho por 7 dias depois de instalar ou reinstalar e não muda o nível. A SPEC-022 confere que os sinais **contêm** os esperados.
- **Nunca, em nenhuma variante:** S7 (o serviço de HCE é da categoria `other`). S9 só na `lookalike`, e só no debug do Tap Guard: os nomes das outras ("Teste Tap Guard …") não lembram banco. Fora da `full`, também nunca S4, S5 e S8: a única permissão é `NFC`.
- **`full` e o S4:** o S4 só conta com o serviço de acessibilidade **ligado** (ADR-019); instalar não liga. Ligado à mão, o serviço continua sem fazer nada: não pede eventos nem o conteúdo das janelas. Como ligar e desligar: `.agent/runbook.md`.
- **`full`, S5 e S8:** contam a permissão declarada, não a concedida (ADR-019). A isca nunca pede essas permissões nem abre a tela de sobreposição das configurações, e não tem receptor de SMS.
- **`hceDisabled` e o S3:** a consulta do inventário usa `MATCH_DISABLED_COMPONENTS` (ADR-018), então o serviço desligado conta para o S3. O passo do pagamento padrão consulta sem o flag (ADR-021) e não o vê: nunca S7. A variante existe para a SPEC-022 conferir isso num aparelho (caso 1 do comentário da #17). **Se lá o serviço desligado não voltar**, o S3 some, a `hceDisabled` fica com 45 (55 com S6), amarela, e o ADR-018 e o inventário precisam ser revistos.
- **`lookalike` e o S9:** o S9 decide o nível; sem ele, a `lookalike` fica como a `nfcOnly`. Ver a seção abaixo.
- Marcada como confiável no Tap Guard, a isca fica verde (regra 2).

## Banco fictício e a `lookalike`

| Item | Valor |
| --- | --- |
| Isca | Só textos e cor (`src/lookalike/res/values`): nome "Banco Tap Guard Teste", fundo vermelho. Sem manifesto próprio, sem código e sem o serviço de HCE |
| Banco fictício | `KnownBankApp("Tap Guard Teste", "io.github.valossa515.tapguard.testbank")`, em `app/src/debug/.../di/TestBanks.kt`. O pacote não existe e é diferente do da isca |
| Release do Tap Guard | `app/src/release/.../di/TestBanks.kt` é vazio. O passo "Banco de teste só no APK de debug" do CI procura o nome e o pacote nos dex do APK de release e falha se achar |
| Onde entra | Só no S9 do `DetectionModule` (`KnownBanks.apps + TestBanks.apps`). O S1 continua só com os bancos reais: a exceção de clonagem não vale para o banco fictício |

- **Por que casa:** o esqueleto do rótulo é `bancotapguardteste`. Sem o prefixo `banco`, sobra `tapguardteste`, igual ao esqueleto de "Tap Guard Teste" (distância 0; o limite para 13 letras é 2; ADR-020).
- **Não imita banco real:** contra `KnownBanks.apps` sozinha, "Banco Tap Guard Teste" e "Tap Guard Teste" não ganham S9 (`app/src/test/.../di/FictitiousBankNameTest`). Por isso a `lookalike` fica amarela no release.
- **Por que só no debug:** o banco fictício é um alvo de teste e não deve existir no app que vai para as pessoas. A SPEC-022 roda o teste instrumentado no debug, onde ele existe.
- **Rótulo em dois módulos:** "Banco Tap Guard Teste" e o pacote `…decoy.lookalike` estão escritos à mão no `LookalikeManifestTest` (aqui) e no `TestBanksTest` do `app`, porque o `app` não depende do `decoy-app`. Mudar um exige mudar o outro; os testes de cada módulo não pegam a diferença, só a SPEC-022.

## Serviço de HCE (`hce`, `hceDisabled` e `full`)

A classe, o meta-data e a descrição ficam na pasta compartilhada `src/hceService`, que o `build.gradle.kts` soma às fontes das variantes que declaram o serviço (`kotlin.directories.add` e `res.directories.add`, num laço sobre `listOf("hce", "hceDisabled", "full")`). Cada variante só declara o `<service>` no próprio manifesto. O ajudante de teste que lê o meta-data (`src/testHceService/.../AidGroup.kt`) entra do mesmo jeito nas fontes de teste delas.

| Item | Valor |
| --- | --- |
| Classe | `DecoyApduService` (`src/hceService/kotlin`), subclasse de `HostApduService`, sem campos e só com os dois métodos do serviço. O APK da `nfcOnly` não leva essa classe |
| Manifesto | `src/hce/AndroidManifest.xml`, `src/hceDisabled/AndroidManifest.xml` e `src/full/AndroidManifest.xml`: `android:exported="true"`, `android:permission="android.permission.BIND_NFC_SERVICE"`, filtro `android.nfc.cardemulation.action.HOST_APDU_SERVICE` e meta-data `android.nfc.cardemulation.host_apdu_service`. Só a `hceDisabled` tem `android:enabled="false"` |
| Meta-data | `src/hceService/res/xml/decoy_apdu_service.xml`: descrição em pt-BR ("Serviço de teste do Tap Guard (não responde a nada)") e uma `aid-group` de categoria `other` com um só AID |
| AID | `F05441504755415244484345`: `F0` seguido de `TAPGUARDHCE` em ASCII |
| `processCommandApdu` | Devolve `null` para qualquer comando, sem ler os parâmetros; nunca chama `sendResponseApdu` |
| `onDeactivated` | Corpo só com comentário: não há estado a desfazer |

- **Por que exportado, com `BIND_NFC_SERVICE` e meta-data:** é o que o inventário procura para o S3 (ADR-018) e o que o sistema NFC exige para registrar o serviço. A isca é um HCE de verdade, como o de um golpe.
- **Por que esse AID:** AID começando por `F` é da categoria "proprietário, não registrado" da ISO/IEC 7816-5 e não colide com AID de bandeira (`A0` + RID). Sem PPSE (`2PAY.SYS.DDF01`) nem PSE (`1PAY.SYS.DDF01`): uma maquininha começa pelo PPSE e o Android só entrega ao serviço comandos que selecionam um AID dele, então **um terminal de pagamento nunca conversa com a isca**. O `TAPGUARDHCE` aparece em qualquer registro de comunicação NFC.
- **Por que `other`:** o serviço não aparece em "Pagamentos por aproximação" e não pode virar o app de pagamento padrão (sem S7).
- **Por que `null`:** para o `HostApduService`, `null` quer dizer "sem resposta agora"; como `sendResponseApdu` nunca é chamado, o leitor fica sem resposta e desiste por tempo esgotado. Nenhum byte sai, nem um código de status.

## Serviço de acessibilidade (só na `full`)

| Item | Valor |
| --- | --- |
| Classe | `DecoyAccessibilityService` (`src/full/kotlin`), subclasse de `AccessibilityService`, sem campos e só com `onAccessibilityEvent` e `onInterrupt`, os dois com corpo só de comentário. Sem `android.util.Log`, `performGlobalAction`, `getRootInActiveWindow` nem `onServiceConnected` |
| Manifesto | `src/full/AndroidManifest.xml`: `android:exported="true"`, `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`, filtro `android.accessibilityservice.AccessibilityService` e meta-data `android.accessibilityservice`. Sem `android:label`: em Configurações › Acessibilidade aparece o nome do app |
| Configuração | `src/full/res/xml/decoy_accessibility_service.xml`: só `android:description` ("Serviço de teste do Tap Guard. Não lê a tela e não faz nada.") e `android:canRetrieveWindowContent="false"`. Sem `accessibilityEventTypes` (fica 0: nenhum evento é entregue), sem flags, gestos, filtro de teclas nem tela de configurações |

- **Por que exportado:** é o valor que todo serviço de acessibilidade com filtro tinha antes da API 31, e o sistema certamente o liga. Não fica aberto a outros apps: `BIND_ACCESSIBILITY_SERVICE` é de nível signature e só o sistema a tem. Que o sistema liga o serviço é conferido em aparelho na SPEC-022.
- **Por que existe:** para o inventário achar um serviço de acessibilidade declarado, como num golpe, e para a SPEC-022 conferir o S4 com ele ligado. Ao ligar, o Android mostra o aviso de "controle total"; a isca não usa nada disso.
- **`uses-feature android.hardware.telephony` com `required="false"`:** as permissões de SMS fazem a Play supor que o app exige telefonia, e o lint falha (`PermissionImpliesUnsupportedChromeOsHardware`). Não obrigatória, a `full` instala também em emulador ou tablet sem chip.

## Tela, nome e ícone

- Uma `android.app.Activity` (`DecoyActivity`) com `activity_decoy.xml`: "App de teste do Tap Guard" e, embaixo, o nome da variante. Sem AndroidX nem Compose: o módulo não tem dependência de produção.
- Nome por variante em `src/<variante>/res/values/strings.xml`.
- Ícone adaptativo: frasco de laboratório branco igual em todas; o fundo é da variante (âmbar na `nfcOnly`, vermelho na `hce`, na `hceDisabled`, na `full` e na `lookalike`), a cor do nível esperado (a da `lookalike`, no debug do Tap Guard). Não lembra banco, carteira nem o Tap Guard.
- A `lookalike` tem a palavra "Banco" no nome de propósito, mas o nome também traz "Teste", e a tela diz "App de teste do Tap Guard".

## Dependências

- **Módulos:** nenhum.
- **Plugins:** `com.android.application` (Kotlin embutido do AGP 9), ktlint e detekt.
- **Testes:** JUnit 4, Robolectric 4.18 e `androidx.test:core` (só `testImplementation`).
- **applicationId base e namespace:** `io.github.valossa515.tapguard.decoy` (ADR-011) · minSdk 26 · targetSdk 36 · compileSdk 37.

## Regras

- Inofensiva e sem `android.permission.INTERNET`. Fora da `full`, a única permissão é `NFC`; a `full` também declara sobreposição e SMS, sem nunca pedi-las nem usá-las. Não lê, não guarda e não registra nada em log.
- Instalada por `adb install`, para simular origem fora da loja. **Não vai para loja nenhuma** (sem assinatura de release, sem publicação) e não deve ir para aparelho de quem não é da equipe.
- **Play Protect:** pode avisar, bloquear a instalação, desativar ou remover uma variante (a `full` é a mais provável de ser barrada). Use só aparelho de teste e siga o `.agent/runbook.md`; a SPEC-022 registra o que aconteceu com cada variante.
- `uses-feature android.hardware.nfc` com `required="false"`: instala também em emulador sem NFC. A `full` declara também `android.hardware.telephony` não obrigatório.
- **Qualidade nas pastas das variantes (ADR-024):** o detekt lê todas as pastas `src/*/kotlin`, e a configuração comum do detekt (`config/detekt/detekt.yml`, desde a SPEC-031; antes, o `decoy-app/detekt.yml`) estende às pastas de teste das variantes (`src/test*`) as isenções de teste da configuração padrão. O `check` roda o lint de cada variante em debug (o `lint` sozinho só analisa a variante padrão), e o passo "Lint de cada variante no check" do CI falha se faltar uma. O ktlint já cria uma tarefa por pasta.

## Testes

Robolectric `@Config(sdk = [36])`, valores esperados escritos à mão. O `./gradlew build` roda os testes de unidade só nas variantes debug (padrão do AGP 9).

- `src/test` (todas as variantes): `MergedManifestTest` (`NFC` pedida, sem `INTERNET`, `uses-feature` não obrigatório, `Application` do framework, `DecoyActivity` lançadora e exportada, nenhum receptor ou provedor) e `DecoyActivityTest` (título e nome da variante na tela; depois de abrir a tela, nenhum pedido de permissão e nenhuma atividade iniciada, na tela nem na aplicação).
- **Permissões exatas por variante:** o conjunto exato fica no teste de cada variante, e não em `src/test`, porque as variantes não pedem as mesmas permissões. `nfcOnly`, `hce` e `hceDisabled` pedem exatamente `{NFC}`; a `full`, exatamente `{NFC, SYSTEM_ALERT_WINDOW, READ_SMS, RECEIVE_SMS}`.
- `src/testNfcOnly`: `NfcOnlyManifestTest` (applicationId, rótulo, permissões = `{NFC}`, nenhum serviço, a consulta de HCE do ADR-018 não acha nada, só a tela exportada).
- `src/testHce`: `HceManifestTest` (applicationId, rótulo, permissões = `{NFC}`, a mesma consulta do ADR-018 acha exatamente o serviço com `BIND_NFC_SERVICE` e exportado, que é o controle positivo do teste da `nfcOnly`; sem `MATCH_DISABLED_COMPONENTS` ela também acha o serviço, ligado, que é o controle da `hceDisabled`; exportados = tela e serviço; meta-data lido do `ServiceInfo` com uma `aid-group` `other` e só o AID proprietário; todo AID começa por `F`, tem de 5 a 16 bytes e não é PPSE nem PSE) e `DecoyApduServiceTest` (comandos escritos à mão, com `extras` nulo e não nulo: retorno `null`, entrada sem mudança, `ShadowLog` vazio depois de rodar o looper principal, nenhum arquivo, banco, preferência ou cache; por reflexão, a classe não tem campos nem métodos além de `processCommandApdu` e `onDeactivated`).
- `src/testHceDisabled`: `HceDisabledManifestTest` (applicationId, rótulo, permissões = `{NFC}`; a consulta do ADR-018 com `MATCH_DISABLED_COMPONENTS` acha exatamente o serviço, desligado, com `BIND_NFC_SERVICE` e exportado, e sem o flag não acha nada; a classe declarada está no APK e é um `HostApduService`; exportados = tela e serviço; meta-data igual ao da `hce`). O nome da classe é um literal: se a pasta compartilhada sair da variante, o teste ainda compila e falha. O `DecoyApduServiceTest` não roda aqui: a classe é a mesma da `hce`.
- `src/testLookalike`: `LookalikeManifestTest` (applicationId, rótulo "Banco Tap Guard Teste", permissões = `{NFC}`, nenhum serviço, a consulta de HCE do ADR-018 não acha nada, só a tela exportada). O rótulo e o pacote são os mesmos escritos à mão no `TestBanksTest` do `app`, com um comentário em cada teste apontando para o outro.
- `src/testFull`:
  - `FullManifestTest`: applicationId, rótulo, as quatro permissões exatas, `uses-feature` de NFC e de telefonia não obrigatórios, exportados = tela e os dois serviços, a consulta do ADR-018 acha o serviço de HCE ligado com `BIND_NFC_SERVICE`, meta-data do HCE igual ao da `hce`, e a consulta de serviços de acessibilidade acha exatamente o `DecoyAccessibilityService` com `BIND_ACCESSIBILITY_SERVICE`. Os nomes dos serviços são literais.
  - `DecoyAccessibilityServiceTest`, no estilo do `DecoyApduServiceTest`: eventos escritos à mão (janela, texto digitado, clique, notificação) e `null` voltam sem mudança; `onInterrupt` volta normalmente; depois do looper principal, `ShadowLog` vazio, nenhuma ação global e nenhum arquivo, banco, preferência ou cache. Por reflexão, ignorando membros sintéticos, sem campos e só os dois métodos. O meta-data lido do `ServiceInfo` tem a tag `accessibility-service` e exatamente os atributos `description` e `canRetrieveWindowContent` (falso).
- **O que a SPEC-022 conferiu** (testes instrumentados do `app`, emuladores das APIs 26, 31, 34 e 37 e o A54 com Android 17):
  - **Instalação:** `adb install` em emulador sem NFC; instalador `null`.
  - **Nível:** o `ScanDevice` real acha cada isca com o nível esperado (a `lookalike` vermelha no debug do Tap Guard).
  - **HCE desligado:** os três casos do comentário da #17 mantêm o S3.
  - **S4:** o da `full` pela chave, só no emulador.
  - **Play Protect:** no A54, não sinalizou nem removeu nenhuma das quatro iscas instaladas (a `full` nunca vai para aparelho pessoal).
- **Não conferidos:** a acessibilidade da `full` ligada pela tela (C-08: sem a imagem da API 34) e a `lookalike` contra o release do Tap Guard.

## Artefatos do CI

O job "Build e testes" publica um APK de debug por variante, ao lado do `app-debug`: `decoy-nfcOnly-debug` (`decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk`), `decoy-hce-debug` (`decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk`), `decoy-hceDisabled-debug` (`decoy-app/build/outputs/apk/hceDisabled/debug/decoy-app-hceDisabled-debug.apk`), `decoy-full-debug` (`decoy-app/build/outputs/apk/full/debug/decoy-app-full-debug.apk`) e `decoy-lookalike-debug` (`decoy-app/build/outputs/apk/lookalike/debug/decoy-app-lookalike-debug.apk`). O job "Regras do projeto" falha se uma variante declarada em `productFlavors` não tiver o seu passo de artefato, ou se esse passo não tiver o caminho do APK ou `if-no-files-found: error`. No mesmo job, o passo "Banco de teste só no APK de debug" confere que o banco fictício está no APK de debug do `app` e não no de release. Cada execução do CI assina com uma chave de debug nova: para trocar a isca por um APK de outra execução, `adb uninstall` antes.

## Comandos

```bash
./gradlew :decoy-app:build                     # ktlint, detekt, lint das variantes e testes
./gradlew :decoy-app:testNfcOnlyDebugUnitTest  # testes da nfcOnly
./gradlew :decoy-app:testHceDebugUnitTest      # testes da hce
./gradlew :decoy-app:testHceDisabledDebugUnitTest  # testes da hceDisabled
./gradlew :decoy-app:testFullDebugUnitTest     # testes da full
./gradlew :decoy-app:testLookalikeDebugUnitTest  # testes da lookalike
./gradlew :decoy-app:assembleNfcOnlyDebug      # APK em decoy-app/build/outputs/apk/nfcOnly/debug/
./gradlew :decoy-app:assembleHceDebug          # APK em decoy-app/build/outputs/apk/hce/debug/
./gradlew :decoy-app:assembleHceDisabledDebug  # APK em decoy-app/build/outputs/apk/hceDisabled/debug/
./gradlew :decoy-app:assembleFullDebug         # APK em decoy-app/build/outputs/apk/full/debug/
./gradlew :decoy-app:assembleLookalikeDebug    # APK em decoy-app/build/outputs/apk/lookalike/debug/

adb install decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk
adb install decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk
adb install decoy-app/build/outputs/apk/hceDisabled/debug/decoy-app-hceDisabled-debug.apk
adb install decoy-app/build/outputs/apk/full/debug/decoy-app-full-debug.apk   # só em aparelho de teste (Play Protect: runbook)
adb install decoy-app/build/outputs/apk/lookalike/debug/decoy-app-lookalike-debug.apk   # S9 só com o Tap Guard de debug
adb uninstall io.github.valossa515.tapguard.decoy.nfconly
adb uninstall io.github.valossa515.tapguard.decoy.hce
adb uninstall io.github.valossa515.tapguard.decoy.hcedisabled
adb uninstall io.github.valossa515.tapguard.decoy.full
adb uninstall io.github.valossa515.tapguard.decoy.lookalike
```
