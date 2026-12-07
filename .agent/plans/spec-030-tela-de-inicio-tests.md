# Test Plan: SPEC-030 — Tela de início (T2)

Segue o contrato FT-030 v1.0 (`test-strategy`). Há uma seção por batch, registrada antes de escrever os testes desse batch.

## BATCH-01 — Resumo da varredura, leitura observada e data

### Escopo

- `ScanSummary` (`core-domain`): o pior nível e as contagens negativas.
- `ScanSummaryRepository.observeLatest()` pelo `RoomScanRepository` e a consulta `ScanRunDao.observeLatestFinished()` (`core-data`).
- A ligação da porta no grafo do `core-data`.
- `lastScanLabel` (`app`).

Ficam de fora, como manda o `excluded` do contrato:
- a interface `ScanSummaryRepository`;
- os tipos de `LastScanLabel`;
- a consulta isolada do DAO, testada pelo repositório.

### Infraestrutura

- **`core-domain`:** JUnit 5, sem mocks, como o `ScanReportTest`.
- **`core-data`:**
  - Robolectric `@Config(sdk = [36])`, Room em memória com `allowMainThreadQueries`, `runTest` e JUnit 4, no próprio `RoomScanRepositoryTest`;
  - `anInstalledApp` e `aRiskResult` do `testFixtures`;
  - a nova emissão é coletada em `async(Dispatchers.Default)`, com um `CompletableDeferred` que avisa da primeira emissão antes do `save`, para não haver corrida entre assinar e gravar.
- **`app`:** JUnit 4 puro, sem Robolectric. O fuso fixo é `America/Sao_Paulo` (UTC−3, sem horário de verão desde 2019), e os instantes são escritos à mão em UTC.
- **Valores escritos à mão:** contagens, datas, horas e a mensagem do `require`. Os testes não leem constante de produção.

### Unitários — `ScanSummaryTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Campos | Lidos de volta | AC-001 |
| 2 | Só verdes | `GREEN` | AC-001 |
| 3 | Um amarelo, sem vermelho | `YELLOW` | AC-001 |
| 4 | Um vermelho e dois amarelos | `RED` | AC-001 |
| 5 | Um vermelho, sem amarelo | `RED` | AC-001 |
| 6 | Zero apps | `GREEN` | AC-001 |
| 7 | Uma contagem negativa em cada campo | `IllegalArgumentException` com "Contagem negativa no resumo da varredura" | AC-002 |

Um app de cada nível ("um" e não "vários") faz um limiar errado (`> 1`) falhar.

### Integração — `RoomScanRepositoryTest` (cenários novos)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Sem varredura | `null` | AC-005 |
| 2 | Confiável verde com score 65, um verde, um vermelho, três amarelos | `ScanSummary(fim, 2, 3, 1)` (amarelo ≠ vermelho, para pegar troca) | AC-005 |
| 3 | Duas gravações; a segunda com relógio mais cedo | Vem a segunda (maior `id`) | AC-005 |
| 4 | Uma gravada e depois uma linha sem `finishedAt` inserida pelo DAO | Vem a gravada | AC-005 |
| 5 | Coleta antes do `save` | `[null, resumo]` | AC-005 |
| 6 | 11 gravações | O fim da 11ª | AC-005 |
| 7 | Linha com `totalApps` 1 e `redCount` 2, incluída no review (emenda 1.1 do contrato) | O fluxo falha com `IllegalArgumentException`, como o KDoc promete e o ViewModel do BATCH-02 espera | AC-005 |

### Grafo — `DataModuleTest`

`ScanSummaryRepository` injetado e ligado ao `RoomScanRepository` (AC-005).

### Unitários — `LastScanLabelTest` (horários em UTC, fuso de São Paulo)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | 15:32Z com agora 17:00Z | `Today("12:32")` | AC-017 |
| 2 | Dia anterior, 12:10Z | `Yesterday("09:10")` | AC-017 |
| 3 | Dois dias antes, 17:32Z | `OnDate("05/12/2026", "14:32")` | AC-017 |
| 4 | Mais tarde no mesmo dia (20:00Z) | `Today("17:00")` | AC-017 |
| 5 | Dia futuro | `OnDate("08/12/2026", "10:00")` | AC-017 |
| 6 | **01:30Z de hoje** com agora 12:00Z | `Yesterday("22:30")`: ainda ontem em São Paulo | AC-017 |
| 7 | 15:00Z com agora 01:30Z do dia seguinte | `Today("12:00")`: em UTC já seria ontem | AC-017 |
| 8 | 24 h com zero à esquerda | `21:05` e `07:04` | AC-017 |

### Resultados do BATCH-01 — 2026-12-07

- **`ScanSummaryTest`:** 7 testes; **`RoomScanRepositoryTest`:** 14 (7 antigos + 7 novos; o 7º veio do review, com XML novo às 13:46 UTC); **`DataModuleTest`:** 5 (4 + 1); **`LastScanLabelTest`:** 8. Todos passaram, com XML novo (13:38 UTC).
- **Só no CI:** nenhum. Todos rodam no Windows.

### Conferência por mutação do BATCH-01 (nenhuma commitada)

**Como rodou:**
- Script no scratchpad, fora do repositório: `run_mutations.py`.
- Para cada rodada:
  - apaga a pasta de resultados do módulo;
  - roda só a classe do teste;
  - exige um XML mais novo que o início da rodada (sem ele, a rodada é inválida, e uma falha de compilação não conta);
  - conta `failure`/`error` por caso;
  - devolve o arquivo num `finally`.
- **Controle antes, sem mutação:** 7, 13 e 8 testes, sem falha.
- **Depois:** `git status` só com as docs do batch, que estavam sendo escritas.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | `worstLevel` testa o amarelo antes do vermelho | Pega | um vermelho com amarelos |
| M2 | `redCount > 1` | Pega | os dois casos com um vermelho |
| M3 | `yellowCount > 1` | Pega | um amarelo sem vermelho |
| M4 | `require` sem o vermelho | Pega | contagem negativa em cada campo |
| M5 | Verde = `totalApps - redCount` | Pega | contagens com app confiável |
| M6 | Amarelo e vermelho trocados no resumo | Pega | contagens; nova emissão |
| M7 | Última por `startedAt` | Pega | maior `id` com relógio mais cedo |
| M8 | Sem `WHERE finishedAt IS NOT NULL` | Pega | linha sem fim não conta |
| M9 | Hora da varredura em UTC | Pega | os 8 casos |
| M10 | "Hoje" calculado em UTC | Pega | hoje quando UTC já é amanhã; 24 h |
| M11 | Ontem vira anteontem | Pega | ontem; 01:30 UTC; dois dias antes |
| M12 | Hora de 12 h (`hh`) | Pega | 24 h; 01:30 UTC; mais tarde no dia; dois dias antes |
| M13 | Mais tarde no mesmo dia vira data completa | Pega | mais tarde no mesmo dia |

| M14 | Verde = `maxOf(0, ...)`: engole a incoerência (review, rodada à parte com o mesmo protocolo) | Pega | linha incoerente falha no fluxo |

**Nenhuma sobreviveu.** O caso das 01:30 UTC pega a hora no fuso (M9) e o "ontem" (M11). O "hoje" em UTC (M10) é pego pelo caso inverso (agora 01:30Z do dia seguinte), porque às 01:30 UTC o dia de hoje é o mesmo nos dois fusos.

**Não mutado, com o motivo:** a nova emissão depois de um `save` depende do rastreamento de tabelas do Room, não de uma regra do código da spec. Tirar o `Flow` exigiria trocar a implementação inteira, e não uma linha. O caso fica como prova de comportamento.
