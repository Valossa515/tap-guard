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
