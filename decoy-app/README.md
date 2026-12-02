# decoy-app

App isca inofensivo com o perfil de um app de golpe. É o alvo dos testes de detecção: nunca se usa malware real. A isca existe só para disparar sinais de propósito, sem fazer nada de verdade (especificação, seção 11; ADR-009 e ADR-024).

> **Estado (SPEC-021, BATCH-01):** variantes `nfcOnly` e `hce` (SPEC-020) e `hceDisabled` prontas. `full` (BATCH-02) e `lookalike` (BATCH-03) em andamento na SPEC-021 (#16).

## Variantes

Uma dimensão de product flavors (`signals`), uma variante por combinação de sinais. Cada uma tem `applicationIdSuffix`, para ficarem instaladas juntas no mesmo aparelho.

| Variante | applicationId | Nome | O que declara | Sinais esperados (instalada por `adb`) | Nível |
| --- | --- | --- | --- | --- | --- |
| `nfcOnly` | `io.github.valossa515.tapguard.decoy.nfconly` | Teste Tap Guard NFC | só `android.permission.NFC` | S1, S2 (score 45); mais S6 nos 7 dias depois de instalar (55) | Amarelo |
| `hce` | `io.github.valossa515.tapguard.decoy.hce` | Teste Tap Guard HCE | `NFC` e um serviço de HCE que não responde a nada | S1, S2, S3 (65); mais S6 (75) | Vermelho |
| `hceDisabled` | `io.github.valossa515.tapguard.decoy.hcedisabled` | Teste Tap Guard HCE Off | O mesmo da `hce`, com o serviço desligado no manifesto (`android:enabled="false"`) | S1, S2, S3 (65); mais S6 (75) | Vermelho |

- **S1:** `adb install` grava como instalador `null` ou `com.android.shell`, conforme a versão do Android; os dois dão S1 (ADR-017). Qual aparece é conferido na SPEC-022.
- **S6** aparece sozinho por 7 dias depois de instalar ou reinstalar e não muda o nível. A SPEC-022 confere que os sinais **contêm** os esperados.
- **Nunca:** S4, S5, S7, S8 e S9. A única permissão é `NFC`; o nome não lembra banco.
- **`hceDisabled` e o S3:** a consulta do inventário usa `MATCH_DISABLED_COMPONENTS` (ADR-018), então o serviço desligado conta para o S3. O passo do pagamento padrão consulta sem o flag (ADR-021) e não o vê: nunca S7. A variante existe para a SPEC-022 conferir isso num aparelho (caso 1 do comentário da #17). **Se lá o serviço desligado não voltar**, o S3 some, a `hceDisabled` fica com 45 (55 com S6), amarela, e o ADR-018 e o inventário precisam ser revistos.
- Marcada como confiável no Tap Guard, a isca fica verde (regra 2).

## Serviço de HCE (`hce` e `hceDisabled`)

A classe, o meta-data e a descrição ficam na pasta compartilhada `src/hceService`, que o `build.gradle.kts` soma às fontes das variantes que declaram o serviço (`kotlin.directories.add` e `res.directories.add`, num laço sobre `listOf("hce", "hceDisabled")`). Cada variante só declara o `<service>` no próprio manifesto. O ajudante de teste que lê o meta-data (`src/testHceService/.../AidGroup.kt`) entra do mesmo jeito nas fontes de teste delas.

| Item | Valor |
| --- | --- |
| Classe | `DecoyApduService` (`src/hceService/kotlin`), subclasse de `HostApduService`, sem campos e só com os dois métodos do serviço. O APK da `nfcOnly` não leva essa classe |
| Manifesto | `src/hce/AndroidManifest.xml` e `src/hceDisabled/AndroidManifest.xml`: `android:exported="true"`, `android:permission="android.permission.BIND_NFC_SERVICE"`, filtro `android.nfc.cardemulation.action.HOST_APDU_SERVICE` e meta-data `android.nfc.cardemulation.host_apdu_service`. Só a `hceDisabled` tem `android:enabled="false"` |
| Meta-data | `src/hceService/res/xml/decoy_apdu_service.xml`: descrição em pt-BR ("Serviço de teste do Tap Guard (não responde a nada)") e uma `aid-group` de categoria `other` com um só AID |
| AID | `F05441504755415244484345`: `F0` seguido de `TAPGUARDHCE` em ASCII |
| `processCommandApdu` | Devolve `null` para qualquer comando, sem ler os parâmetros; nunca chama `sendResponseApdu` |
| `onDeactivated` | Corpo só com comentário: não há estado a desfazer |

- **Por que exportado, com `BIND_NFC_SERVICE` e meta-data:** é o que o inventário procura para o S3 (ADR-018) e o que o sistema NFC exige para registrar o serviço. A isca é um HCE de verdade, como o de um golpe.
- **Por que esse AID:** AID começando por `F` é da categoria "proprietário, não registrado" da ISO/IEC 7816-5 e não colide com AID de bandeira (`A0` + RID). Sem PPSE (`2PAY.SYS.DDF01`) nem PSE (`1PAY.SYS.DDF01`): uma maquininha começa pelo PPSE e o Android só entrega ao serviço comandos que selecionam um AID dele, então **um terminal de pagamento nunca conversa com a isca**. O `TAPGUARDHCE` aparece em qualquer registro de comunicação NFC.
- **Por que `other`:** o serviço não aparece em "Pagamentos por aproximação" e não pode virar o app de pagamento padrão (sem S7).
- **Por que `null`:** para o `HostApduService`, `null` quer dizer "sem resposta agora"; como `sendResponseApdu` nunca é chamado, o leitor fica sem resposta e desiste por tempo esgotado. Nenhum byte sai, nem um código de status.

## Tela, nome e ícone

- Uma `android.app.Activity` (`DecoyActivity`) com `activity_decoy.xml`: "App de teste do Tap Guard" e, embaixo, o nome da variante. Sem AndroidX nem Compose: o módulo não tem dependência de produção.
- Nome por variante em `src/<variante>/res/values/strings.xml`.
- Ícone adaptativo: frasco de laboratório branco igual em todas; o fundo é da variante (âmbar na `nfcOnly`, vermelho na `hce` e na `hceDisabled`), a cor do nível esperado. Não lembra banco, carteira nem o Tap Guard.

## Dependências

- **Módulos:** nenhum.
- **Plugins:** `com.android.application` (Kotlin embutido do AGP 9), ktlint e detekt.
- **Testes:** JUnit 4, Robolectric 4.18 e `androidx.test:core` (só `testImplementation`).
- **applicationId base e namespace:** `io.github.valossa515.tapguard.decoy` (ADR-011) · minSdk 26 · targetSdk 36 · compileSdk 37.

## Regras

- Inofensiva e sem `android.permission.INTERNET`: a única permissão é `NFC`. Não lê, não guarda e não registra nada em log.
- Instalada por `adb install`, para simular origem fora da loja. **Não vai para loja nenhuma** (sem assinatura de release, sem publicação) e não deve ir para aparelho de quem não é da equipe.
- **Play Protect:** pode avisar, bloquear a instalação, desativar ou remover uma variante (a `full` é a mais provável de ser barrada). Use só aparelho de teste e siga o `.agent/runbook.md`; a SPEC-022 registra o que aconteceu com cada variante.
- `uses-feature android.hardware.nfc` com `required="false"`: instala também em emulador sem NFC.
- **Qualidade nas pastas das variantes (ADR-024):** o detekt lê todas as pastas `src/*/kotlin`, e o `decoy-app/detekt.yml` estende às pastas de teste das variantes (`src/test*`) as isenções de teste da configuração padrão. O `check` roda o lint de cada variante em debug (o `lint` sozinho só analisa a variante padrão). O ktlint já cria uma tarefa por pasta.

## Testes

Robolectric `@Config(sdk = [36])`, valores esperados escritos à mão. O `./gradlew build` roda os testes de unidade só nas variantes debug (padrão do AGP 9).

- `src/test` (todas as variantes): `MergedManifestTest` (`NFC` pedida, sem `INTERNET`, `uses-feature` não obrigatório, `Application` do framework, `DecoyActivity` lançadora e exportada, nenhum receptor ou provedor) e `DecoyActivityTest` (título e nome da variante na tela).
- **Permissões exatas por variante:** o conjunto exato fica no teste de cada variante, e não em `src/test`, porque as variantes não pedem as mesmas permissões (a `full` pede mais que `NFC`). `nfcOnly`, `hce` e `hceDisabled` pedem exatamente `{NFC}`.
- `src/testNfcOnly`: `NfcOnlyManifestTest` (applicationId, rótulo, permissões = `{NFC}`, nenhum serviço, a consulta de HCE do ADR-018 não acha nada, só a tela exportada).
- `src/testHce`: `HceManifestTest` (applicationId, rótulo, permissões = `{NFC}`, a mesma consulta do ADR-018 acha exatamente o serviço com `BIND_NFC_SERVICE` e exportado, que é o controle positivo do teste da `nfcOnly`; sem `MATCH_DISABLED_COMPONENTS` ela também acha o serviço, ligado, que é o controle da `hceDisabled`; exportados = tela e serviço; meta-data lido do `ServiceInfo` com uma `aid-group` `other` e só o AID proprietário; todo AID começa por `F`, tem de 5 a 16 bytes e não é PPSE nem PSE) e `DecoyApduServiceTest` (comandos escritos à mão, com `extras` nulo e não nulo: retorno `null`, entrada sem mudança, `ShadowLog` vazio depois de rodar o looper principal, nenhum arquivo, banco, preferência ou cache; por reflexão, a classe não tem campos nem métodos além de `processCommandApdu` e `onDeactivated`).
- `src/testHceDisabled`: `HceDisabledManifestTest` (applicationId, rótulo, permissões = `{NFC}`; a consulta do ADR-018 com `MATCH_DISABLED_COMPONENTS` acha exatamente o serviço, desligado, com `BIND_NFC_SERVICE` e exportado, e sem o flag não acha nada; a classe declarada está no APK e é um `HostApduService`; exportados = tela e serviço; meta-data igual ao da `hce`). O nome da classe é um literal: se a pasta compartilhada sair da variante, o teste ainda compila e falha. O `DecoyApduServiceTest` não roda aqui: a classe é a mesma da `hce`.
- O que fica para a SPEC-022 (aparelho e emulador): `adb install`, o instalador gravado, o `ScanDevice` real achando a isca com o nível esperado e os casos de HCE desligado do comentário da #17.

## Artefatos do CI

O job "Build e testes" publica um APK de debug por variante, ao lado do `app-debug`: `decoy-nfcOnly-debug` (`decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk`), `decoy-hce-debug` (`decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk`) e `decoy-hceDisabled-debug` (`decoy-app/build/outputs/apk/hceDisabled/debug/decoy-app-hceDisabled-debug.apk`). O job "Regras do projeto" falha se uma variante declarada em `productFlavors` não tiver o seu passo de artefato, ou se esse passo não tiver o caminho do APK ou `if-no-files-found: error`. Cada execução do CI assina com uma chave de debug nova: para trocar a isca por um APK de outra execução, `adb uninstall` antes.

## Comandos

```bash
./gradlew :decoy-app:build                     # ktlint, detekt, lint das variantes e testes
./gradlew :decoy-app:testNfcOnlyDebugUnitTest  # testes da nfcOnly
./gradlew :decoy-app:testHceDebugUnitTest      # testes da hce
./gradlew :decoy-app:testHceDisabledDebugUnitTest  # testes da hceDisabled
./gradlew :decoy-app:assembleNfcOnlyDebug      # APK em decoy-app/build/outputs/apk/nfcOnly/debug/
./gradlew :decoy-app:assembleHceDebug          # APK em decoy-app/build/outputs/apk/hce/debug/
./gradlew :decoy-app:assembleHceDisabledDebug  # APK em decoy-app/build/outputs/apk/hceDisabled/debug/

adb install decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk
adb install decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk
adb install decoy-app/build/outputs/apk/hceDisabled/debug/decoy-app-hceDisabled-debug.apk
adb uninstall io.github.valossa515.tapguard.decoy.nfconly
adb uninstall io.github.valossa515.tapguard.decoy.hce
adb uninstall io.github.valossa515.tapguard.decoy.hcedisabled
```
