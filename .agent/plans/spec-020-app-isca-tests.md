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
