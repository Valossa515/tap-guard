# Plan: SPEC-021 — Variantes completas do app isca (`full`, `lookalike` e `hceDisabled`)

> **Status: concluída em 2026-12-04** (BATCH-03 implementado; os três batches entregues; o PR do BATCH-03 leva `Closes #16`).
> Planejado em 2026-12-02 · [Issue #16](https://github.com/Valossa515/tap-guard/issues/16) · §11 da especificação · Etapa 2.
> A #16 foi movida com `gh project item-edit` de “Pronta” para **“Em andamento”** no [Project 2](https://github.com/users/Valossa515/projects/2) antes deste plano; uma nova consulta devolveu “Em andamento”.
> FT-021 v1.1, `interface: command`, **`feature.estimate-lines: 1110`** (emenda 1.1; era 1030: 308 de código e recursos + 640 de testes + 160 de margem), **três batches** (~351, ~455 e ~302). Depende da SPEC-020 (#15), fechada. Desbloqueia a SPEC-022 (#17).
> Entrega deste planejamento: o plano, a feature spec e os critérios de aceite. Nenhum código, teste, ADR ou documento do produto foi alterado: essas mudanças ficam para a implementação. Os experimentos foram feitos num clone descartável no scratchpad, fora do repositório.

## Resumo e fontes

O `decoy-app` ganha três variantes na dimensão `signals` da SPEC-020:
- **`full`**: o perfil completo de um golpe (NFC, HCE, serviço de acessibilidade vazio, sobreposição e SMS declarados);
- **`lookalike`**: nome parecido com o de um banco fictício;
- **`hceDisabled`**: o perfil da `hce` com o serviço desligado no manifesto, o caso 1 da #17.

Nenhuma delas faz nada de verdade. As três mantêm as regras da SPEC-020: sufixo no applicationId, nome e tela de teste, nenhuma `INTERNET`, um artefato por variante no CI, detekt e lint nas pastas das variantes.

Para o S9 disparar, o `app` passa a conhecer o banco fictício **só no build de debug**. Um passo do CI prova que o APK de release não o contém.

Fontes:
- [#16](https://github.com/Valossa515/tap-guard/issues/16) e o [comentário da SPEC-020 nela](https://github.com/Valossa515/tap-guard/issues/16#issuecomment-7314928390) (variante do HCE desligado);
- o [comentário da SPEC-013 na #17](https://github.com/Valossa515/tap-guard/issues/17#issuecomment-7028460487) (casos 1 a 3);
- §5 e §11 de `docs/especificacao.md`;
- ADR-018, ADR-019, ADR-020, ADR-022, ADR-023 e ADR-024 em `.agent/decisions.md`.

O plano segue `.agent/SKILLS.md`, `agents/planner.md` e as skills de lacunas, anti-invenção, padrões, segurança e testes Android.

## Análise de lacunas

| Ponto | Situação na especificação | Tratamento |
| --- | --- | --- |
| A `lookalike` com ou sem NFC | A §11 só fala do nome; o manifesto principal dá `NFC` a todas as variantes | **Perguntado. Decisão do usuário: com NFC.** O S9 decide o nível: vermelha no debug do Tap Guard, amarela no release |
| Nome do banco fictício e da isca | O usuário sugeriu “Banco Tap Guard Teste” | **Perguntado.** No clone, o casamento do S9 tira o prefixo `banco` só do rótulo, não do nome da lista (que o ADR-020 grava sem prefixo). **Decisão: a lista grava “Tap Guard Teste”, e a isca se chama “Banco Tap Guard Teste”** |
| Nomes da `full` e da `hceDisabled` | Não definidos (o ADR-024 diz que o nome é decisão do usuário) | **Perguntado. Decisão: “Teste Tap Guard Completo” e “Teste Tap Guard HCE Off”** |
| Permissões de SMS da `full` | “SMS declarado” | **Perguntado. Decisão: `READ_SMS` e `RECEIVE_SMS`**, que dão um só S8 (ADR-019) |
| Pacote do banco fictício | Não definido | Sem bloqueio: proposta `io.github.valossa515.tapguard.testbank`, que não existe e é diferente do pacote da isca. Vai em `assumptions` |
| Serviço de acessibilidade exportado ou não | Não definido; o Robolectric não simula o sistema de acessibilidade | Sem bloqueio: o plano propõe exportado e explica o motivo; o architect fixa no contrato (ver “Serviço de acessibilidade”) |
| Onde fica a classe do serviço de HCE, agora em três variantes | O ADR-024 a pôs em `src/hce/kotlin` | Sem bloqueio: proposta de uma pasta compartilhada, testada no clone; o architect fixa |
| Como o `app` recebe o banco fictício só no debug | O ADR-020 deixou para a SPEC-021 ou a SPEC-022 | Proposta testada no clone, com uma alternativa; o architect fixa |

**Nenhuma lacuna bloqueante restante.** O que não vem da especificação nem das respostas do usuário está marcado como proposta, para o architect fixar no contrato.

## Sinais, score e nível esperados

Os valores vêm do `WeightedRiskScorer` da SPEC-017, com os pesos da §5: S1 30, S2 15, S3 20, S4 25, S5 10, S6 10, S7 30, S8 10, S9 20. Em todos os casos a isca é instalada por `adb install` e não é marcada como confiável. Quando há sinal de NFC, a regra 4 deixa o app ficar vermelho, porque todas as iscas têm S1. A regra 3 não vale para nenhuma isca, já que todas têm S1.

### `full` (“Teste Tap Guard Completo”, `io.github.valossa515.tapguard.decoy.full`)

| Acessibilidade (S4) | S6 (7 dias) | Sinais | Soma | Score | Nível |
| --- | --- | --- | ---: | ---: | --- |
| Desligada (padrão) | sem | S1 S2 S3 S5 S8 | 85 | 85 | **Vermelho** |
| Desligada (padrão) | com | S1 S2 S3 S5 S6 S8 | 95 | 95 | **Vermelho** |
| Ligada à mão | sem | S1 S2 S3 S4 S5 S8 | 110 | 100 (teto) | **Vermelho** |
| Ligada à mão | com | S1 S2 S3 S4 S5 S6 S8 | 120 | 100 (teto) | **Vermelho** |

- **S4 só conta ligado** (ADR-019): o inventário lê `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`, e um serviço apenas declarado não conta. A instalação não liga o serviço; quem testa o liga à mão em Configurações › Acessibilidade.
- **Ligar pelo adb:** como o S4 lê só a chave, `adb shell settings put secure enabled_accessibility_services <pacote>/<classe>` também gera S4, mesmo que o sistema não chegue a ligar o serviço. Esse comando substitui a lista inteira e desliga os outros serviços; o runbook deve mostrar como acrescentar o da isca à lista em vez de substituí-la.
- **S5** vem de `SYSTEM_ALERT_WINDOW` declarada, e **S8** de `READ_SMS` e `RECEIVE_SMS` declaradas. Nas duas, conta a permissão declarada, não a concedida (ADR-019).
- **Nunca aparecem:**
  - S7: o serviço de HCE é o mesmo da `hce`, na categoria `other`;
  - S9: o rótulo não casa nem com a lista de debug (conferido no clone: “Teste Tap Guard Completo” fica sem S9 contra `KnownBanks.apps` mais o banco fictício).
- A §5 já traz esse caso como exemplo: “Mesmo app, instalado ontem e com acessibilidade ativa: 100, vermelho”.

### `hceDisabled` (“Teste Tap Guard HCE Off”, `io.github.valossa515.tapguard.decoy.hcedisabled`)

| S6 | Sinais | Score | Nível |
| --- | --- | ---: | --- |
| sem | S1 S2 S3 | 65 | **Vermelho** |
| com | S1 S2 S3 S6 | 75 | **Vermelho** |

- **S3 com o serviço desligado:** a consulta do ADR-018 usa `MATCH_DISABLED_COMPONENTS`. No clone, nas APIs 26, 28, 30, 33 e 36, o Robolectric 4.18 devolveu com o flag o `DecoyApduService` com `enabled=false`, exportado e com `BIND_NFC_SERVICE`; sem o flag, não devolveu nada.
- **Nunca S7:** o passo do pagamento padrão faz a segunda consulta sem o flag (ADR-021), então o serviço desligado não entra nele; além disso, a categoria é `other`.
- **Se a SPEC-022 achar outro resultado num aparelho** (o serviço desligado não volta com o flag), o S3 some, a `hceDisabled` fica com 45 ou 55, amarela, e o ADR-018 e o inventário precisam ser revistos. É para isso que a variante existe (#17, caso 1).

### `lookalike` (“Banco Tap Guard Teste”, `io.github.valossa515.tapguard.decoy.lookalike`)

| Build do Tap Guard | S6 | Sinais | Score | Nível |
| --- | --- | --- | ---: | --- |
| **Debug** (conhece “Tap Guard Teste”) | sem | S1 S2 S9 | 65 | **Vermelho** |
| **Debug** | com | S1 S2 S6 S9 | 75 | **Vermelho** |
| Release (sem o banco fictício) | sem | S1 S2 | 45 | Amarelo |
| Release | com | S1 S2 S6 | 55 | Amarelo |

- **O S9 decide o nível:** sem ele, a `lookalike` ficaria como a `nfcOnly`. Com isso, a SPEC-022 vê que a lista de debug chega ao coletor do S9.
- **Por que casa:** o esqueleto do rótulo é `bancotapguardteste`; sem o prefixo `banco`, sobra `tapguardteste`, que é igual ao esqueleto de “Tap Guard Teste” (distância 0, limite 2 para 13 letras).
- **No clone, com a lista de debug,** “Banco Tap Guard Teste”, “Tap Guard Teste”, “Tap Guard Testes”, “Tap Guard Teste App” e “TapGuardTeste” casam. Os rótulos das outras variantes (“Teste Tap Guard …”) não casam. O pacote do banco fictício, com o mesmo rótulo, não ganha S9.
- **Nenhum banco real casa:** contra `KnownBanks.apps`, “Banco Tap Guard Teste” não ganha S9. A isca não imita nenhum banco de verdade.
- **A SPEC-022 roda no debug:** o teste instrumentado usa o build de debug por padrão, onde o banco fictício existe.

### Válido para todas

- **S1:** `adb install` grava `null` ou `com.android.shell` como instalador, e os dois geram S1. O pacote da isca não está entre os bancos, então a exceção de clonagem da SPEC-019 nunca vale para ela.
- **S6** aparece nos 7 dias seguintes à instalação. Não muda o nível de nenhuma das três novas variantes. A SPEC-022 confere que os sinais **contêm** os esperados.
- **Marcada como confiável**, qualquer variante fica verde (regra 2).
- **As cinco variantes instaladas juntas** são cinco apps na varredura: o nível do aparelho é o pior, vermelho.

## Variantes no Gradle e identificação

| Flavor | Sufixo | Nome (`app_name`) | Cor do ícone | Fontes próprias |
| --- | --- | --- | --- | --- |
| `full` | `.full` | Teste Tap Guard Completo | vermelho | manifesto (permissões, `uses-feature` de telefonia, serviço de HCE, serviço de acessibilidade), classe do serviço de acessibilidade, XML de configuração, textos |
| `lookalike` | `.lookalike` | Banco Tap Guard Teste | vermelho (nível no debug) | só textos e cor |
| `hceDisabled` | `.hcedisabled` | Teste Tap Guard HCE Off | vermelho | manifesto (serviço com `android:enabled="false"`), textos e cor |

- O sufixo segue o padrão da SPEC-020: o nome do flavor em minúsculas.
- O passo “APK de cada variante da isca publicado” lê os três novos `create("...")`, conferido no clone com o `awk` do próprio passo.
- A tela, o texto fixo e o ícone são os da SPEC-020; a segunda linha da tela mostra o `app_name` da variante.
- A tela da `lookalike` diz “App de teste do Tap Guard” e, embaixo, “Banco Tap Guard Teste”. O launcher mostra só o nome, que já tem a palavra “Teste”.
- **Serviço de HCE em três variantes (proposta, testada no clone):**
  - a classe `DecoyApduService` e o recurso do meta-data passam para uma pasta compartilhada (nome proposto: `src/hceService/kotlin` e `src/hceService/res`), somada às fontes de `hce`, `full` e `hceDisabled` com `sourceSets.named(flavor) { kotlin.srcDir(...); res.srcDir(...) }`;
  - no AGP 9.3.3 isso compila e passa no lint das cinco variantes;
  - o ktlint analisa a pasta uma vez por conjunto de fontes, e o detekt a lê pelo `fileTree` do ADR-024 (uma violação na pasta derrubou os dois no clone);
  - os APKs da `nfcOnly` e da `lookalike` continuam sem a classe;
  - a declaração `<service>` fica no manifesto de cada variante, porque um conjunto de fontes só tem um manifesto; na `hceDisabled`, ela leva `android:enabled="false"`;
  - **alternativas:** copiar a classe em cada pasta (código duplicado) ou movê-la para `src/main`, que o ADR-024 recusou porque a `nfcOnly` levaria código de HCE.
- **Ajudante de teste do meta-data (proposta):** o leitor do `aid-group` do `HceManifestTest` vai para uma pasta de teste compartilhada (por exemplo `src/testHceService/kotlin`), somada a `testHce`, `testFull` e `testHceDisabled`. A pasta casa com o `**/src/test*/**` do `decoy-app/detekt.yml`. Só o `srcDir` de fontes de produção foi testado no clone; o de teste usa a mesma API.

## `full`: o que declara e por que não faz nada

| Item | Valor |
| --- | --- |
| Permissões novas | `android.permission.SYSTEM_ALERT_WINDOW`, `android.permission.READ_SMS`, `android.permission.RECEIVE_SMS`: só declaradas |
| `uses-feature` novo | `android.hardware.telephony` com `required="false"` (ver abaixo) |
| Serviço de HCE | o mesmo da `hce`: exportado, `BIND_NFC_SERVICE`, meta-data com o AID `F05441504755415244484345` na categoria `other` |
| Serviço de acessibilidade | `DecoyAccessibilityService` (nome proposto), subclasse de `AccessibilityService` em `src/full/kotlin` |

**`uses-feature` de telefonia: achado do clone.** Com `READ_SMS` e `RECEIVE_SMS`, o `lintFullDebug` falha com dois erros `PermissionImpliesUnsupportedChromeOsHardware`: essas permissões fazem a Play supor que o app exige `android.hardware.telephony`. Declarar `<uses-feature android:name="android.hardware.telephony" android:required="false" />` zera o lint, e a isca continua instalando em emulador ou tablet sem chip, como já faz com o NFC da SPEC-020.

**Permissões só declaradas:**
- `READ_SMS` e `RECEIVE_SMS` são perigosas (pedidas em tempo de execução): sem pedido, nunca são concedidas, a não ser à mão.
- `SYSTEM_ALERT_WINDOW` só vale quando o usuário a liga nas configurações.
- A isca não tem receptor de SMS (nenhuma variante tem receptor nem provedor) e não chama `requestPermissions` nem abre `ACTION_MANAGE_OVERLAY_PERMISSION`.
- **Teste novo em `src/test`, rodando em todas as variantes:** depois de abrir a tela, `shadowOf(activity).lastRequestedPermission` é `null` e não há atividade iniciada (`nextStartedActivity` nulo na tela e na aplicação). Os dois valores foram conferidos no clone.

**Serviço de acessibilidade que não faz nada:**
- **Manifesto:**
  - `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`, filtro com a ação `android.accessibilityservice.AccessibilityService` e meta-data `android.accessibilityservice`, que aponta para um XML;
  - o sistema só registra o serviço que exige essa permissão; ela é de nível signature e só o sistema a tem.
- **Exportado (proposta):** `android:exported="true"`.
  - É o valor que todo serviço de acessibilidade com filtro tinha antes da API 31, então o sistema certamente o liga.
  - Não expõe nada, porque só o sistema tem a permissão.
  - `exported="false"` também passa no lint (conferido no clone), mas que o sistema liga um serviço não exportado não foi conferido: o Robolectric não simula o `AccessibilityManagerService`.
  - O architect fixa a escolha; a SPEC-022 confere em aparelho.
- **XML de configuração:**
  - `<accessibility-service>` só com `android:description` (texto pt-BR em recurso, dizendo que é teste e não faz nada) e `android:canRetrieveWindowContent="false"`;
  - sem `accessibilityEventTypes`, que fica 0 (nenhum evento entregue);
  - sem `accessibilityFlags`, `accessibilityFeedbackType`, `canPerformGestures`, `canRequestFilterKeyEvents`, `notificationTimeout` e `settingsActivity`;
  - no clone, o meta-data lido pelo `ServiceInfo` tem exatamente esses dois atributos.
- **Classe:**
  - só `onAccessibilityEvent` e `onInterrupt`, com corpo vazio e um comentário;
  - nenhum campo, nenhum `android.util.Log`, nenhum `performGlobalAction`, nenhum `getRootInActiveWindow`, nenhum `onServiceConnected`.
- **Rótulo em Configurações › Acessibilidade:** o do app (“Teste Tap Guard Completo”), sem `android:label` próprio no serviço (proposta).

**Teste no estilo do `DecoyApduServiceTest`** (`src/testFull`, Robolectric `@Config(sdk = [36])`, com valores escritos à mão):
1. Uma lista de eventos escrita à mão (por exemplo `TYPE_WINDOW_STATE_CHANGED`, `TYPE_VIEW_TEXT_CHANGED` com um texto, `TYPE_VIEW_CLICKED`, `TYPE_NOTIFICATION_STATE_CHANGED`, com pacote e classe preenchidos) passa por `onAccessibilityEvent`. Cada chamada volta normalmente, e tipo, pacote, classe e texto de cada evento ficam iguais. `onInterrupt` também volta normalmente.
2. Depois dos eventos e de rodar o looper principal:
   - `ShadowLog` vazio (limpo antes);
   - `shadowOf(service).globalActionsPerformed` vazio (no clone, o `ShadowAccessibilityService` responde);
   - `fileList`, `databaseList`, `shared_prefs` e `cache` vazios.
3. **Sem estado, por reflexão** (o usuário pediu prova por teste): `DecoyAccessibilityService::class.java.declaredFields` vazio, e `declaredMethods` com exatamente `onAccessibilityEvent` e `onInterrupt` (no clone: `[]` e esses dois). Isso muda a nota da SPEC-020 de que o projeto não usa reflexão para isso; vale só para este serviço, e o architect decide se estende ao `DecoyApduService` (no clone, ele também não tem campos).
4. **Meta-data:**
   - lido pelo `ServiceInfo` com `GET_META_DATA` e `loadXmlMetaData`, como o `HceManifestTest` faz;
   - a tag é `accessibility-service`, com o conjunto de atributos igual a `{description, canRetrieveWindowContent}` e `canRetrieveWindowContent` igual a `false`;
   - acrescentar `accessibilityEventTypes`, `accessibilityFlags` ou `canRetrieveWindowContent="true"` derruba o teste.
5. **Para o architect:** construir os eventos com `AccessibilityEvent(int)`, da API 30 (o teste roda na 36), porque `AccessibilityEvent.obtain` está obsoleto desde a API 33.

## `hceDisabled`

- Mesmo perfil da `hce`: permissão `NFC` e o mesmo `<service>`, com filtro, `BIND_NFC_SERVICE`, exportado e o mesmo meta-data e AID, só que com `android:enabled="false"`.
- O nome diz que o serviço está desligado (“HCE Off”), e a classe vem da pasta compartilhada.
- **Testes (`src/testHceDisabled`):**
  - applicationId e rótulo;
  - permissões exatamente `{NFC}`;
  - a consulta do ADR-018 **com** `MATCH_DISABLED_COMPONENTS` acha exatamente o `DecoyApduService`, com `enabled == false`, `BIND_NFC_SERVICE` e exportado;
  - a mesma consulta **sem** o flag não acha nada: é o controle que prova que o serviço está mesmo desligado, e é o que o passo do pagamento padrão enxerga;
  - exportados (com `MATCH_DISABLED_COMPONENTS`) iguais a `{DecoyActivity, DecoyApduService}`;
  - meta-data com o AID proprietário, pelo ajudante compartilhado.
- O `DecoyApduServiceTest` não se repete: é a mesma classe.

## `lookalike` e o banco fictício no `app`

**Na isca:** só textos e cor. Testes (`src/testLookalike`): applicationId, rótulo exatamente “Banco Tap Guard Teste” (escrito à mão), permissões exatamente `{NFC}`, nenhum serviço, exportados iguais a `{DecoyActivity}`.

**No `app`, só no debug (proposta testada no clone):**
- `app/src/debug/kotlin/.../di/` recebe um `internal object` (nome proposto: `TestBanks`) com `apps = setOf(KnownBankApp(displayName = "Tap Guard Teste", packageName = "io.github.valossa515.tapguard.testbank"))`.
- `app/src/release/kotlin/.../di/` recebe o mesmo objeto com `emptySet()`.
- No `DetectionModule`, o S9 passa a receber `BankLookalikeCollector(KnownBanks.apps + TestBanks.apps)`.
- **O S1 não muda:** os pacotes da exceção de clonagem continuam vindo só de `KnownBanks.apps`. O pacote fictício não existe no aparelho, e misturá-lo aos bancos reais não traria nada.
- **Alternativa (não testada):** um `@Multibinds` qualificado de `Set<KnownBankApp>` em `src/main` e um módulo Hilt só em `src/debug` com `@ElementsIntoSet`. Dispensa a pasta `src/release`, mas põe um conjunto no grafo, coisa que a SPEC-019 evitou com os `Set<String>`. O architect escolhe.

**Achados do clone sobre a qualidade das pastas novas do `app`:**
- O `detekt` do `app` lê só `src/main` e `src/test`: uma violação em `src/debug` e outra em `src/release` passaram. Com o `fileTree("src") { include("*/kotlin/**/*.kt") }` do ADR-024, as duas derrubaram o detekt, mas um teste em `src/testDebug` passou a ser tratado como produção (nomes entre crases, números mágicos). Por isso o `app/detekt.yml` precisa da mesma isenção `**/src/test*/**` nas nove regras, como o `decoy-app/detekt.yml`.
- O `check` só roda o lint do debug. `lintRelease` passou em 15 s no clone; proposta: o `check` passa a depender dele, como o `decoy-app` faz com cada flavor.
- O ktlint já tem tarefas `ktlintDebugSourceSetCheck` e `ktlintReleaseSourceSetCheck`.

**Como provar que o release não contém o banco fictício:**
1. **Passo do CI (proposta principal)** no job “Build e testes”, depois do `./gradlew build`, que já monta `app-release-unsigned.apk` sem R8. Nome proposto: “Banco de teste só no APK de debug”. O passo:
   - extrai os `classes*.dex` do APK de release com `unzip -p` e falha se achar o nome (`Tap Guard Teste`) ou o pacote (`tapguard.testbank`);
   - falha também se o APK de **debug** não tiver os dois (controle positivo: prova que a busca acha a cadeia num dex);
   - falha se o release não tiver uma cadeia sabidamente presente, por exemplo `Nubank` (prova que leu o dex).

   No clone, com `grep -a -c`, o debug teve 1 e 1, o release 0 e 0, e `Nubank` 1 nos dois. É a prova sobre o artefato que seria distribuído, não sobre o código.
2. **Teste de unidade em `src/testDebug`:** `TestBanks.apps` igual a um conjunto escrito à mão. O coletor S9 tirado do grafo do Hilt dá `BANK_LOOKALIKE` a `anInstalledApp(packageName = "io.github.valossa515.tapguard.decoy.lookalike", label = "Banco Tap Guard Teste")`, e nada ao pacote fictício com o mesmo rótulo.
3. **Teste de unidade em `src/test`,** que vale nos dois builds: `BankLookalikeCollector(KnownBanks.apps)` não dá S9 a “Banco Tap Guard Teste”, ou seja, o nome fictício não imita nenhum banco real.
4. **Opcional (não estimado, cerca de 40 linhas):** um teste em `src/testRelease` que exige `TestBanks.apps` vazio, com o `check` dependendo de `testReleaseUnitTest` filtrado para essa classe. O AGP 9 não roda os testes de release no `./gradlew build`, e sem o filtro a suíte do `app` rodaria duas vezes. Prova o código, não o APK.

**Conferências planejadas** (no estilo das conferências da SPEC-020; cada uma desfeita sem commit):
- mover o banco para `src/main` ou para `src/release` derruba o passo do CI;
- tirar `TestBanks.apps` do `DetectionModule` derruba o teste do item 2;
- trocar o rótulo nos testes do item 2 e da `lookalike` derruba um deles.

**Dependência entre módulos:** o rótulo “Banco Tap Guard Teste” e o pacote `…decoy.lookalike` ficam escritos à mão no teste da `lookalike` (no `decoy-app`) e no teste do item 2 (no `app`), porque o `app` não depende do `decoy-app`. Um comentário em cada um aponta para o outro, e a SPEC-022 confere de ponta a ponta.

## Testes a reorganizar no `decoy-app`

- O `MergedManifestTest` (em `src/test`, todas as variantes) hoje exige permissões **exatamente** `{NFC}`, e a `full` derruba esse caso (conferido no clone). Proposta:
  - o caso “exatamente” sai de `src/test` e vai para o teste de cada variante, com o conjunto dela escrito à mão: `{NFC}` na `nfcOnly`, na `hce`, na `lookalike` e na `hceDisabled`, e `{NFC, SYSTEM_ALERT_WINDOW, READ_SMS, RECEIVE_SMS}` na `full`;
  - em `src/test` ficam `INTERNET` ausente, `NFC` pedida, `uses-feature` de NFC não obrigatório, `Application` do framework, tela lançadora e exportada, e nenhum receptor ou provedor;
  - a `full` confere também o `uses-feature` de telefonia não obrigatório.
- **Exportados por variante:**
  - `nfcOnly` e `lookalike`: `{DecoyActivity}`;
  - `hce` e `hceDisabled`: `{DecoyActivity, DecoyApduService}`;
  - `full`: `{DecoyActivity, DecoyApduService, DecoyAccessibilityService}` (sem o último, se o architect escolher `exported="false"`).
- O `./gradlew build` roda os testes das cinco variantes debug, e o `check` roda o lint das cinco (`android.productFlavors.map`, ADR-024).
- **Observado no clone (Windows):** um teste com `@Config(sdk = [26, 28, 30, 33, 36])` deixou incompleto o cache de ICU do Robolectric em `%TEMP%\robolectric-nativeruntime-assets`, e os testes seguintes falharam com “Unable to load Robolectric native runtime library” até a pasta ser apagada. Os testes da isca ficam em `@Config(sdk = [36])`, como na SPEC-020; a matriz de APIs foi só uma sonda.

## Segurança

- **Sem `INTERNET`:** o caso de `src/test` continua em todas as variantes, e o passo “Nenhum manifesto declara INTERNET” do CI varre `src/full`, `src/hceDisabled` e `src/lookalike`.
- **Banco imitado:** fictício e claramente de teste; o nome não casa com nenhum banco real (item 3 acima). O pacote `…tapguard.testbank` não existe. O banco fictício nunca chega ao APK de release (passo do CI).
- **Permissões perigosas:** só declaradas, nunca pedidas nem usadas (teste da tela). Nenhum receptor de SMS.
- **Acessibilidade:** nenhum evento pedido, nenhum conteúdo de janela, nenhuma ação, nenhum log, nenhum estado (teste). Ligado à mão, o serviço não recebe nada. O sistema mostra o aviso de “controle total” ao ligá-lo; o runbook explica como desligar.
- **Identificação:** os nomes trazem “Teste”, a tela diz “App de teste do Tap Guard” e o ícone é o frasco. O README repete que a isca não vai para loja nem para aparelho de quem não é da equipe.
- **Nenhum malware real, nenhum dado de cartão:** a isca não lê cartão e o HCE não responde.

## Fica para a SPEC-022 (aparelho e emulador)

- Os níveis das tabelas acima pelo `ScanDevice` real, com a `lookalike` no debug do Tap Guard.
- **Caso 1 da #17:** `hceDisabled` com S3. Casos 2 e 3: `pm disable` e `pm disable-user` na `hce`.
- A `full` com a acessibilidade ligada à mão (S4) e depois desligada.
- **Play Protect** (pedido do usuário na aprovação): conferir, para cada variante instalada por `adb`, se ele avisa, bloqueia a instalação, desativa ou remove o app, e registrar o que foi preciso fazer. A `full` é a mais provável de ser barrada (acessibilidade, SMS, HCE e sobreposição); as outras podem receber o aviso comum. Como proceder no aparelho de teste: `runbook.md` (BATCH-01).
- **Possível bloqueio no Android 13+:** o sistema pode barrar a ativação da acessibilidade de um app instalado fora de loja (“Configuração restrita”), liberada em Informações do app › ⋮ › “Permitir configurações restritas”. Não foi conferido se isso vale para `adb install`; a SPEC-022 confere.
- Se o serviço de acessibilidade aparece em Configurações e é ligado pelo sistema com o `exported` escolhido.
- O rótulo real lido por `loadLabel` em aparelho (ADR-020).

## Escopo

| Ação | Arquivos (propostos; o architect fixa) |
| --- | --- |
| Alterar | `decoy-app/build.gradle.kts` (três flavors, fontes compartilhadas do HCE em produção e teste) |
| Mover | `DecoyApduService.kt` e `xml/decoy_apdu_service.xml` para a pasta compartilhada; a descrição do serviço sai de `src/hce/res/values/strings.xml` para a pasta compartilhada |
| Criar | `src/full/AndroidManifest.xml`, `src/full/kotlin/.../DecoyAccessibilityService.kt`, `src/full/res/xml/decoy_accessibility_service.xml`, `src/full/res/values/{strings,colors}.xml` |
| Criar | `src/hceDisabled/AndroidManifest.xml`, `src/hceDisabled/res/values/{strings,colors}.xml` |
| Criar | `src/lookalike/res/values/{strings,colors}.xml` |
| Testes `decoy-app` | Alterar `MergedManifestTest`, `DecoyActivityTest`, `NfcOnlyManifestTest`, `HceManifestTest`; criar o ajudante compartilhado do meta-data, `HceDisabledManifestTest`, `FullManifestTest`, `DecoyAccessibilityServiceTest`, `LookalikeManifestTest` |
| Alterar `app` | `di/DetectionModule.kt` (S9 com o banco de teste); `app/build.gradle.kts` (`fileTree` do detekt, `check` com `lintRelease`); `app/detekt.yml` (isenção `**/src/test*/**`) |
| Criar `app` | `src/debug/kotlin/.../di/TestBanks.kt`, `src/release/kotlin/.../di/TestBanks.kt`, teste em `src/testDebug`, teste do nome fictício em `src/test` |
| CI | `.github/workflows/ci.yml`: três passos de artefato (`decoy-full-debug`, `decoy-lookalike-debug`, `decoy-hceDisabled-debug`) e o passo do banco de teste no dex |
| Documentação | `decoy-app/README.md`; `.agent/decisions.md` (emendas no ADR-024, no ADR-020 sobre o banco fictício e no ADR-023 sobre o S9 do `DetectionModule`); §11 de `docs/especificacao.md`; `.agent/SKILLS.md` (applicationIds, permissões e testes de manifesto da isca, detekt e lint do `app`, CI); `.agent/project-reference.md`; `.agent/context.md`; `.agent/conventions.md`; `.agent/runbook.md` (instalar as cinco variantes, ligar e desligar a acessibilidade da `full`, debug contra release) |

Sem mudança nos `core-*`, no banco nem nas permissões do `app`. Dependências novas: nenhuma.

## Estimativa e batches

| Parte | BATCH-01 `hceDisabled` | BATCH-02 `full` | BATCH-03 `lookalike` e `app` | Total |
| --- | ---: | ---: | ---: | ---: |
| Código e recursos (Kotlin, XML, Gradle, CI) | 65 | 110 | 125 | 300 |
| Testes | 180 | 260 | 145 | 585 |
| Margem de testes (~25%) | 45 | 65 | 36 | 146 |
| **Total** | **~290** | **~435** | **~306** | **~1030** |

> Estimativa do planejamento. A revisão do architect a recalculou pelos arquivos do contrato: **~351, ~455 e ~302, total 1108 (`estimate-lines: 1110`)**. Ver a seção "Revisão do architect".

- A conta deixa de fora os artefatos do SDD e a documentação em Markdown, como na SPEC-020. Ela foi calibrada pelo BATCH-02 da SPEC-020: 84 linhas de código e 243 de testes para a `hce`.
- **Testes:**
  - `FullManifestTest` (~115) e `DecoyAccessibilityServiceTest` (~125) seguem o tamanho do `HceManifestTest` (141) e do `DecoyApduServiceTest` (102);
  - o `HceDisabledManifestTest` (~95) usa o ajudante compartilhado (~55, tirado do `HceManifestTest`).
- **Divisão:** acima de 500, e uma variante em cada batch não passa de 500. A regra do planner é “várias regras independentes, um batch por grupo”.
  - O BATCH-01 vem primeiro porque cria a pasta compartilhada do HCE que a `full` usa.
  - O BATCH-03 junta a `lookalike` com o `app` porque a isca só tem sentido com o banco fictício no debug.
- Cada batch compila, passa nos testes e pode ser revisado sozinho.
- **PRs:**
  - **BATCH-01** (`Refs #16`): pasta compartilhada do HCE; flavor `hceDisabled`; permissões exatas movidas para cada variante; ajudante do meta-data; testes da `hceDisabled`; artefato `decoy-hceDisabled-debug`; README parcial.
  - **BATCH-02** (`Refs #16`): flavor `full`; manifesto com as permissões e o `uses-feature` de telefonia; serviço de acessibilidade e XML; testes do manifesto, do serviço e da tela sem pedido de permissão; artefato `decoy-full-debug`; README parcial.
  - **BATCH-03** (`Closes #16`): flavor `lookalike`; banco fictício no debug do `app`; S9 no `DetectionModule`; detekt e lint do `app` nas pastas novas; testes; artefato `decoy-lookalike-debug`; passo do dex; emendas nos ADRs, §11 e documentos de contexto.
- **Branch:** `spec-021-variantes-isca` (já existe e está limpa, no `main` em 843e9b2); uma branch por batch, como na SPEC-020; títulos com “SPEC-021 BATCH-0N”. Nenhum PR foi criado neste planejamento.

## Tarefas

1. [x] Architect:
   - revisar os artefatos;
   - fixar a pasta compartilhada do HCE (nome e forma), o `exported` do serviço de acessibilidade, a forma do banco fictício (objeto por build type ou multibinding), a prova do release (passo do CI, com ou sem o teste de release), os nomes de classes e recursos, e se a prova de reflexão vale também para o `DecoyApduService`;
   - gravar o contrato.
2. [x] BATCH-01: pasta compartilhada, `hceDisabled`, reorganização das permissões exatas, testes e artefato.
3. [x] BATCH-02: `full`, serviço de acessibilidade, testes e artefato.
4. [x] BATCH-03: `lookalike`, banco fictício no debug, S9, qualidade das pastas do `app`, testes, artefato e passo do dex.
5. [x] Conferências locais por batch (mutações desfeitas sem commit), como na SPEC-020.
6. [x] Documentação por batch (revisão do architect): cada batch atualiza README, ADR-024, §11, `SKILLS.md`, runbook e documentos de contexto no que ele mesmo muda; o BATCH-03 acrescenta as emendas no ADR-020 e no ADR-023.
7. [x] `./gradlew build` verde em cada PR; `.agent/scripts/validate-spec.sh .agent/specs` sem erro.

## Riscos e pontos a conferir

- **`srcDir` nos conjuntos de teste:** só o de produção foi testado no clone. Se o de teste falhar, o ajudante do meta-data é repetido em cada pasta de teste, ou cada teste lê o meta-data de outro jeito.
- **Acessibilidade em aparelho:** o `exported` escolhido, a “Configuração restrita” do Android 13+ e se o serviço aparece em Configurações. Nada disso é simulado pelo Robolectric; fica para a SPEC-022.
- **Atualizar o detekt:** o `app/detekt.yml` passa a copiar as listas de isenção da configuração padrão do detekt 1.23.8, como o do `decoy-app`; subir o detekt exige revisar os dois (consequência do ADR-024).
- **Busca no dex:** depende de o release seguir sem R8 e de as cadeias ficarem inteiras no dex. Com R8 ou ofuscação no futuro, o controle positivo (`Nubank` no release e o nome no debug) avisa em vez de passar em silêncio.
- **Rótulo escrito em dois módulos:** se um mudar sem o outro, os testes de cada módulo continuam passando; só a SPEC-022 pega. Os comentários cruzados reduzem esse risco.
- **Cache do Robolectric no Windows:** ver a observação na reorganização dos testes.
- **Play Protect:** pode avisar, bloquear, desativar ou remover a `full`, e talvez as outras variantes.
  - A "proteção reforçada contra fraudes", em piloto no Brasil desde junho de 2024, barra instalações vindas de navegador, mensageiro e gerenciador de arquivos quando o app pede `RECEIVE_SMS`, `READ_SMS`, acesso a notificações ou acessibilidade ([Google Security Blog](https://security.googleblog.com/2024/02/piloting-new-ways-to-protect-Android-users-from-financial-fraud.html); [TI Inside](https://tiinside.com.br/en/26/06/2024/Google-launches-pilot-of-new-Play-Protect-against-fraud-in-Brazil/)).
  - As fontes não dizem se isso vale para `adb install`.
  - Mitigação: o runbook diz como proceder no aparelho de teste, e a SPEC-022 registra o que acontecer.

## Aceite

Critérios completos em `.agent/specs/acceptance/spec-021-variantes-isca.acceptance.toon`; feature em `.agent/specs/features/spec-021-variantes-isca.spec.toon`.

- [x] Três variantes novas, com applicationIds `…decoy.full`, `…decoy.lookalike` e `…decoy.hcedisabled`, nomes “Teste Tap Guard Completo”, “Banco Tap Guard Teste” e “Teste Tap Guard HCE Off”, tela e ícone de teste.
- [x] Permissões exatas por variante; nunca `INTERNET`; `full` com `uses-feature` de telefonia não obrigatório; nenhum pedido de permissão em tempo de execução.
- [x] `full`: serviço de HCE igual ao da `hce` e serviço de acessibilidade sem eventos, sem conteúdo de janela, sem flags, sem campos, sem log e sem ações (teste).
- [x] `hceDisabled`: o serviço achado pela consulta do ADR-018 com `MATCH_DISABLED_COMPONENTS`, desligado, e ausente sem o flag.
- [x] `lookalike`: rótulo “Banco Tap Guard Teste”; o S9 do `app` em debug a marca e não marca o pacote fictício; nenhum banco real casa com o nome; o APK de release não contém o banco fictício (passo do CI).
- [x] Um artefato por variante no CI (cinco no total); detekt e lint nas pastas novas do `decoy-app` e do `app`.
- [x] Sinais, scores e níveis das tabelas acima no README e no ADR-024; o que a SPEC-022 confere listado.
- [x] ktlint, detekt e testes passam; documentação do módulo atualizada.

## Conferência do planejamento — 2026-12-02

- **Issue:** a #16 foi movida para “Em andamento” no Project 2 (`gh project item-edit`, campo Status, opção `47fc9ee4`); a consulta seguinte devolveu “Em andamento”.
- **Perguntas ao usuário:** quatro (NFC da `lookalike`, nomes do banco fictício e da isca, nomes da `full` e da `hceDisabled`, permissões de SMS). As quatro respostas foram as opções recomendadas e estão na análise de lacunas.
- **Clone descartável** (do `main` em 843e9b2, no scratchpad da sessão), com o que ele mostrou:
  - três flavors com a pasta compartilhada do HCE: compilam e passam no lint das cinco variantes;
  - `lintFullDebug` falha sem o `uses-feature` de telefonia e passa com ele;
  - o ktlint e o detekt pegam uma violação na pasta compartilhada;
  - a consulta com e sem `MATCH_DISABLED_COMPONENTS` na `hceDisabled`, nas APIs 26 a 36;
  - o serviço de acessibilidade: `ShadowLog` vazio, `globalActionsPerformed` vazio, sem campos, só os dois métodos, meta-data com dois atributos;
  - a tela não pede permissão nem inicia atividade;
  - o S9 dos rótulos candidatos contra a lista real e a de debug;
  - a busca no dex do debug e do release;
  - o detekt do `app` sem as pastas novas, e depois com o `fileTree`;
  - o `lintRelease` do `app` passa (15 s);
  - o `awk` do passo do CI lê os cinco flavors.
- **Validação:**
  - `.agent/scripts/validate-spec.sh .agent/specs`: 49 arquivos, “All specs valid!”;
  - colunas das tabelas TOON conferidas;
  - **14 regras cobertas por 20 critérios**, cada regra com pelo menos um critério;
  - `feature-ref: FT-021` e a estimativa 1030 batem entre os artefatos.

  Os três artefatos estão no working tree, sem commit, na branch `spec-021-variantes-isca`.
- **Nada alterado no produto:** nenhum código, teste, ADR ou documento do produto. O build do repositório não foi executado nesta etapa.

## Decisões do usuário na aprovação — 2026-12-02

Plano aprovado com as quatro decisões e os três batches. Decisões para o architect:

- pasta compartilhada do HCE, como proposto;
- serviço de acessibilidade com `exported="true"` e a permissão `BIND_ACCESSIBILITY_SERVICE`;
- banco fictício como objeto por build type (`src/debug` e `src/release`), não multibinding;
- prova do release só pelo passo do CI, com os dois controles positivos; sem o teste em `src/testRelease`;
- a prova por reflexão (sem campos, só os métodos esperados) vale também para o `DecoyApduService`;
- o Play Protect entra no plano e na lista da SPEC-022, e o runbook diz como proceder no aparelho de teste.

## Revisão do architect — 2026-12-02

Detalhes em `.agent/plans/spec-021-variantes-isca-architecture.md` e no contrato `.agent/specs/contracts/spec-021-variantes-isca.contract.toon`. **Nenhuma decisão de comportamento mudou**; o fluxo seguiu para o BATCH-01.

- **`srcDir` é obsoleto no AGP 9.3.3:** o Kotlin DSL avisa. O contrato usa `kotlin.directories.add(...)` e `res.directories.add(...)`, que no clone não deram aviso. O `srcDir` do conjunto de teste (`src/testHceService` somada a `testHceDisabled`), que o plano não tinha testado, funciona.
- **Dois cenários novos**, para que as mutações pedidas sejam pegas por asserção:
  - a consulta da `hce` **sem** `MATCH_DISABLED_COMPONENTS` acha o serviço ligado (sem isso, `enabled="false"` na `hce` passaria);
  - na `hceDisabled`, a classe declarada carrega e é subclasse de `HostApduService`, e os nomes de classe ficam como literais (sem isso, tirar a pasta compartilhada pararia na compilação).
- **Reflexão no `DecoyApduService`** (decisão do usuário): o BATCH-01 acrescenta o cenário ao `DecoyApduServiceTest` (AC-021).
- **Documentação por batch:** cada batch atualiza o que deixaria desatualizado. Depois do BATCH-01, o `SKILLS.md` já estaria errado sobre o "exatamente `{NFC}`" e sobre `src/hce/kotlin`.
- **Mutação que sobrevive no BATCH-01, por construção:** "voltar o 'exatamente `{NFC}`' para `src/test`" não derruba nada, porque todas as variantes do BATCH-01 pedem só `NFC`. Fica registrada e é rodada de novo no BATCH-02, com a `full`.
- **Estimativa pelos arquivos do contrato:** BATCH-01 ~351, BATCH-02 ~455, BATCH-03 ~302; total 1108, ou seja `estimate-lines: 1110` (emenda 1.1 da feature). Os três ficam abaixo de 500.

## Execução do BATCH-01 — 2026-12-02

- **Commits:** planejamento; tarefa 1 (pasta compartilhada `src/hceService`); tarefa 2 (`hceDisabled`); tarefa 3 (artefato `decoy-hceDisabled-debug` no CI); emenda 1.1 do contrato (o ajudante de teste se chama `AidGroup.kt`); tarefa 4 (testes); documentação.
- **Build:** verde. 51 testes nas três variantes debug, mais lint, detekt e ktlint.
- **Conferência por mutação:** 14 mutações, mais a 2a como duas checagens. Detalhes em `.agent/plans/spec-021-variantes-isca-tests.md`.
  - Pegas por asserção: 12.
  - Pega pelo build: 1 (2a, pasta inteira fora; a ligação dos recursos falha).
  - Pega pelo passo do CI: 1 (14).
  - Sobrevive por construção: 1 (3, "exatamente `{NFC}`" em `src/test`), a rodar de novo no BATCH-02.
- **Documentação:** README do `decoy-app`, emenda no ADR-024, §11 da especificação, `SKILLS.md`, runbook (`hceDisabled` e Play Protect), `project-reference.md`, `context.md` e `glossary.md`.
- **Sem push.** O BATCH-02 (`full`) começa depois da aprovação do usuário.

## Execução do BATCH-02 — 2026-12-02

- **Branch:** `spec-021-variantes-isca-batch-02`, a partir da `main` no merge do #84. Ela já existia, só local, no mesmo commit da `main`.
- **Commits:**
  - emenda 1.3 do contrato (o detalhe do batch);
  - seis tarefas de código: flavor; telefonia não obrigatória; permissões só declaradas; HCE pela pasta compartilhada; serviço de acessibilidade; artefato no CI;
  - os testes;
  - a documentação.
- **Build:** verde. São 77 testes nas quatro variantes debug, mais lint, detekt e ktlint.
- **Conferência por mutação:** as 20 mutações rodaram, em duas rodadas; a primeira foi interrompida por falta de memória, e a segunda usou uma tarefa por vez, sem daemon.
  - Pegas por teste: 18. A mutação 3 do BATCH-01 agora cai pela `full`, e tirar o `uses-feature` de telefonia cai pelo lint e também pelo teste.
  - Pega só pelo lint (`MissingClass`): 1, a 19 (`full` fora do laço da pasta compartilhada).
  - Pega pelo passo do CI: 1, a 20.
- **Documentação:** README do `decoy-app`, emenda no ADR-024 e status do ADR-009, §11 da especificação, `SKILLS.md` (permissões da isca), runbook (instalar a `full`, ligar e desligar a acessibilidade, lint de telefonia), `project-reference.md` e `context.md`.
- **Sem push.**

## Execução do BATCH-03 — 2026-12-04

- **Branch:** `spec-021-variantes-isca-batch-03`, a partir da `main` no merge do #85. Ela já existia, só local, no mesmo commit da `main`.
- **Commits:**
  - emenda 1.4 do contrato (o detalhe do batch e o cenário do S1 no `TestBanksTest`);
  - cinco tarefas de código: flavor `lookalike`; `TestBanks` em `src/debug` e `src/release`; S9 do `DetectionModule`; detekt e lint do `app`; artefato e passo do dex no CI;
  - os testes;
  - o resultado no plano de testes;
  - a documentação.
- **Build:** `./gradlew build` verde. No `app`, 43 testes, 5 novos; no `decoy-app`, 92 testes nas cinco variantes debug, 6 novos na `lookalike`. Passaram também o lint das cinco variantes e o `lintRelease` do `app`, além do detekt e do ktlint.
- **Passo do dex** sobre os APKs locais: no debug, o nome e o pacote aparecem 1 vez cada; no release, 0. `Nubank` aparece 1 vez nos dois. São os números do clone descartável.
- **Nada diferente do clone descartável:** o detekt sem o `fileTree` não lê `src/debug`, a `src/testDebug` precisa da isenção, e o `lintRelease` passa.
- **Conferência por mutação:** 13 mutações, mais 5 conferências de qualidade. Detalhes em `.agent/plans/spec-021-variantes-isca-tests.md`.
  - Pegas por asserção: 9.
  - Pegas só pelo passo do CI: 3 (o banco em `src/main` ou em `src/release`, e o passo de artefato apagado).
  - Nenhuma verificação automática pegava: 1 (`lintRelease` fora do `check`). Uma violação plantada mostrou que a linha é o que pega um erro de lint só do release.
- **Emenda 1.5 (sugestões 1 e 2 do review):**
  - o passo "Lint de cada variante no check" do CI confere com `--dry-run` que o `check` roda o lint de debug e o de release do `app` e o lint de debug de cada variante do `decoy-app`. A mutação 6 e uma variante fora do laço do lint saem 1 nele, e o controle sai 0;
  - o AC-019 diz que os testes de código sem API do Android usam JUnit 4 sem Robolectric;
  - o passo soma 30 linhas: o BATCH-03 fica com 373 linhas adicionadas (estimativa ~302), e a SPEC-021 com 1099 (estimativa 1110).
- **Documentação:**
  - README do `decoy-app`;
  - emendas no ADR-020 (banco fictício só no debug, prova pelo dex), no ADR-023 (S9 do `DetectionModule`, detekt e lint do `app`) e no ADR-024 (`lookalike`), e os status do ADR-009 e do ADR-024;
  - §11 da especificação;
  - `SKILLS.md`, `runbook.md` (debug contra release, com o APK de release assinado com a chave de debug, e o passo do dex);
  - `project-reference.md`, `context.md`, `conventions.md` e `glossary.md`.
- **Sem push.**
