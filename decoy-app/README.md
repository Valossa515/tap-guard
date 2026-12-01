# decoy-app

App isca inofensivo com o perfil de um app de golpe. É o alvo dos testes de detecção: nunca se usa malware real. A isca existe só para disparar sinais de propósito, sem fazer nada de verdade (especificação, seção 11; ADR-009 e ADR-024).

> **Estado (SPEC-020 BATCH-01):** variante `nfcOnly` pronta. A `hce` entra no BATCH-02 da SPEC-020; `full`, `lookalike` e a variante com o serviço de HCE desligado no manifesto, na SPEC-021 (#16).

## Variantes

Uma dimensão de product flavors (`signals`), uma variante por combinação de sinais. Cada uma tem `applicationIdSuffix`, para ficarem instaladas juntas no mesmo aparelho.

| Variante | applicationId | Nome | O que declara | Sinais esperados (instalada por `adb`) | Nível |
| --- | --- | --- | --- | --- | --- |
| `nfcOnly` | `io.github.valossa515.tapguard.decoy.nfconly` | Teste Tap Guard NFC | só `android.permission.NFC` | S1, S2 (score 45); mais S6 nos 7 dias depois de instalar (55) | Amarelo |
| `hce` (BATCH-02) | `io.github.valossa515.tapguard.decoy.hce` | Teste Tap Guard HCE | `NFC` e um serviço de HCE que não responde a nada | S1, S2, S3 (65); mais S6 (75) | Vermelho |

- **S1:** `adb install` grava como instalador `null` ou `com.android.shell`, conforme a versão do Android; os dois dão S1 (ADR-017). Qual aparece é conferido na SPEC-022.
- **S6** aparece sozinho por 7 dias depois de instalar ou reinstalar e não muda o nível. A SPEC-022 confere que os sinais **contêm** os esperados.
- **Nunca:** S4, S5, S7, S8 e S9. A única permissão é `NFC`; o nome não lembra banco.
- Marcada como confiável no Tap Guard, a isca fica verde (regra 2).

## Tela, nome e ícone

- Uma `android.app.Activity` (`DecoyActivity`) com `activity_decoy.xml`: "App de teste do Tap Guard" e, embaixo, o nome da variante. Sem AndroidX nem Compose: o módulo não tem dependência de produção.
- Nome por variante em `src/<variante>/res/values/strings.xml`.
- Ícone adaptativo: frasco de laboratório branco igual em todas; o fundo é da variante (âmbar na `nfcOnly`, vermelho na `hce`), a cor do nível esperado. Não lembra banco, carteira nem o Tap Guard.

## Dependências

- **Módulos:** nenhum.
- **Plugins:** `com.android.application` (Kotlin embutido do AGP 9), ktlint e detekt.
- **Testes:** JUnit 4, Robolectric 4.18 e `androidx.test:core` (só `testImplementation`).
- **applicationId base e namespace:** `io.github.valossa515.tapguard.decoy` (ADR-011) · minSdk 26 · targetSdk 36 · compileSdk 37.

## Regras

- Inofensiva e sem `android.permission.INTERNET`: a única permissão é `NFC`. Não lê, não guarda e não registra nada em log.
- Instalada por `adb install`, para simular origem fora da loja. **Não vai para loja nenhuma** (sem assinatura de release, sem publicação) e não deve ir para aparelho de quem não é da equipe.
- `uses-feature android.hardware.nfc` com `required="false"`: instala também em emulador sem NFC.
- **Qualidade nas pastas das variantes (ADR-024):** o detekt lê todas as pastas `src/*/kotlin`, e o `decoy-app/detekt.yml` estende às pastas de teste das variantes (`src/test*`) as isenções de teste da configuração padrão. O `check` roda o lint de cada variante em debug (o `lint` sozinho só analisa a variante padrão). O ktlint já cria uma tarefa por pasta.

## Testes

Robolectric `@Config(sdk = [36])`, valores esperados escritos à mão. O `./gradlew build` roda os testes de unidade só nas variantes debug (padrão do AGP 9).

- `src/test` (todas as variantes): `MergedManifestTest` (permissões = `{NFC}`, sem `INTERNET`, `uses-feature` não obrigatório, `Application` do framework, `DecoyActivity` lançadora e exportada, nenhum receptor ou provedor) e `DecoyActivityTest` (título e nome da variante na tela).
- `src/testNfcOnly`: `NfcOnlyManifestTest` (applicationId, rótulo, nenhum serviço, a consulta de HCE do ADR-018 não acha nada, só a tela exportada).
- O que fica para a SPEC-022 (aparelho e emulador): `adb install`, o instalador gravado, o `ScanDevice` real achando a isca com o nível esperado e os casos de HCE desligado do comentário da #17.

## Artefatos do CI

O job "Build e testes" publica um APK de debug por variante, ao lado do `app-debug`: `decoy-nfcOnly-debug` (`decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk`). O job "Regras do projeto" falha se uma variante declarada em `productFlavors` não tiver o seu passo de artefato, ou se esse passo não tiver o caminho do APK ou `if-no-files-found: error`. Cada execução do CI assina com uma chave de debug nova: para trocar a isca por um APK de outra execução, `adb uninstall` antes.

## Comandos

```bash
./gradlew :decoy-app:build                     # ktlint, detekt, lint das variantes e testes
./gradlew :decoy-app:testNfcOnlyDebugUnitTest  # testes da nfcOnly
./gradlew :decoy-app:assembleNfcOnlyDebug      # APK em decoy-app/build/outputs/apk/nfcOnly/debug/

adb install decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk
adb uninstall io.github.valossa515.tapguard.decoy.nfconly
```
