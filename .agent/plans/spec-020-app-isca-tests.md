# Test Plan: SPEC-020 — App isca básico

Segue o contrato FT-020 v1.0 (`test-strategy`). Uma seção por batch, registrada antes de escrever os testes do batch.

## BATCH-01 — Base e `nfcOnly`

### Escopo

Manifesto mesclado (permissões, `uses-feature`, `Application`, componentes), tela (`DecoyActivity` + `activity_decoy`), applicationId e rótulo da `nfcOnly`, ausência de serviço de HCE. A verificação do CI ("APK de cada variante da isca publicado") é conferida rodando o passo extraído do `ci.yml`. O desenho do ícone e as variantes release ficam fora (contrato, `excluded`).

### Infraestrutura

- Robolectric 4.18 `@Config(sdk = [36])`, JUnit 4, `ApplicationProvider` e `ActivityScenario` do `androidx.test:core`, como o `MergedManifestTest` do `app`. Nenhuma ferramenta nova.
- Pastas: `src/test` roda em todas as variantes; `src/testNfcOnly` só na `nfcOnly`. O BATCH-01 não cria `src/testHce`: o Gradle 9 falha numa pasta de teste sem teste (`failOnNoDiscoveredTests`).
- Valores esperados escritos à mão: `android.permission.NFC`, `android.permission.INTERNET`, `android.hardware.nfc`, `io.github.valossa515.tapguard.decoy.nfconly`, "Teste Tap Guard NFC", "App de teste do Tap Guard", a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE`. Nenhum teste lê `R.string` como valor esperado.
- Nomes em frase entre crases, como no resto do projeto.

### `MergedManifestTest` (src/test; todas as variantes)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Permissões pedidas | Exatamente `{android.permission.NFC}` | AC-004 |
| 2 | `INTERNET` | Não está entre as pedidas | AC-005 |
| 3 | `uses-feature` | `android.hardware.nfc` declarado, sem `FLAG_REQUIRED` | AC-004 |
| 4 | Classe da aplicação | A `Application` do framework (nada roda ao abrir) | BR-009 |
| 5 | Lançadora | A intent de abertura do pacote aponta para `DecoyActivity`, que é exportada | AC-006 |
| 6 | Receptores e provedores | Nenhum, inclusive desligados | AC-006 |

### `DecoyActivityTest` (src/test; todas as variantes)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Título da tela | "App de teste do Tap Guard" | AC-003 |
| 2 | Nome da variante | Texto igual ao rótulo do pacote (o rótulo é conferido literal no teste da variante) | AC-003 |

### `NfcOnlyManifestTest` (src/testNfcOnly)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | applicationId | `io.github.valossa515.tapguard.decoy.nfconly` | AC-002 |
| 2 | Rótulo | "Teste Tap Guard NFC" | AC-003 |
| 3 | Serviços declarados (com `MATCH_DISABLED_COMPONENTS`) | Nenhum | AC-007 |
| 4 | Consulta do ADR-018 (`HOST_APDU_SERVICE` + `MATCH_DISABLED_COMPONENTS`) | Nada do pacote | AC-007 |
| 5 | Componentes exportados | Só a `DecoyActivity` | AC-006 |

O cenário 4 não tem controle positivo nesta variante: o BATCH-02 roda a mesma consulta na `hce` e exige o serviço achado, o que prova que a consulta funciona no Robolectric.

### Verificação do CI

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Passo extraído do `ci.yml`, com o passo de artefato da `nfcOnly` | Sai 0: "artefato publicado para as variantes: nfcOnly" | AC-013 |
| 2 | Sem variante em `productFlavors` | Sai 1 | AC-013 |
| 3 | APK no caminho publicado depois do build | `decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk` existe | AC-013 |

### Conferência por mutação (desfeita sem commit)

Uma alteração por vez, com o arquivo restaurado mesmo se a execução falhar; resultados de teste apagados antes de cada execução e só contam os gerados nela; controle sem mutação antes. Pedidas pelo usuário e acrescentadas pela revisão:

1. `android.permission.INTERNET` no manifesto `main`;
2. applicationId igual nas variantes: sem o `applicationIdSuffix` da `nfcOnly`;
3. passo "Publica o APK da isca nfcOnly" tirado do `ci.yml`;
4. `uses-feature` de NFC com `required="true"`;
5. `DecoyActivity` com `exported="false"` e sem o filtro de lançador (o lint recusa só `exported="false"` com o filtro);
6. um receptor exportado no manifesto `main`;
7. rótulo da `nfcOnly` trocado ("Tap Guard NFC");
8. segunda linha da tela mostrando o título em vez do nome da variante;
9. permissão `android.permission.READ_SMS` a mais (S8).

### Resultados do BATCH-01 — 2026-12-01

- **Testes novos:** 13, todos passaram, nenhum ignorado (também no Windows): 6 no `MergedManifestTest`, 2 no `DecoyActivityTest` e 5 no `NfcOnlyManifestTest`, na variante `nfcOnlyDebug`. O `DecoyAppSmokeTest` saiu.
- **Emenda 1.1 do contrato** (antes de commitar os testes): com o detekt lendo `src/testNfcOnly`, a regra `FunctionNaming` recusou os nomes entre crases. O `decoy-app/detekt.yml` estende às pastas `src/test*` as isenções de teste de nove regras da configuração padrão. Conferido que `FunctionOnlyReturningConstant` (fora da lista) ainda derruba em `src/testNfcOnly` e que `MagicNumber` ainda derruba em `src/nfcOnly`.
- **Verificação do CI:** o passo "APK de cada variante da isca publicado", extraído do `ci.yml` e rodado com o Git Bash, sai 0 ("artefato publicado para as variantes: nfcOnly"); o APK existe no caminho publicado depois do build. O YAML do workflow não foi validado por parser (não há PyYAML nem parser de YAML no node nesta máquina); o CI valida no PR.
- **Build:** `./gradlew :decoy-app:build` e `./gradlew build` (todos os módulos) verdes; `core-data/schemas` sem diferença.

### Conferência por mutação do BATCH-01 — 2026-12-01

Roteiro em Python no scratchpad: apaga `decoy-app/build/test-results` antes de cada execução, roda `:decoy-app:testNfcOnlyDebugUnitTest` e só conta resultados mais novos que o início da execução; troca exata (o trecho tem de aparecer uma vez), diff mostrado, arquivo restaurado byte a byte no `finally`. Controle sem mutação: 13 testes, nenhuma falha; passo do CI sai 0.

| # | Mutação | Testes rodados | Pega por |
| --- | --- | ---: | --- |
| 1 | `INTERNET` no manifesto `main` | 13 | `MergedManifestTest` › `internet permission is not requested` e `requested permissions are exactly nfc` |
| 2 | applicationId igual nas variantes (sem `applicationIdSuffix ".nfconly"`) | 13 | `NfcOnlyManifestTest` › `application id is decoy nfconly` |
| 3 | Passo "Publica o APK da isca nfcOnly" tirado do `ci.yml` | — | Passo do CI sai 1: "Variante nfcOnly sem passo de artefato" |
| 3b | `productFlavors` sem variante (bloco renomeado) | — | Passo do CI sai 1: "Nenhuma variante encontrada" |
| 4 | `uses-feature` com `required="true"` | 13 | `MergedManifestTest` › `nfc feature is declared and not required` |
| 5 | Tela com `exported="false"` e sem lançador | 13 | `MergedManifestTest` › `launcher activity is decoy activity and exported`; `NfcOnlyManifestTest` › `exported components are only the activity` |
| 6 | Receptor exportado no manifesto | 13 | `MergedManifestTest` › `no receiver and no provider`; `NfcOnlyManifestTest` › `exported components are only the activity` |
| 7 | Rótulo da `nfcOnly` "Tap Guard NFC" | 13 | `NfcOnlyManifestTest` › `label is teste tap guard nfc` |
| 8 | Segunda linha da tela com o título | 13 | `DecoyActivityTest` › `screen shows the variant name equal to the app label` |
| 9 | `READ_SMS` a mais | 13 | `MergedManifestTest` › `requested permissions are exactly nfc` |

Nenhuma sobreviveu; todas foram pegas por asserção (os testes compilaram e rodaram em cada uma), não por erro de compilação. No BATCH-01 só existe a `nfcOnly`, então "applicationId igual nas duas variantes" foi exercida tirando o sufixo; no BATCH-02 o `HceManifestTest` cobre o lado da `hce`. Depois da última, `git status` limpo.

### Sugestões do review aplicadas — 2026-12-01

- **Sugestão 4:** o passo "APK de cada variante da isca publicado" passou a recortar o bloco do passo de cada variante (do `- name:` até o próximo) e exigir nele o `path` do APK e `if-no-files-found: error`. Antes conferia `name` e `path` em qualquer lugar do arquivo, e não olhava o `if-no-files-found`.
- Conferência do passo extraído do `ci.yml` e rodado com o Git Bash, arquivo restaurado byte a byte depois de cada mutação:

| Rodada | Sai | Mensagem |
| --- | ---: | --- |
| Controle | 0 | "OK: artefato publicado para as variantes: nfcOnly" |
| `if-no-files-found: error` tirado do passo da `nfcOnly` (o do `app-debug` continua com ela) | 1 | "Passo da variante nfcOnly sem if-no-files-found: error (publicaria artefato vazio)." |
| `if-no-files-found: warn` no passo da `nfcOnly` | 1 | idem |
| `path` errado no passo da `nfcOnly` | 1 | "Passo da variante nfcOnly sem path: …" |
| Passo da `nfcOnly` com outro `name` | 1 | "Variante nfcOnly sem passo de artefato (name: decoy-nfcOnly-debug)." |
| `productFlavors` sem variante | 1 | "Nenhuma variante encontrada em productFlavors do decoy-app/build.gradle.kts." |
| Controle depois de restaurar | 0 | "OK: artefato publicado para as variantes: nfcOnly" |

- **Sugestões 1 e 3:** o contrato deixou de citar o AC-003 no `MergedManifestTest`; o ADR-024 diz que subir o detekt exige reler o `default-detekt-config.yml` e atualizar o `decoy-app/detekt.yml`.
- **Sugestão 2** (controle positivo da consulta de HCE): fica para o review do BATCH-02, no `HceManifestTest`.

## BATCH-02 — Variante `hce`

### Escopo

applicationId e rótulo da `hce`; a consulta de HCE do ADR-018 achando o serviço; exportados; meta-data do serviço (grupo, categoria e AID); o `DecoyApduService` sem resposta e sem efeito. O `MergedManifestTest` e o `DecoyActivityTest` de `src/test` passam a rodar também na `hce`, sem mudança. A verificação do CI ("APK de cada variante da isca publicado") é conferida rodando o passo extraído do `ci.yml`, agora com as duas variantes.

### Infraestrutura

- A mesma do BATCH-01: Robolectric 4.18 `@Config(sdk = [36])`, JUnit 4, `ApplicationProvider`; para o serviço, `Robolectric.setupService`, `ShadowLog` e o `ShadowLooper` do looper principal. Nenhuma ferramenta nova.
- Pasta `src/testHce` (só roda na `hce`); com ela, o Gradle 9 deixa de ter pasta de teste vazia.
- Valores esperados escritos à mão: `io.github.valossa515.tapguard.decoy.hce`, "Teste Tap Guard HCE", a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE`, `android.permission.BIND_NFC_SERVICE`, o nome do meta-data, a categoria `other`, o AID `F05441504755415244484345`, o PPSE `325041592E5359532E4444463031`, o PSE `315041592E5359532E4444463031` e os comandos APDU em hexadecimal. Nenhum teste lê `R.string` ou `R.xml` como valor esperado: o meta-data é lido do `ServiceInfo` do pacote, como o sistema NFC faz.

### `HceManifestTest` (src/testHce)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | applicationId | `io.github.valossa515.tapguard.decoy.hce` | AC-002 |
| 2 | Rótulo | "Teste Tap Guard HCE" | AC-003 |
| 3 | Consulta do ADR-018 (`HOST_APDU_SERVICE` + `MATCH_DISABLED_COMPONENTS`) | Exatamente o `DecoyApduService` do pacote, com `permission` `BIND_NFC_SERVICE` e exportado. É o controle positivo do cenário 4 do `NfcOnlyManifestTest` (sugestão 2 do review do BATCH-01): a mesma consulta, no mesmo Robolectric, acha o serviço quando ele existe | AC-008 |
| 4 | Componentes exportados | `DecoyActivity` e `DecoyApduService` | AC-006 |
| 5 | Meta-data `android.nfc.cardemulation.host_apdu_service` (lido com `GET_META_DATA` e `loadXmlMetaData`) | Uma só `aid-group`, categoria `other`, com só o AID `F05441504755415244484345` | AC-009 |
| 6 | Todos os AIDs do meta-data (`aid-filter` e `aid-prefix-filter`) | Começam por `F`, número par de dígitos, de 5 a 16 bytes, nenhum é o PPSE nem o PSE | AC-009 |

### `DecoyApduServiceTest` (src/testHce)

Lista de comandos escrita à mão, cada um com `extras` nulo e com um `Bundle` não nulo: SELECT do PPSE, SELECT do AID da isca, SELECT de `A0000000031010` (bandeira), GET PROCESSING OPTIONS, READ RECORD, vetor vazio, vetor de 261 bytes.

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `processCommandApdu` em cada comando | `null` em todos | AC-010 |
| 2 | Entrada depois da chamada | Cada vetor igual à cópia feita antes | AC-010 |
| 3 | Log | `ShadowLog` limpo antes; depois de todos os comandos, de `onDeactivated` com `DEACTIVATION_LINK_LOSS` e `DEACTIVATION_DESELECTED` e de rodar o looper principal, nenhum registro (um `sendResponseApdu` sem sistema NFC só registra erro depois do looper; arquitetura) | AC-011 |
| 4 | Arquivos | Depois dos comandos e de `onDeactivated`: `fileList()`, `databaseList()`, a pasta `shared_prefs` e o `cacheDir` sem nada; nenhuma exceção | AC-011 |

O AC-012 (classe sem campos, sem `Log`, sem `sendResponseApdu`, parâmetros não lidos) é conferido na revisão do diff; os cenários 3 e 4 pegam os efeitos.

### Verificação do CI

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Passo extraído do `ci.yml`, com os passos da `nfcOnly` e da `hce` | Sai 0: "artefato publicado para as variantes: nfcOnly hce" | AC-013 |
| 2 | APK no caminho publicado depois do build | `decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk` existe | AC-013 |

### Conferência por mutação (desfeita sem commit)

Mesmo método do BATCH-01 (seção Mutation Check do tester): rodada de controle sem mutação; uma mutação por vez com troca exata e diff mostrado; arquivo restaurado byte a byte no `finally`; resultados apagados antes de cada execução e só contam os mais novos que o início dela; só conta como pega a falha de asserção, não de compilação. Roda `:decoy-app:testHceDebugUnitTest`. Pedidas pelo usuário:

1. `processCommandApdu` devolvendo `9000`;
2. AID começando por `A0`;
3. categoria `payment`;
4. serviço sem `BIND_NFC_SERVICE`;
5. um `Log.d` com o APDU;
6. passo "Publica o APK da isca hce" tirado do `ci.yml` (roda o passo do CI, não o Gradle).

Acrescentadas, uma por cenário que as pedidas não exercem:

7. `sendResponseApdu(9000)` chamado, devolvendo `null` (o log só aparece depois do looper);
8. o serviço grava uma preferência (`SharedPreferences.commit`);
9. o serviço altera o vetor de entrada;
10. o PPSE acrescentado ao meta-data;
11. serviço com `exported="false"`;
12. `hce` sem o `applicationIdSuffix`;
13. rótulo da `hce` trocado ("Tap Guard HCE").

Cada uma deve ser pega por um cenário acima, sem emenda no contrato; o resultado fica registrado depois da execução.

### Resultados do BATCH-02 — 2026-12-01

- **Testes novos:** 10, todos passaram, nenhum ignorado (também no Windows): 6 no `HceManifestTest` e 4 no `DecoyApduServiceTest`, na variante `hceDebug`. O `MergedManifestTest` (6) e o `DecoyActivityTest` (2) passaram a rodar também na `hce`: 18 testes em `hceDebug` e 13 em `nfcOnlyDebug`.
- **Respostas do Robolectric 4.18 iguais às do clone descartável:** a consulta do ADR-018 acha o serviço no próprio manifesto, com `BIND_NFC_SERVICE` e exportado; o meta-data sai do `ServiceInfo` com `GET_META_DATA` e `loadXmlMetaData`; o erro do `sendResponseApdu` só aparece no `ShadowLog` depois de rodar o looper principal (mutação 7).
- **Verificação do CI:** o passo "APK de cada variante da isca publicado", extraído do `ci.yml` e rodado com o Git Bash, sai 0 ("artefato publicado para as variantes: nfcOnly hce"). O APK existe no caminho publicado depois do build; `aapt2 dump` dele: pacote `io.github.valossa515.tapguard.decoy.hce`, só `android.permission.NFC`, `uses-feature-not-required: android.hardware.nfc`, rótulo "Teste Tap Guard HCE", o serviço com `BIND_NFC_SERVICE`, exportado, e o meta-data com uma `aid-group` `other` e o AID `F05441504755415244484345`. O manifesto do APK da `nfcOnly` continua sem serviço.
- **Build:** `./gradlew build` (todos os módulos) verde; `core-data/schemas` sem diferença. O ktlint pediu duas formatações nos testes novos (`chain-method-continuation`, `when-entry-bracing`), corrigidas antes do commit.
- **Tamanho:** 327 linhas (84 de código e recursos, 243 de testes), contra ~321 estimadas.

### Conferência por mutação do BATCH-02 — 2026-12-01

Roteiro em Python no scratchpad, o mesmo método do BATCH-01: apaga `decoy-app/build/test-results/testHceDebugUnitTest` antes de cada execução, roda `:decoy-app:testHceDebugUnitTest` e só conta resultados mais novos que o início da execução; troca exata (o trecho tem de aparecer uma vez), diff mostrado, arquivo restaurado byte a byte no `finally`. A mutação do CI roda o passo extraído do `ci.yml`. Controle sem mutação: 18 testes, nenhuma falha; passo do CI sai 0.

| # | Mutação | Testes rodados | Pega por |
| --- | --- | ---: | --- |
| 1 | `processCommandApdu` devolvendo `9000` | 18 | `DecoyApduServiceTest` › `returns null for each command with null and non null extras` |
| 2 | AID começando por `A0` (`A054…`) | 18 | `HceManifestTest` › `meta data has one other group with exactly the proprietary aid` e `every aid starts with f has 5 to 16 bytes and is not ppse or pse` |
| 3 | Categoria `payment` | 18 | `HceManifestTest` › `meta data has one other group with exactly the proprietary aid` |
| 4 | Serviço sem `BIND_NFC_SERVICE` | 18 | `HceManifestTest` › `hce query of adr 018 finds exactly the service with bind nfc service` |
| 5 | `Log.d` com o APDU | 18 | `DecoyApduServiceTest` › `nothing is logged after the commands and the main looper idle` |
| 6 | Passo "Publica o APK da isca hce" tirado do `ci.yml` | — | Passo do CI sai 1: "Variante hce sem passo de artefato (name: decoy-hce-debug)" |
| 7 | `sendResponseApdu(9000)` e `null` | 18 | `DecoyApduServiceTest` › `nothing is logged after the commands and the main looper idle` |
| 8 | Preferência gravada (`SharedPreferences.commit`) | 18 | `DecoyApduServiceTest` › `no file database or shared preferences after the commands and deactivation` |
| 9 | Vetor de entrada zerado | 18 | `DecoyApduServiceTest` › `leaves each command unchanged` |
| 10 | PPSE acrescentado ao meta-data | 18 | `HceManifestTest` › `meta data has one other group with exactly the proprietary aid` e `every aid starts with f has 5 to 16 bytes and is not ppse or pse` |
| 11 | Serviço com `exported="false"` | 18 | `HceManifestTest` › `hce query of adr 018 finds exactly the service with bind nfc service` e `exported components are the activity and the service` |
| 12 | `hce` sem `applicationIdSuffix ".hce"` | 18 | `HceManifestTest` › `application id is decoy hce` |
| 13 | Rótulo da `hce` "Tap Guard HCE" | 18 | `HceManifestTest` › `label is teste tap guard hce` |

Nenhuma sobreviveu; todas foram pegas por asserção (os testes compilaram e rodaram em cada uma), não por erro de compilação. Controle depois da última: 18 testes, nenhuma falha; passo do CI sai 0; `git status` limpo. A mutação 4 também mostra o controle positivo pedido na sugestão 2 do review do BATCH-01: a consulta que no `NfcOnlyManifestTest` não acha nada acha o serviço na `hce` e distingue a falta da permissão.
