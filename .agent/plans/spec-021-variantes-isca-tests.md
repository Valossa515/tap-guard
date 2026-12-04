# Test Plan: SPEC-021 — Variantes completas do app isca

Segue o contrato FT-021 v1.0 (`test-strategy`). Uma seção por batch, registrada antes de escrever os testes do batch.

## BATCH-01 — Pasta compartilhada do HCE e `hceDisabled`

### Escopo

- **`hceDisabled`:** applicationId, rótulo, permissões exatas, a consulta do ADR-018 com e sem `MATCH_DISABLED_COMPONENTS`, a classe do serviço presente no APK, exportados e meta-data.
- **Permissões exatas por variante:** o "exatamente `{NFC}`" sai de `src/test` e vai para o teste de cada variante.
- **Controle do serviço ligado na `hce`.**
- **Reflexão no `DecoyApduService`:** sem campos e só os dois métodos do serviço.
- **Verificação do CI:** o passo "APK de cada variante da isca publicado" é extraído do `ci.yml` e rodado com o Git Bash.
- **Fora (contrato, `excluded`):** o `DecoyApduServiceTest` na `hceDisabled` (mesma classe), as variantes release, o ícone, e o aparelho com o Play Protect (SPEC-022).

### Infraestrutura

- Robolectric 4.18 `@Config(sdk = [36])`, JUnit 4, `ApplicationProvider`, como na SPEC-020. Nenhuma ferramenta nova.
- **Pastas:**
  - `src/testHceDisabled` só roda na `hceDisabled`;
  - `src/testHceService` (o ajudante `aidGroups`) entra nos conjuntos de teste da `hce` e da `hceDisabled` pelo `build.gradle.kts` da tarefa 1.
- **Valores escritos à mão:**
  - `io.github.valossa515.tapguard.decoy.hcedisabled` e "Teste Tap Guard HCE Off";
  - `android.permission.NFC` e `android.permission.BIND_NFC_SERVICE`;
  - a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE`;
  - a categoria `other` e o AID `F05441504755415244484345`;
  - o nome do serviço `io.github.valossa515.tapguard.decoy.DecoyApduService`, como literal no `HceDisabledManifestTest`, para que a mutação "tirar a pasta compartilhada" seja pega por asserção e não pela compilação;
  - os nomes dos métodos `processCommandApdu` e `onDeactivated`.
- Nomes de teste em frase entre crases.

### `MergedManifestTest` (src/test; todas as variantes)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `NFC` pedida (era "exatamente `{NFC}`") | `android.permission.NFC` entre as permissões pedidas; o conjunto exato fica no teste de cada variante | AC-003 |
| 2 a 6 | Sem mudança | `INTERNET` ausente; `uses-feature` de NFC não obrigatório; `Application` do framework; tela lançadora e exportada; nenhum receptor ou provedor | AC-004 a AC-007 |

### `NfcOnlyManifestTest` (src/testNfcOnly; cenário novo)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 6 | Permissões pedidas | Exatamente `{android.permission.NFC}` | AC-003 |

### `HceManifestTest` (src/testHce; cenários novos; o leitor do meta-data vai para o ajudante)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 7 | Permissões pedidas | Exatamente `{android.permission.NFC}` | AC-003 |
| 8 | Consulta do ADR-018 **sem** `MATCH_DISABLED_COMPONENTS` | Exatamente o `DecoyApduService` (ligado); é o controle da `hceDisabled` | AC-013 |

### `DecoyApduServiceTest` (src/testHce; cenário novo)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 5 | Reflexão | `declaredFields` vazio; nomes de `declaredMethods`, ordenados, iguais a `[onDeactivated, processCommandApdu]` | AC-021 |

### `HceDisabledManifestTest` (src/testHceDisabled)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | applicationId | `io.github.valossa515.tapguard.decoy.hcedisabled` | AC-002 |
| 2 | Rótulo | "Teste Tap Guard HCE Off" | AC-002 |
| 3 | Permissões pedidas | Exatamente `{android.permission.NFC}` | AC-003 |
| 4 | Consulta do ADR-018 **com** `MATCH_DISABLED_COMPONENTS` | Exatamente o serviço, com `enabled == false`, `BIND_NFC_SERVICE` e exportado | AC-013 |
| 5 | A mesma consulta **sem** o flag | Nada do pacote (o que o passo do pagamento padrão enxerga) | AC-013 |
| 6 | Classe declarada | `Class.forName` acha a classe, e ela é subclasse de `HostApduService` | AC-013 |
| 7 | Componentes exportados (com `MATCH_DISABLED_COMPONENTS`) | `DecoyActivity` e o serviço | AC-007 |
| 8 | Meta-data (pelo ajudante) | Uma `aid-group` de categoria `other` com só o AID `F05441504755415244484345` | AC-013 |

### Verificação do CI e do build

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Passo extraído do `ci.yml` | Sai 0: "artefato publicado para as variantes: nfcOnly hce hceDisabled" | AC-018 |
| 2 | APK no caminho publicado | `decoy-app/build/outputs/apk/hceDisabled/debug/decoy-app-hceDisabled-debug.apk` existe; o dex dele tem `DecoyApduService`, e o da `nfcOnly` não | AC-018 |
| 3 | `./gradlew build` | Testes de `nfcOnlyDebug`, `hceDebug` e `hceDisabledDebug`; lint das três; detekt e ktlint em `src/hceService`, `src/testHceService` e `src/testHceDisabled` | AC-001, AC-017 |

### Conferência por mutação (planejada; desfeita sem commit)

Método da seção Mutation Check do tester:
- uma rodada de controle sem mutação antes;
- uma mutação por vez, com troca exata (o trecho aparece uma vez) e diff mostrado;
- o arquivo restaurado byte a byte no `finally`;
- os resultados de teste apagados antes de cada execução, e só contam os mais novos que o início dela;
- só conta como pega a falha de asserção; a falha de compilação fica registrada à parte.

Roda `:decoy-app:testNfcOnlyDebugUnitTest`, `:decoy-app:testHceDebugUnitTest` e `:decoy-app:testHceDisabledDebugUnitTest` com `--continue`. A mutação do CI roda o passo extraído do `ci.yml`.

Pedidas pelo usuário:
1. tirar o `android:enabled="false"` da `hceDisabled`;
2. tirar a pasta compartilhada da `hceDisabled`:
   - (a) a pasta inteira (`listOf("hce")` no laço): o manifesto aponta para recursos que deixam de existir, e o build deve parar na ligação dos recursos (pega pelo build, não por asserção);
   - (b) só a pasta Kotlin;
3. voltar o "exatamente `{NFC}`" para `src/test`. **Deve sobreviver no BATCH-01:** todas as variantes pedem só `NFC`; só a `full` (BATCH-02) a derruba, e ela é rodada de novo no BATCH-02.

Acrescentadas, uma por cenário que as pedidas não exercem:

4. `READ_SMS` a mais no manifesto da `hceDisabled`;
5. `READ_SMS` a mais no manifesto `main` (deve ser pega em todas as variantes, agora pelo teste de cada uma);
6. `hceDisabled` sem o `applicationIdSuffix`;
7. rótulo da `hceDisabled` trocado ("Teste Tap Guard HCE");
8. serviço da `hceDisabled` sem `BIND_NFC_SERVICE`;
9. serviço da `hceDisabled` com `exported="false"`;
10. serviço da `hceDisabled` sem o meta-data;
11. `android:enabled="false"` posto no serviço da `hce`;
12. um campo no `DecoyApduService`;
13. um método a mais no `DecoyApduService` (`onCreate` que só chama `super`);
14. passo "Publica o APK da isca hceDisabled" tirado do `ci.yml` (roda o passo do CI, não o Gradle).

### Resultados (2026-12-02)

- **`./gradlew :decoy-app:build`:** verde. 51 testes de unidade, sem falha:
  - `nfcOnlyDebug`: 14 (1 novo);
  - `hceDebug`: 21 (3 novos);
  - `hceDisabledDebug`: 16 (8 novos, mais os 8 de `src/test`).

  Também passaram o lint das três variantes, o detekt (que lê `src/hceService`, `src/testHceService` e `src/testHceDisabled`) e o ktlint por conjunto.
- **Emenda 1.1 do contrato:** o ktlint e o detekt (`MatchingDeclarationName`) recusaram o nome `HceServiceMetaData.kt` para um arquivo cujo único tipo é `AidGroup`. O ajudante passou a se chamar `AidGroup.kt`. Só o nome mudou.
- **Verificação do CI 1:** o passo extraído sai 0 com "artefato publicado para as variantes: nfcOnly hce hceDisabled".
- **Verificação do CI 2:** `grep -a -c DecoyApduService` nos dex dá 1 na `hceDisabled` e na `hce`, e 0 na `nfcOnly`.

### Conferência por mutação (feita; nada commitado)

Método: rodada de controle (51 testes, nenhuma falha; o passo do CI sai 0); depois uma mutação por vez, com troca exata e diff, arquivo restaurado byte a byte e resultados apagados antes de cada execução. No fim, `git status` sem mudança em `decoy-app/src` nem no `ci.yml`.

| # | Mutação | Resultado |
| --- | --- | --- |
| 1 | Sem `android:enabled="false"` na `hceDisabled` | **Pega:** `hce query without disabled components finds nothing in the package` e `hce query with disabled components finds exactly the disabled service…` |
| 2a | Pasta compartilhada inteira fora da `hceDisabled` | **Pega pelo build**, não por asserção (era o esperado): `processHceDisabledDebugResources` falha com "AAPT: error: resource xml/decoy_apdu_service … not found"; as outras duas variantes rodam os 35 testes e passam |
| 2b | Só a pasta Kotlin fora da `hceDisabled` | **Pega:** `declared service class is in the apk and is a host apdu service` |
| 3 | O "exatamente `{NFC}`" de volta em `src/test` | **Sobrevive, por construção:** as três variantes do BATCH-01 pedem só `NFC`. Rodar de novo no BATCH-02, quando a `full` deve derrubá-la |
| 4 | `READ_SMS` a mais na `hceDisabled` | **Pega:** `HceDisabledManifestTest › requested permissions are exactly nfc` |
| 5 | `READ_SMS` a mais no manifesto `main` | **Pega nas três variantes:** `requested permissions are exactly nfc` da `nfcOnly`, da `hce` e da `hceDisabled` |
| 6 | `hceDisabled` sem `applicationIdSuffix` | **Pega:** `application id is decoy hcedisabled` |
| 7 | Rótulo "Teste Tap Guard HCE" na `hceDisabled` | **Pega:** `label is teste tap guard hce off` |
| 8 | Serviço da `hceDisabled` sem `BIND_NFC_SERVICE` | **Pega:** `hce query with disabled components finds exactly the disabled service…` |
| 9 | Serviço da `hceDisabled` com `exported="false"` | **Pega:** `exported components are the activity and the service` e a consulta com o flag |
| 10 | Serviço da `hceDisabled` sem meta-data | **Pega:** `meta data has one other group with exactly the proprietary aid` |
| 11 | `android:enabled="false"` no serviço da `hce` | **Pega:** `HceManifestTest › hce query without disabled components finds the enabled service` |
| 12 | Campo `lastCommand` no `DecoyApduService` | **Pega:** `class has no fields and only the two service methods` |
| 13 | `onCreate` a mais no `DecoyApduService` | **Pega:** `class has no fields and only the two service methods` |
| 14 | Passo "Publica o APK da isca hceDisabled" fora do `ci.yml` | **Pega pelo passo do CI:** sai 1 com "Variante hceDisabled sem passo de artefato (name: decoy-hceDisabled-debug)." |

**Ambiente:**
- As mutações 1 a 13 rodaram por um script Python que chama o `gradlew.bat`. O `bash` que o Python abre no Windows começa sem `PATH` e sem `JAVA_HOME`, e nele o `awk` trata de outro jeito as linhas CRLF da cópia de trabalho.
- Por isso a mutação 14 e o controle do passo do CI rodaram direto no Git Bash. No CI, que roda em Linux com LF, isso não acontece.

**Sugestão 1 da revisão, aplicada depois da aprovação:**
- O teste de reflexão do `DecoyApduServiceTest` passou a ignorar membros com `isSynthetic`, porque ferramentas de cobertura inserem campos e métodos sintéticos.
- Nova rodada de controle: 51 testes, nenhuma falha.
- As mutações 12 (campo `lastCommand`) e 13 (`onCreate` a mais) continuam pegas pelo mesmo teste.

## BATCH-02 — Variante `full`

Segue o contrato FT-021 v1.3 (emenda 1.3, `test-strategy`). Registrado antes de escrever os testes do batch.

### Escopo

- **`full`:**
  - applicationId e rótulo;
  - permissões exatas;
  - `uses-feature` de NFC e de telefonia não obrigatórios;
  - exportados;
  - o serviço de HCE pela pasta compartilhada (consulta do ADR-018 e meta-data);
  - o serviço de acessibilidade declarado.
- **`DecoyAccessibilityService`:**
  - eventos escritos à mão, sem efeito;
  - log vazio;
  - nenhuma ação global;
  - nenhum arquivo;
  - por reflexão, sem campos e só os dois métodos (membros sintéticos ignorados);
  - meta-data com exatamente dois atributos.
- **Tela, em todas as variantes:** nenhum pedido de permissão e nenhuma atividade iniciada.
- **Verificação do CI:** o passo "APK de cada variante da isca publicado" cobra a `full`.
- **Fora (contrato, `excluded`):**
  - o `DecoyApduServiceTest` na `full` (mesma classe da `hce`);
  - as variantes release;
  - o ícone;
  - ligar a acessibilidade e o Play Protect em aparelho (SPEC-022).

### Infraestrutura

- **Base:** Robolectric 4.18 com `@Config(sdk = [36])`, JUnit 4 e `ApplicationProvider`, como na SPEC-020. Nenhuma ferramenta nova.
- **Pastas:**
  - `src/testFull` só roda na `full`;
  - o ajudante `aidGroups` (`src/testHceService`) entra no conjunto de teste da `full` pelo laço do `build.gradle.kts` (tarefa 4).
- **Serviço:** criado com `Robolectric.setupService`. As ações globais são lidas de `shadowOf(service).globalActionsPerformed`, que no clone respondia.
- **Eventos:** construídos com `AccessibilityEvent(int)` (API 30; o `obtain` é obsoleto desde a 33).
- **Valores escritos à mão:**
  - `io.github.valossa515.tapguard.decoy.full` e "Teste Tap Guard Completo";
  - as quatro permissões;
  - `android.hardware.nfc` e `android.hardware.telephony`;
  - as ações `HOST_APDU_SERVICE` e `android.accessibilityservice.AccessibilityService`;
  - `BIND_NFC_SERVICE` e `BIND_ACCESSIBILITY_SERVICE`;
  - o AID `F05441504755415244484345`;
  - os nomes dos dois serviços, como literais no `FullManifestTest`;
  - os atributos `description` e `canRetrieveWindowContent`;
  - os métodos `onAccessibilityEvent` e `onInterrupt`.

### `FullManifestTest` (src/testFull)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | applicationId | `io.github.valossa515.tapguard.decoy.full` | AC-002 |
| 2 | Rótulo | "Teste Tap Guard Completo" | AC-002 |
| 3 | Permissões pedidas | Exatamente `{NFC, SYSTEM_ALERT_WINDOW, READ_SMS, RECEIVE_SMS}` | AC-003 |
| 4 | `uses-feature` | `android.hardware.nfc` e `android.hardware.telephony` declarados, sem `FLAG_REQUIRED` | AC-005 |
| 5 | Exportados (com `MATCH_DISABLED_COMPONENTS`) | `DecoyActivity`, `DecoyApduService` e `DecoyAccessibilityService` | AC-007 |
| 6 | Consulta do ADR-018 (com o flag) | Exatamente o `DecoyApduService`, ligado, exportado, com `BIND_NFC_SERVICE` | AC-008 |
| 7 | Meta-data do HCE (ajudante) | Uma `aid-group` `other` com só o AID proprietário | AC-008 |
| 8 | Consulta de serviços de acessibilidade | Exatamente o `DecoyAccessibilityService`, com `BIND_ACCESSIBILITY_SERVICE` | AC-010 |

### `DecoyAccessibilityServiceTest` (src/testFull)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Eventos escritos à mão (`TYPE_WINDOW_STATE_CHANGED`, `TYPE_VIEW_TEXT_CHANGED` com texto, `TYPE_VIEW_CLICKED`, `TYPE_NOTIFICATION_STATE_CHANGED`, com pacote e classe) e `null`; depois `onInterrupt` | Cada chamada volta normalmente; tipo, pacote, classe e texto de cada evento iguais aos de antes | AC-011 |
| 2 | Log | `ShadowLog` vazio depois dos eventos, de `onInterrupt` e de rodar o looper principal | AC-011 |
| 3 | Ações globais | `globalActionsPerformed` vazio | AC-011 |
| 4 | Gravação | `fileList`, `databaseList`, `shared_prefs` e `cache` vazios | AC-011 |
| 5 | Reflexão, ignorando sintéticos | Sem campos; métodos `[onAccessibilityEvent, onInterrupt]` | AC-012 |
| 6 | Meta-data pelo `ServiceInfo` | Tag `accessibility-service`; atributos exatamente `{canRetrieveWindowContent, description}`; `canRetrieveWindowContent` falso | AC-010 |

### `DecoyActivityTest` (src/test; cenário novo, todas as variantes)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 3 | Tela aberta e looper principal rodado | `lastRequestedPermission` nulo; `nextStartedActivity` nulo na tela e na aplicação | AC-006 |

### Conferência por mutação (planejada; desfeita sem commit)

**Método:** o mesmo do BATCH-01, agora com as quatro variantes:
- `:decoy-app:testNfcOnlyDebugUnitTest`, `:decoy-app:testHceDebugUnitTest`, `:decoy-app:testHceDisabledDebugUnitTest` e `:decoy-app:testFullDebugUnitTest`, com `--continue`;
- a mutação do `uses-feature` roda o `:decoy-app:lintFullDebug`;
- a do CI roda o passo extraído do `ci.yml`.

Pedidas pelo usuário:
1. **Refeita do BATCH-01 (mutação 3):** o "exatamente `{NFC}`" de volta em `src/test`. **Agora deve cair pela `full`.**
2. `accessibilityEventTypes="typeAllMask"` no XML;
3. `canRetrieveWindowContent="true"`;
4. um `Log.d` no `onAccessibilityEvent`;
5. `requestPermissions` na tela;
6. sem o `uses-feature` de telefonia: deve cair pelo lint (`PermissionImpliesUnsupportedChromeOsHardware`).

Acrescentadas, uma por cenário que as pedidas não exercem:

7. `performGlobalAction(GLOBAL_ACTION_BACK)` no `onAccessibilityEvent`;
8. um campo no `DecoyAccessibilityService`;
9. `onServiceConnected` a mais no `DecoyAccessibilityService`;
10. o evento alterado no `onAccessibilityEvent` (`event?.text?.clear()`);
11. preferência gravada no `onInterrupt`;
12. `startActivity` da tela de sobreposição na tela;
13. sem `RECEIVE_SMS`;
14. `full` sem o `applicationIdSuffix`;
15. rótulo da `full` trocado;
16. serviço de acessibilidade sem `BIND_ACCESSIBILITY_SERVICE`;
17. serviço de acessibilidade com `exported="false"`;
18. `uses-feature` de telefonia com `required="true"`;
19. `full` fora do laço da pasta compartilhada (só o Kotlin; o meta-data continua);
20. passo "Publica o APK da isca full" tirado do `ci.yml`.

### Resultados (2026-12-02)

- **`./gradlew :decoy-app:build`:** verde, com 77 testes de unidade e nenhuma falha:
  - `nfcOnlyDebug`: 15;
  - `hceDebug`: 22;
  - `hceDisabledDebug`: 17;
  - `fullDebug`: 23 (8 do `FullManifestTest`, 6 do `DecoyAccessibilityServiceTest` e 9 de `src/test`).

  Cada variante ganhou o caso novo do `DecoyActivityTest`. O lint das quatro variantes passa; o `lintFullDebug` não acusa nada.
- **APK da `full`:** o `aapt2 dump badging` mostra as quatro permissões, e `android.hardware.nfc` e `android.hardware.telephony` como `uses-feature-not-required`.
- **Classe do serviço de HCE nos dex** (lidos com o `zipfile` do Python, porque o `unzip` sumiu do `PATH` do Git Bash nesta sessão): `DecoyApduService` aparece na `full`, na `hce` e na `hceDisabled`, e não na `nfcOnly`.
- **Respostas do Robolectric 4.18:** as mesmas do clone descartável:
  - o meta-data lido do `ServiceInfo` tem só `description` e `canRetrieveWindowContent`;
  - `globalActionsPerformed` responde;
  - `lastRequestedPermission` e `nextStartedActivity` são nulos.
- **Passo do CI extraído:** sai 0 com "artefato publicado para as variantes: nfcOnly hce hceDisabled full". O passo "Nenhum manifesto declara INTERNET" também sai 0.

### Conferência por mutação (completa em duas rodadas; nada commitado)

A rodada de controle passou: 77 testes sem falha, e o `lintFullDebug` saiu 0.

**A execução foi interrompida pelo Claude Code** durante a mutação 12, porque o sistema ficou com pouca memória.
- O processo morto não chegou ao `finally`, e a mutação 12 ficou aplicada no `DecoyActivity.kt`.
- Ela foi conferida pelo diff e desfeita com `git checkout`; `decoy-app/src` e `.github` voltaram a ficar iguais ao `HEAD`.
- As mutações 12 a 19 ficaram para uma segunda rodada.

**Segunda rodada (mutações 12 a 19):**
- Com pouca memória: cada mutação só com a tarefa da variante afetada, uma tarefa Gradle por vez, `--no-daemon`, `-Dorg.gradle.jvmargs=-Xmx1024m` e `-Pkotlin.compiler.execution.strategy=in-process`, tudo só na linha de comando (o `gradle.properties` não mudou).
- Controles antes:
  - as quatro tarefas de teste, uma depois da outra: 15 + 22 + 17 + 23 testes, nenhuma falha;
  - para as mutações da `full`, `testFullDebugUnitTest` (23, nenhuma falha) e `lintFullDebug` (sai 0, nenhum achado).
- Resultados apagados e contados de novo a cada tarefa; arquivo restaurado no `finally`; fontes iguais ao `HEAD` no fim.
- A memória não faltou.

| # | Mutação | Resultado |
| --- | --- | --- |
| 1 | (mutação 3 do BATCH-01) "exatamente `{NFC}`" de volta em `src/test` | **Pega pela `full`, como previsto:** `testFull › MergedManifestTest › nfc permission is requested` |
| 2 | `accessibilityEventTypes="typeAllMask"` no XML | **Pega:** `meta data has exactly description and can retrieve window content false` |
| 3 | `canRetrieveWindowContent="true"` | **Pega:** o mesmo cenário do meta-data |
| 4 | `Log.d` no `onAccessibilityEvent` | **Pega:** `nothing is logged after the events and the main looper idle` |
| 5 | `requestPermissions` na tela | **Pega nas quatro variantes:** `screen requests no permission and starts no activity` |
| 6 | Sem o `uses-feature` de telefonia | **Pega pelo lint, como previsto:** o `lintFullDebug` sai 1 com `PermissionImpliesUnsupportedChromeOsHardware` nas linhas de `READ_SMS` e `RECEIVE_SMS`. Também cai no teste: `nfc and telephony features are declared and not required` |
| 7 | `performGlobalAction(GLOBAL_ACTION_BACK)` | **Pega:** `no global action is performed` |
| 8 | Campo `lastEvent` no serviço | **Pega:** `class has no fields and only the two service methods` |
| 9 | `onServiceConnected` a mais | **Pega:** o mesmo cenário de reflexão |
| 10 | `event?.text?.clear()` | **Pega:** `each event returns normally and stays unchanged and interrupt returns` |
| 11 | Preferência gravada no `onInterrupt` | **Pega:** `no file database shared preferences or cache after the events` |
| 12 | `startActivity` da tela de sobreposição na tela | **Pega nas quatro variantes** (quatro tarefas, uma depois da outra): `screen requests no permission and starts no activity` |
| 13 | Sem `RECEIVE_SMS` | **Pega:** `requested permissions are exactly nfc overlay and sms` |
| 14 | `full` sem `applicationIdSuffix` | **Pega:** `application id is decoy full` |
| 15 | Rótulo "Teste Tap Guard Full" | **Pega:** `label is teste tap guard completo` |
| 16 | Acessibilidade sem `BIND_ACCESSIBILITY_SERVICE` | **Pega:** `accessibility query finds exactly the service with bind accessibility service` |
| 17 | Acessibilidade com `exported="false"` | **Pega:** `exported components are the activity and the two services` |
| 18 | Telefonia com `required="true"` | **Pega pelo teste:** `nfc and telephony features are declared and not required`. O lint **não** pega (`lintFullDebug` sai 0) |
| 19 | `full` fora do laço da pasta compartilhada (só o Kotlin) | **Pega só pelo lint:** o `lintFullDebug` sai 1 com `MissingClass` ("Class referenced in the manifest, io.github.valossa515.tapguard.decoy.DecoyApduService, was not found"). O lint está no `check`, então o `./gradlew build` e o CI falham. Os 23 testes da `full` **passam**, e o `assembleFullDebug` monta o APK sem a classe. Diferente da `hceDisabled`, o `FullManifestTest` não tem o cenário que carrega a classe pelo nome; ver a revisão |
| 20 | Passo "Publica o APK da isca full" fora do `ci.yml` | **Pega pelo passo do CI** (rodado à parte, no Git Bash): sai 1 com "Variante full sem passo de artefato (name: decoy-full-debug)." |

## BATCH-03 — Variante `lookalike` e banco fictício no debug do `app`

Segue o contrato FT-021 v1.4 (emenda 1.4, `test-strategy`). Registrado antes de escrever os testes do batch.

### Escopo

- **`lookalike`:** applicationId, rótulo, permissões exatas, nenhum serviço (nem pela consulta do ADR-018) e exportados.
- **`app` em debug, pelo grafo do Hilt:**
  - a lista `TestBanks.apps` é exatamente o banco fictício escrito à mão;
  - o S9 marca a isca e não marca o pacote fictício;
  - o S1 não dispensa o pacote fictício instalado por um app de clonagem.
- **`app` nos dois builds:** os nomes fictícios não casam com nenhum banco real (`KnownBanks.apps`).
- **Verificações do CI:**
  - o passo "Banco de teste só no APK de debug", extraído do `ci.yml`, roda sobre os APKs locais;
  - o passo "APK de cada variante da isca publicado" cobra a `lookalike`.
- **Qualidade (AC-017):** violações do detekt plantadas em `app/src/debug`, `app/src/release` e `app/src/testDebug`; `lintRelease` no `check`.
- **Fora (contrato, `excluded`):** teste em `app/src/testRelease` (a prova do release é só o passo do CI), as variantes release do `decoy-app`, o ícone, e o aparelho com o Play Protect (SPEC-022).

### Infraestrutura

- **`decoy-app`:** Robolectric 4.18 com `@Config(sdk = [36])`, JUnit 4 e `ApplicationProvider`, como na SPEC-020. `src/testLookalike` só roda na `lookalike`.
- **`app`, `TestBanksTest`:** `@HiltAndroidTest` com `HiltAndroidRule`, `@Config(sdk = [36], application = HiltTestApplication::class)`, como o `DetectionModuleTest`. Os coletores vêm do grafo (`List<SignalCollector>` injetada) e as instalações de `anInstalledApp` (fixtures do `core-domain`). `src/testDebug` só roda no debug, e o `./gradlew build` só roda os testes de debug (AGP 9).
- **`app`, `FictitiousBankNameTest`:** JUnit 4 sem Robolectric, em `src/test`. Não lê o `TestBanks`, então vale nos dois builds.
- **Valores escritos à mão:**
  - `io.github.valossa515.tapguard.decoy.lookalike` e "Banco Tap Guard Teste", nos dois módulos, com um comentário em cada teste apontando para o outro;
  - "Tap Guard Teste" e `io.github.valossa515.tapguard.testbank`;
  - `android.permission.NFC` e a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE`.
- **Passo do dex no Windows:** o Git Bash desta máquina não tem `unzip`. O passo extraído roda com um substituto de `unzip -p` em Python (`zipfile`, só leitura), posto no `PATH` só dessa execução. O script do passo não muda.

### `LookalikeManifestTest` (src/testLookalike)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | applicationId | `io.github.valossa515.tapguard.decoy.lookalike` | AC-002 |
| 2 | Rótulo | "Banco Tap Guard Teste" | AC-002 |
| 3 | Permissões pedidas | Exatamente `{android.permission.NFC}` | AC-003 |
| 4 | Serviços declarados (com `MATCH_DISABLED_COMPONENTS`) | Nenhum | AC-009 |
| 5 | Consulta do ADR-018 | Nada do pacote | AC-009 |
| 6 | Componentes exportados | Só `DecoyActivity` | AC-007 |

### `TestBanksTest` (app/src/testDebug)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `TestBanks.apps` | Exatamente `{KnownBankApp("Tap Guard Teste", "io.github.valossa515.tapguard.testbank")}` | AC-014 |
| 2 | S9 do grafo com a isca (pacote `…decoy.lookalike`, rótulo "Banco Tap Guard Teste") | `{BANK_LOOKALIKE}` | AC-014 |
| 3 | S9 do grafo com o pacote fictício e o mesmo rótulo | Vazio | AC-014 |
| 4 | S1 do grafo com o pacote fictício instalado por cada app de `KnownCloneApps` | `{UNTRUSTED_INSTALL_SOURCE}`: a exceção de clonagem não vale para o banco fictício | AC-014 |

### `FictitiousBankNameTest` (app/src/test)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `BankLookalikeCollector(KnownBanks.apps)` com o pacote da isca e os rótulos "Banco Tap Guard Teste" e "Tap Guard Teste" | Vazio nos dois: o nome fictício não imita nenhum banco real | AC-015 |

### Verificação do CI e do build

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Passo "Banco de teste só no APK de debug" sobre os APKs do `./gradlew build` | Sai 0. No debug, 1 para o nome e 1 para o pacote; no release, 0 e 0; `Nubank` 1 nos dois | AC-016 |
| 2 | Passo "APK de cada variante da isca publicado" | Sai 0: "nfcOnly hce hceDisabled full lookalike" | AC-018 |
| 3 | `./gradlew build` | Testes das cinco variantes debug do `decoy-app` e do debug do `app`; lint das cinco variantes e do debug e release do `app`; detekt e ktlint nas pastas novas | AC-001, AC-017 |

### Conferência por mutação (planejada; desfeita sem commit)

**Método:** o do BATCH-02, com pouca memória:
- uma tarefa Gradle por vez, só as tarefas que a mutação afeta;
- rodada de controle sem mutação antes;
- troca exata (ou arquivo criado ou apagado), com diff;
- arquivo restaurado no `finally`;
- resultados de teste apagados antes de cada tarefa, e só contam os mais novos que o início dela;
- só conta como pega a falha de asserção; falha de compilação, de lint ou de passo do CI fica registrada à parte.

**Tarefas:**
- `:app:testDebugUnitTest --tests` com as classes afetadas;
- `:decoy-app:testLookalikeDebugUnitTest`;
- para as mutações do dex, `:app:assembleDebug` e `:app:assembleRelease` seguidos do passo extraído.

Pedidas pelo usuário:
1. banco fictício em `src/main` (o `TestBanks` com o banco em `app/src/main`; os de `src/debug` e `src/release` apagados): deve derrubar o passo do CI;
2. banco fictício também em `src/release`: deve derrubar o passo do CI;
3. `TestBanks.apps` fora do `DetectionModule`;
4. `TestBanks.apps` também no S1;
5. rótulo da `lookalike` trocado ("Banco Tap Guard Test");
6. `lintRelease` fora do `check`. **Nenhum teste lê o `check`.** O que se confere:
   - o `--dry-run` do `:app:check`;
   - uma violação de lint plantada em `app/src/release` derruba o `check` com a linha e passa sem ela.

Acrescentadas, uma por cenário que as pedidas não exercem:

7. `TestBanks` do debug vazio: deve cair no teste e no controle do debug do passo do CI;
8. pacote do banco fictício trocado pelo da isca (`…decoy.lookalike`);
9. `lookalike` sem o `applicationIdSuffix`;
10. manifesto da `lookalike` com `READ_SMS`;
11. `lookalike` com o serviço de HCE: entra no laço da pasta compartilhada e declara o `<service>` num manifesto próprio;
12. entrada parecida com o nome fictício em `KnownBanks.apps` (`KnownBankApp("TapGuard Teste", "com.example.tapguard")`);
13. passo "Publica o APK da isca lookalike" tirado do `ci.yml` (roda o passo do CI, não o Gradle).

**Conferências de qualidade (AC-017):**
- a. uma violação do detekt (`MagicNumber`) em `app/src/debug`, outra em `app/src/release` e outra (`FunctionOnlyReturningConstant`, fora da isenção) em `app/src/testDebug`: cada uma deve derrubar o `:app:detekt`;
- b. a violação em `app/src/debug` **sem** o `fileTree`: deve passar (prova que o `fileTree` é o que a pega);
- c. o `app/detekt.yml` sem `**/src/test*/**`: os nomes entre crases do `TestBanksTest` devem derrubar o `:app:detekt` (`FunctionNaming`).

### Resultados (2026-12-04)

- **`./gradlew build`:** verde em 126 s, com o daemon. `core-data/schemas` ficou sem diferença.
  - `app`, `testDebugUnitTest`: 43 testes, 5 novos (4 do `TestBanksTest` e 1 do `FictitiousBankNameTest`);
  - `decoy-app`, 92 testes nas cinco variantes debug: `nfcOnly` 15, `hce` 22, `hceDisabled` 17, `full` 23 e `lookalike` 15 (6 do `LookalikeManifestTest` e 9 de `src/test`);
  - lint das cinco variantes do `decoy-app` e do `lintDebug` e `lintRelease` do `app`, sem achado;
  - detekt (agora lendo `app/src/debug`, `app/src/release` e `app/src/testDebug`) e ktlint, sem achado.
- **Passo "Banco de teste só no APK de debug"**, sobre os APKs do build: sai 0. Contagem com `grep -a -c`:

  | Cadeia | `app-debug.apk` | `app-release-unsigned.apk` |
  | --- | ---: | ---: |
  | `Tap Guard Teste` | 1 | 0 |
  | `tapguard.testbank` | 1 | 0 |
  | `Nubank` | 1 | 1 |

  São os números do clone descartável.
- **Passo "APK de cada variante da isca publicado":** sai 0, com "artefato publicado para as variantes: nfcOnly hce hceDisabled full lookalike". O passo "Nenhum manifesto declara INTERNET" também sai 0.
- **Nada diferente do clone descartável:**
  - o `fileTree` faz o detekt ler as pastas novas do `app`;
  - a `src/testDebug` precisa da isenção `**/src/test*/**`;
  - o `lintRelease` passa;
  - o Hilt de teste funciona em `src/testDebug` sem dependência nova (o `kspTest` já cobre o conjunto `testDebug`).

### Conferência por mutação (feita; nada commitado)

**Método:**
- um script Python no scratchpad, fora do repositório;
- uma tarefa Gradle por vez, com o daemon; a memória não faltou;
- resultados apagados antes de cada tarefa e só os mais novos que o início dela contados;
- arquivo restaurado no `finally`; `git status` limpo depois de cada mutação.

**Passos do CI:** extraídos do `ci.yml` a cada execução (a mutação 13 muda o próprio `ci.yml`) e rodados no Git Bash. No passo do dex, um substituto de `unzip -p` em Python (`zipfile`) vai no `PATH` só dessa execução.

**Rodada de controle:** `TestBanksTest`, `FictitiousBankNameTest` e `DetectionModuleTest` com 9 testes e nenhuma falha; `testLookalikeDebugUnitTest` com 15 e nenhuma falha; os dois passos do CI saem 0.

| # | Mutação | Resultado |
| --- | --- | --- |
| 1 | Banco fictício em `src/main` (o `TestBanks` do debug em `app/src/main`; os de `src/debug` e `src/release` apagados) | **Pega pelo passo do CI:** sai 1 com "O APK de release contem 'Tap Guard Teste'" e "… 'tapguard.testbank'". Os 9 testes do `app` passam, como esperado: só o passo olha o release |
| 2 | Banco fictício também em `src/release` | **Pega pelo passo do CI:** as mesmas duas mensagens. Os testes passam, pelo mesmo motivo |
| 3 | `TestBanks.apps` fora do `DetectionModule` | **Pega:** `TestBanksTest › graph s9 flags the lookalike decoy` |
| 4 | `TestBanks.apps` também no S1 | **Pega:** `TestBanksTest › graph s1 does not exempt the fictitious bank package installed by a clone app` (o cenário da emenda 1.4) |
| 5 | Rótulo "Banco Tap Guard Test" na `lookalike` | **Pega:** `LookalikeManifestTest › label is banco tap guard teste` |
| 6 | `lintRelease` fora do `check` | **Agora pega pelo passo do CI "Lint de cada variante no check"** (emenda 1.5; ver abaixo). Na rodada original, **nenhum teste nem passo do CI pegava**, como previsto: nada lia o `check`. Com uma violação plantada em `app/src/release` (`LocaleManager`, API 33, contra o `minSdk` 26): **com a linha**, o `lintDebug` sai 0, o `lintRelease` sai 1 com `NewApi` e o `:app:check` sai 1; **sem a linha**, o `:app:check` sai 0. Isso prova que a linha é o que pega um erro de lint só do release. Igual ao `lint<Variante>Debug` e ao `fileTree` do `decoy-app` (ADR-024), a linha fica protegida pela revisão |
| 7 | `TestBanks` do debug vazio | **Pega:** `test banks are exactly the hand-written fictitious bank` e `graph s9 flags the lookalike decoy`. **O passo do CI também cai:** "O APK de debug nao contem …" para as duas cadeias (o controle positivo) |
| 8 | Pacote do banco fictício trocado pelo da isca | **Pega:** `test banks are exactly…`, `graph s9 flags the lookalike decoy` e `graph s9 does not flag the fictitious bank package` |
| 9 | `lookalike` sem `applicationIdSuffix` | **Pega:** `application id is decoy lookalike` |
| 10 | Manifesto da `lookalike` com `READ_SMS` | **Pega:** `requested permissions are exactly nfc` |
| 11 | `lookalike` com o serviço de HCE (no laço e com o `<service>` num manifesto próprio) | **Pega:** `declares no service`, `hce query of adr 018 finds nothing in the package` e `exported components are only the activity` |
| 12 | `KnownBankApp("TapGuard Teste", "com.example.tapguard")` em `KnownBanks.apps` | **Pega:** `FictitiousBankNameTest › fictitious names match no real bank`. Só o teste do `app` rodou; o teste da lista no `core-detection` também cairia |
| 13 | Passo "Publica o APK da isca lookalike" fora do `ci.yml` | **Pega pelo passo do CI:** sai 1 com "Variante lookalike sem passo de artefato (name: decoy-lookalike-debug)." |

**Placar:** 9 pegas por asserção (3, 4, 5, 7, 8, 9, 10, 11, 12); 3 pegas só pelo passo do CI (1, 2, 13), e a 7 também por ele; 1 que nenhuma verificação automática pegava (6). Desde a emenda 1.5, a 6 também cai num passo do CI: são 4 pegas só por passo do CI e nenhuma sem cobertura.

**Conferências de qualidade (AC-017),** cada uma só com o `:app:detekt`:

| # | Conferência | Resultado |
| --- | --- | --- |
| a1 | `MagicNumber` em `app/src/debug` | **Derruba:** sai 1, `TestBanks.kt:15:42 … [MagicNumber]` |
| a2 | `MagicNumber` em `app/src/release` | **Derruba:** sai 1, `TestBanks.kt:10:42 … [MagicNumber]` |
| a3 | `FunctionOnlyReturningConstant` (fora da isenção) em `app/src/testDebug` | **Derruba:** sai 1. A isenção só cobre as nove regras |
| b | A violação de a1 com o detekt sem o `fileTree` | **Passa** (sai 0), como no clone: o `fileTree` é o que pega a violação |
| c | `app/detekt.yml` sem `**/src/test*/**` no `FunctionNaming` | **Derruba:** sai 1, com 4 `FunctionNaming` nos nomes entre crases do `TestBanksTest`. A isenção é o que deixa os nomes de teste passarem |

### Emenda 1.5 — passo "Lint de cada variante no check" (2026-12-04)

Sugestão 1 do review do BATCH-03. O passo fica no job "Build e testes", depois do build:
- lê as variantes dos `create("...")` do `decoy-app`, como o passo do artefato;
- roda `./gradlew :app:check :decoy-app:check --dry-run`;
- exige no grafo `:app:lintDebug`, `:app:lintRelease` e o `:decoy-app:lint<Variante>Debug` de cada variante.

Rodado com o executor da conferência: o passo é extraído do `ci.yml` e roda no Git Bash; o arquivo é restaurado no `finally`.

| # | Caso | Resultado |
| --- | --- | --- |
| 1 | Controle, sem mutação | Sai 0: "OK: o check roda :app:lintDebug :app:lintRelease :decoy-app:lintNfcOnlyDebug :decoy-app:lintHceDebug :decoy-app:lintHceDisabledDebug :decoy-app:lintFullDebug :decoy-app:lintLookalikeDebug" |
| 2 | Mutação 6: `dependsOn("lintRelease")` tirado do `check` do `app` | **Pega:** sai 1 com "O check nao roda :app:lintRelease: as pastas dessa variante ficariam sem lint." |
| 3 | `lookalike` fora do laço do lint do `decoy-app` (`android.productFlavors.filter { it.name != "lookalike" }.map`) | **Pega:** sai 1 com "O check nao roda :decoy-app:lintLookalikeDebug: …" |

**Sugestão 2:** o AC-019 (aceite 1.2) diz agora que os testes de código sem API do Android usam JUnit 4 sem Robolectric, como o `FictitiousBankNameTest`.

