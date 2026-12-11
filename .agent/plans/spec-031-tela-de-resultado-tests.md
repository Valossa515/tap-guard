# Test Plan: SPEC-031 — Tela de resultado (T3)

Segue o contrato FT-031 (`test-strategy`). Há uma seção por batch, registrada antes de escrever os testes desse batch.

## BATCH-01 — Ordem no domínio e leitura da última varredura

### Escopo

- `ScanResult` (`core-domain`): a separação pelo nível, a ordem dos alertas e dos verdes, o desempate e a recusa do pacote repetido.
- `ScanResultRepository.observeLatestResult()` pelo `RoomScanRepository` e a consulta `ScanRunDao.observeLatestFinishedWithApps()` (`core-data`).
- A ligação da porta no grafo do `core-data`.

Ficam de fora, como manda o `excluded` do contrato:
- os tipos `ResultApp` e `ScanRunWithApps`;
- a interface `ScanResultRepository`;
- a consulta isolada do DAO, testada pelo repositório.

**Emenda 1.1 do contrato (antes dos testes):** o usuário pediu um teste da T2 e da T3 lendo a mesma varredura. O cenário `result-and-summary-read-the-same-scan-AC-004` entra no `RoomScanRepositoryTest`, que passa a ter 7 cenários. Sem ele, a mutação "a leitura pega outra varredura" seria pega só pelo caso do maior `id`, e não pela comparação com o `ScanSummaryRepository`.

### Infraestrutura

- **`core-domain`:** JUnit 5, sem mocks, como o `ScanSummaryTest`. `aRiskResult` do `testFixtures`.
- **`core-data`:** o próprio `RoomScanRepositoryTest`, com:
  - Robolectric `@Config(sdk = [36])`;
  - Room em memória, `runTest` e JUnit 4;
  - os helpers `scanned` e `report`, que ganham o rótulo e os sinais como parâmetros com valor padrão;
  - a nova emissão coletada como no caso do resumo: `async(Dispatchers.Default)`, com um `CompletableDeferred` que avisa da primeira emissão antes do `save`.
- **Valores escritos à mão:** nomes, pacotes, scores e a mensagem do `require`. Os testes não leem constante de produção.

### Unitários — `ScanResultTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Um vermelho, um amarelo, um verde e um confiável (verde com score 65) | Alertas: o vermelho e o amarelo. Verdes: o confiável e o verde | AC-001 |
| 2 | Lista vazia | Alertas e verdes vazios | AC-001 |
| 3 | Scores 30, 100, 59 e 60, fora de ordem | 100, 60, 59, 30: todo vermelho antes de todo amarelo | AC-002 |
| 4 | Quatro alertas com o mesmo score: "Banco", "Ágil", "agenda" e "Alto" | "agenda", "Ágil", "Alto", "Banco" (caixa e acento ignorados) | AC-002 |
| 5 | Dois alertas com o mesmo score e o mesmo nome, pacotes `com.b` e `com.a` | `com.a` antes de `com.b` | AC-002 |
| 6 | Verdes "Zoom", "Banco", "Ágil" e dois "Mapa" (pacotes `com.z` e `com.m`), com scores diferentes | "Ágil", "Banco", "Mapa" (`com.m`), "Mapa" (`com.z`), "Zoom": em ordem alfabética, não por score | AC-003 |
| 7 | A mesma lista de 7 apps em todas as ordens de uma rotação e invertida | A mesma ordem em todas | AC-002 |
| 8 | Dois apps com o mesmo pacote | `IllegalArgumentException` com "Pacote repetido no resultado da varredura" | AC-002 |

**"Alto" entrou antes dos testes rodarem com mutação:** com o acento decomposto (NFD) e não retirado, "ágil" vira "a" + U+0301 + "gil". O U+0301 vem depois do "g" e do "e", então "agenda" < "Ágil" < "Banco" continuaria certo, e a M3 sobreviveria ao trio. O U+0301 também vem depois do "l": sem a retirada, "Alto" passaria à frente de "Ágil", e o caso falha.

O caso 6 tem um verde de score mais alto com o nome mais para o fim do alfabeto: uma ordem por score nos verdes o poria em primeiro. O caso 4 tem "agenda" depois de "Ágil" se o acento ficar, e "Banco" antes de "agenda" se a caixa contar.

### Integração — `RoomScanRepositoryTest` (cenários novos)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Sem varredura | `null` | AC-004 |
| 2 | Uma varredura com um vermelho (S1, S2, S3), um amarelo e um verde, com rótulos próprios | `ScanResult` com o pacote, o nome, o score, o nível e os sinais da máscara, na ordem do domínio | AC-004 |
| 3 | Uma varredura sem apps | `ScanResult` vazio, e não `null` | AC-004 |
| 4 | Duas gravações (a segunda com o relógio mais cedo) e depois uma linha sem `finishedAt` inserida pelo DAO | Os apps da segunda gravação | AC-004 |
| 5 | **A T2 e a T3 na mesma varredura:** a primeira com um vermelho e a segunda com dois amarelos e o relógio mais cedo, e uma linha sem fim por cima | O resumo (`observeLatest`) e o resultado contam o mesmo: 0 vermelho, 2 amarelos e 0 verde nos dois; os apps são os da segunda gravação | AC-004 |
| 6 | Coleta antes do `save` | `[null, resultado]` | AC-004 |
| 7 | Um `app_snapshot` com nível `"PURPLE"`; outro com a máscara `1 shl 9` | O fluxo falha com `IllegalArgumentException` nos dois | AC-005 |

### Grafo — `DataModuleTest`

`ScanResultRepository` injetado e ligado ao `RoomScanRepository` (AC-004).

### Conferência por mutação planejada (nenhuma commitada)

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | Alertas em score crescente (`compareBy` no lugar de `compareByDescending`) | `ScanResultTest` 3, 7; repositório 2 |
| M2 | Desempate sem o pacote | `ScanResultTest` 5, 6, 7 (com o `sortedWith` estável, a ordem passa a depender da entrada) |
| M3 | Normalização sem tirar o acento (NFD sem o `replace` das marcas) | `ScanResultTest` 4 ("Alto") |
| M3b | Sem normalização nenhuma (só o `lowercase()`) | `ScanResultTest` 4, 6, 7 |
| M4 | Nome sem o `lowercase()` | `ScanResultTest` 4 |
| M5 | Verdes misturados com os alertas: a separação pelo vermelho (o amarelo cai nos verdes) | `ScanResultTest` 1; repositório 2 |
| M6 | Verdes misturados com os alertas: os alertas com todos os apps | `ScanResultTest` 1; repositório 2 |
| M7 | Verdes ordenados como os alertas (por score) | `ScanResultTest` 6 |
| M8 | Sem o `require` do pacote repetido | `ScanResultTest` 8 |
| M9 | A leitura pega outra varredura que não a da T2: `ORDER BY id ASC` | repositório 4, 5 |
| M10 | A leitura pega outra varredura que não a da T2: `ORDER BY startedAt DESC` | repositório 4, 5 |
| M11 | A leitura conta a linha sem fim (sem o `WHERE finishedAt IS NOT NULL`) | repositório 4, 5 |
| M12 | Nível desconhecido vira verde (`runCatching { valueOf }.getOrDefault(GREEN)`) | repositório 7 |
| M13 | Varredura sem apps vira `null` (`takeIf { it.apps.isNotEmpty() }`) | repositório 3 |

**Não mutado, com o motivo:** o `@Binds`. Sem ele, o Dagger não compila o grafo do `DataModuleTest`, e uma falha de compilação não conta como mutação pega. O `DataModuleTest` prova a ligação.

### Resultados do BATCH-01 — 2026-12-11

- **`ScanResultTest`:** 8. **`RoomScanRepositoryTest`:** 21 (14 antigos + 7 novos). **`DataModuleTest`:** 6 (5 + 1).
- Todos passaram, com XML novo (16:08 UTC).
- **Só no CI:** nenhum; todos rodam no Windows.

### Conferência por mutação do BATCH-01 (nenhuma commitada)

**Como rodou:**
- Script no scratchpad, fora do repositório: `spec031_b01_mutations.py`.
- Para cada mutação:
  - uma troca exata, que precisa aparecer uma vez só no arquivo;
  - o diff mostrado;
  - a pasta de resultados do módulo apagada;
  - só a classe do teste rodada;
  - um XML mais novo que o início da rodada exigido (sem ele, a rodada é inválida, e uma falha de compilação não conta);
  - `failure`/`error` contados por caso;
  - o arquivo devolvido byte a byte num `finally`.
- **Controle antes, sem mutação:** 8 e 21 testes, sem falha.
- **Depois:** `git status` só com as docs do batch.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | Alertas em score crescente | Pega | score decrescente; separação pelo nível; entrada embaralhada; repositório: mapeamento na ordem do domínio |
| M2 | Desempate sem o pacote | Pega | mesmo score e nome pelo pacote; verdes por nome e pacote; entrada embaralhada |
| M3 | NFD sem tirar as marcas | Pega | caixa e acento ("Alto" antes de "Ágil") |
| M3b | Sem normalização (só `lowercase()`) | Pega | caixa e acento; verdes; entrada embaralhada |
| M4 | Sem o `lowercase()` | Pega | caixa e acento ("Banco" antes de "agenda") |
| M5 | Separação pelo vermelho (o amarelo cai nos verdes) | Pega | 5 do domínio; repositório: mapeamento, maior `id`, a T2 e a T3 na mesma varredura |
| M6 | Os alertas com todos os apps | Pega | separação pelo nível; entrada embaralhada; repositório: mapeamento |
| M7 | Verdes por score | Pega | verdes em ordem alfabética, não por score |
| M8 | Sem o `require` do pacote repetido | Pega | pacote repetido recusado |
| M9 | `ORDER BY id ASC` | Pega | maior `id`; a T2 e a T3 na mesma varredura |
| M10 | `ORDER BY startedAt DESC` | Pega | maior `id`; a T2 e a T3 na mesma varredura |
| M11 | Sem `WHERE finishedAt IS NOT NULL` | Pega | maior `id`; a T2 e a T3 na mesma varredura |
| M12 | Nível desconhecido vira verde | Pega | linha incoerente falha no fluxo |
| M13 | Varredura sem apps vira `null` | Pega | varredura sem apps vazia e não `null` |

**Nenhuma sobreviveu.**
- M3 só caiu por "Alto", acrescentado antes desta rodada (nota no caso 4).
- As três mutações da consulta (M9 a M11) caem também no caso da T2 com a T3, que compara a leitura com o `observeLatest`.

**Não mutado, com o motivo:**
- O `@Binds`: sem ele, o grafo não compila.
- A nova emissão depois de um `save`: depende do rastreamento de tabelas do Room, não de uma linha da spec. O caso fica como prova de comportamento, como na SPEC-030.
