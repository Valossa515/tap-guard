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

## BATCH-02 — HomeViewModel

### Escopo

`HomeViewModel`: os estados, a varredura ao abrir e pelo botão, as falhas e a nova assinatura da leitura, e a data. Ficam de fora (`excluded`): `HomeUiState` e `HomeSummary` (dados), `ClockModule.provideZoneId` (uma linha) e o grafo do `@HiltViewModel`, que o Dagger valida na compilação.

### Infraestrutura

- JUnit 4. `Dispatchers.setMain(StandardTestDispatcher())` no `@Before` e `resetMain` no `@After`. O `runTest` usa o agendador do `Main`.
- **`ScanDevice` falso:**
  - guarda os gatilhos de cada chamada;
  - fica preso num `CompletableDeferred` até o teste liberar a varredura em andamento;
  - pode lançar uma exceção escolhida;
  - no fim, roda uma ação, que simula a gravação de uma linha nova.
- **`ScanSummaryRepository` falso:**
  - um `MutableStateFlow<Result<ScanSummary?>?>` em que `null` quer dizer "o banco ainda não respondeu";
  - cada `observeLatest()` é uma assinatura nova, que relança a falha da linha atual.

  É o comportamento do Room: a linha incoerente continua a última até outra gravação, e um fluxo que falhou não emite mais.
- **Relógio e fuso:** `Clock.fixed(2026-12-07T15:00Z)` (12:00 em São Paulo) e um `Provider` que devolve um fuso trocável, começando em `America/Sao_Paulo`.
- **Leitura dos estados:** um coletor em `backgroundScope` (`UnconfinedTestDispatcher`) mantém o `WhileSubscribed` ativo, e os estados são lidos em `uiState.value` depois de `runCurrent()`. Sem Turbine, porque o `StateFlow` junta emissões seguidas.
- **Valores escritos à mão:** os `HomeSummary` esperados (nível, contagens, `LastScanLabel` com a hora de São Paulo). Nenhum teste chama `lastScanLabel` nem `worstLevel` para montar o esperado.

### Unitários — `HomeViewModelTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Banco ainda sem resposta | `Loading` | AC-011 |
| 2 | Sem varredura salva; a de abertura grava uma | `Empty(true)` → `Content(h, false)` | AC-012 |
| 3 | Com varredura salva; a de abertura grava outra | `Content(h1, true)` → `Content(h2, false)` | AC-013 |
| 4 | Criação do ViewModel, sem coletor | Uma chamada, `APP_OPEN` | AC-007 |
| 5 | Coletor cancelado e outro assinado depois de 10 s (rotação, volta do segundo plano) | Nenhuma nova varredura | AC-008 |
| 6 | "Verificar agora" depois da abertura | `[APP_OPEN, MANUAL]` | AC-009 |
| 7 | Toque durante a abertura e segundo toque durante a `MANUAL` | `[APP_OPEN, MANUAL]` | AC-010 |
| 8 | Varredura falha com resultado salvo | `Error(h)`: o último resultado continua | AC-015 |
| 9 | Cada tipo esperado: `SecurityException`, `SQLiteException` (filha da `android.database.SQLException`), `IllegalStateException`, `IllegalArgumentException` | `Error(h)` para cada um | AC-015 |
| 10 | Varredura falha sem resultado salvo | `Error(null)` | AC-016 |
| 11 | Leitura falha | `Error(null)`, inclusive durante a varredura | AC-016 |
| 12 | **Leitura falha, depois uma varredura dá certo** (nota do plano) | `Error(null)` → `Content(h2, false)` sem um novo ViewModel | AC-016 |
| 13 | `CancellationException` solta na varredura e na leitura | Nunca `Error`; na varredura, o indicador se apaga (`isScanning = false`, review) | AC-016 |
| 14 | Exceção fora da lista (`UnsupportedOperationException`) | Não vira `Error`; sai como exceção não tratada | AC-016 |
| 15 | Nível e contagens | `HomeSummary(RED, 1, 2, 3, …)` vindo do resumo | AC-003 |
| 16 | Data com relógio e fuso injetados: 01:30Z com agora 15:00Z | `Yesterday("22:30")` em São Paulo | AC-017 |
| 17 | Fuso trocado para UTC entre dois estados | O estado seguinte usa `Today("01:30")` | AC-017 |

### Resultados do BATCH-02 — 2026-12-07

- **`HomeViewModelTest`:** 17 testes; todos passaram, com XML novo (14:32 UTC). Nenhum teste só no CI.
- **`SQLiteException` no JVM puro:** a classe da `android.jar` de teste pode ser construída, então o caso de cada tipo esperado não precisa de Robolectric.
- **Review (2026-12-08):** o caso 13 esperava `Content(h, isScanning = true)` depois do cancelamento, ou seja, o indicador preso. Com o `finally` do `HomeViewModel`, passou a esperar `isScanning = false` e ganhou o nome `cancellation from the scan or the read never becomes an error and turns the indicator off`. Rodada nova: 17 testes, nenhuma falha.
- **Exceção fora da lista:** o `runTest` relança a exceção não tratada do `viewModelScope`, que roda no `Main` de teste. O caso 14 confere isso com `assertThrows` em volta do `runTest` e, dentro dele, que o estado não virou `Error`.

### Conferência por mutação do BATCH-02 (nenhuma commitada)

**Como rodou:** script no scratchpad, fora do repositório, com o mesmo protocolo do BATCH-01. A cada rodada:
- apaga `app/build/test-results/testDebugUnitTest`;
- roda só o `HomeViewModelTest`;
- exige um XML mais novo que o início da rodada (sem ele, a rodada é inválida);
- conta só `failure`/`error`;
- devolve o `HomeViewModel.kt` num `finally`.

**Controle antes, sem mutação:** 17 testes, nenhuma falha. **Depois:** `git status` só com as docs do batch, que estavam sendo escritas.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | **Cancelamento vira erro** (sem `this !is CancellationException`) | Pega | cancelamento nunca vira erro |
| M2 | **Segundo toque chama a varredura** (sem o teste do `Job` ativo) | Pega | toques durante a varredura ignorados |
| M3 | **Erro apaga o resultado salvo** (`Error(previous = null)`) | Pega | falha mantém o resultado; cada tipo esperado |
| M4 | **Observação não volta depois da falha** (sem o `readAttempts.update`) | Pega | leitura falha e a varredura seguinte traz o conteúdo |
| M5 | `.catch` da leitura trata qualquer exceção | Pega | cancelamento (leitura) |
| M6 | `onFailure` da varredura trata qualquer exceção | Pega | exceção fora da lista; cancelamento |
| M7 | `SQLException` fora da lista | Pega | cada tipo esperado |
| M8 | `SecurityException` fora da lista | Pega | cada tipo; falha mantém o resultado |
| M9 | `IllegalStateException` fora da lista | Pega | cada tipo; falha sem resultado salvo |
| M10 | `IllegalArgumentException` fora da lista | Pega | cada tipo; as duas falhas de leitura |
| M11 | Abertura varre como `MANUAL` | Pega | 5 testes de gatilho e de estado |
| M12 | Botão varre como `APP_OPEN` | Pega | botão; toques ignorados |
| M13 | Fuso lido uma vez na criação | Pega | fuso trocado vale no estado seguinte |
| M14 | Relógio ignorado na data (`now = finishedAt`) | Pega | relógio e fuso injetados; fuso trocado |
| M15 | Indicador de varredura nunca ligado | Pega | 5 testes de estado |
| M16 | Nível fixo em verde | Pega | nível e contagens; 3 de estado |
| M17 | Vermelho e amarelo trocados | Pega | nível e contagens; 3 de estado |
| M18 | Falha da leitura vira `Loading` | Pega | as duas falhas de leitura |
| M19 | **Sem a volta no `finally`** (review, rodada à parte com o mesmo protocolo: controle com 17 testes sem falha, depois a mutação) | Pega | cancelamento nunca vira erro e apaga o indicador |

**Nenhuma sobreviveu.** As quatro pedidas pelo usuário são M1 a M4; a M19 veio do review.

**Não mutados, com o motivo:**
- `WhileSubscribed(5_000)`: o tempo só muda quando o fluxo de cima para. O caso 5 cobre o que importa: a varredura não roda de novo ao assinar outra vez.
- O `@OptIn`: não tem efeito em tempo de execução.

## BATCH-03 — Estrutura da T2 (`HomeContent`)

### Escopo

`HomeContent` sem estado (emenda 1.4 do contrato): os quatro estados, a frase de primeira vez, a data, o indicador "Verificando seu aparelho…" com o botão desativado, o erro com e sem o resultado anterior, "Ver apps" só em `Content` e os cliques de navegação.

**Fica para o BATCH-04:** o semáforo e as contagens, que hoje ocupam um espaço reservado que não desenha nada. Nenhum teste do BATCH-03 confere o espaço reservado, a ausência do semáforo ou das contagens, nem o modo escuro, porque o BATCH-04 muda tudo isso.

Ficam de fora (`excluded`): o `HomeNavigation` (dados) e a `HomeScreen` com lambdas, que o `TapGuardNavHostTest` já cobre até o BATCH-05.

### Infraestrutura

- Robolectric `@Config(sdk = [36])` e `createEmptyComposeRule` do `v2`, sem Hilt e sem ViewModel, como o `RiskLevelIndicatorTest`.
- Uma `ComponentActivity` com `TapGuardTheme { HomeContent(...) }`. O estado fica num `mutableStateOf`, para o caso dos quatro estados trocar o estado sem abrir outra Activity.
- Os toques vão para uma lista (`scan`, `card`, `emergency`, `settings`, `seeApps`), e a ordem é conferida.
- **Presença:** `assertExists`, e não `assertIsDisplayed`. A coluna rola, e a tela padrão do Robolectric (470 dp de altura) pode deixar o fim para baixo. Os cliques usam `performScrollTo()` antes de `performClick()`.
- **Progresso:** os nós com `ProgressBarRangeInfo.Indeterminate` são contados.
- **Valores escritos à mão:** os textos exatos da tabela D7 e as horas. Os testes não leem `R.string`.

### Integração (Robolectric Compose) — `HomeContentTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `Loading` | Um progresso; cartão, emergência, configurações e "Verificar agora" ativo; sem primeira vez, erro, "Ver apps" nem "Verificando" | AC-011 |
| 2 | `Empty(false)` | "Ainda não verificamos seu aparelho"; botão ativo; sem progresso, "Verificando" nem "Ver apps" | AC-012 |
| 3 | `Empty(true)` | Primeira vez, "Verificando seu aparelho…" com um progresso, botão desativado | AC-012, AC-020 (indicador com texto) |
| 4 | `Content(h, false)` com `Today("14:32")` | "Última verificação: hoje às 14:32", "Ver apps", botão ativo, sem "Verificando" | AC-013 |
| 5 | `Content(h, true)` | A data anterior continua, "Verificando seu aparelho…", botão desativado, "Ver apps" | AC-013 |
| 6 | Toque no botão desativado | Nenhum toque registrado | AC-010 |
| 7 | `Error(h)` com `Yesterday("09:10")` | Mensagem de erro exata e a data; botão ativo; sem "Ver apps" | AC-015 |
| 8 | `Error(null)` | Mensagem de erro; nenhuma "Última verificação"; botão ativo; sem "Ver apps" | AC-016 |
| 9 | `Yesterday("09:10")` e `OnDate("05/12/2026", "14:32")` | "… ontem às 09:10" e "… em 05/12/2026 às 14:32" | AC-017 |
| 10 | Toque em cada botão de `Content` | `[scan, card, emergency, settings, seeApps]` | AC-018 |
| 11 | Os quatro estados em sequência | Cartão e emergência em todos; "Ver apps" só em `Content` | AC-018 |

### Resultados do BATCH-03 — 2026-12-08

- **`HomeContentTest`:** 11 testes; todos passaram, com XML novo (15:53 UTC). Nenhum teste só no CI.
- **ktlint e detekt discordaram** do corpo de expressão de `assertDoesNotExist` (ktlint quer numa linha só, detekt passa de 120 colunas). As duas funções auxiliares ficaram com corpo em bloco, como o `observeLatest` do BATCH-01.

### Conferência por mutação do BATCH-03 (nenhuma commitada)

**Como rodou:** script no scratchpad, fora do repositório, com o mesmo protocolo dos batches anteriores. A cada rodada:
- apaga `app/build/test-results/testDebugUnitTest`;
- roda só o `HomeContentTest`;
- exige um XML mais novo que o início da rodada (sem ele, a rodada é inválida);
- conta só `failure`/`error`;
- devolve o `HomeScreen.kt` num `finally`.

**Controle antes, sem mutação:** 11 testes, nenhuma falha. **Depois:** `git status` só com este plano, que estava sendo escrito.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | **Botão sempre ativo** (`enabled = true`) | Pega | toque no botão desativado; `Empty(true)`; `Content(true)` |
| M2 | **"Ver apps" em todos os estados** (fora do `when`) | Pega | carregando; quatro estados; primeira vez; erro com e sem anterior |
| M3 | Indicador nunca aparece | Pega | `Empty(true)`; `Content(true)` |
| M4 | Sem a frase de primeira vez | Pega | `Empty(false)`; `Empty(true)` |
| M5 | Erro sem a data anterior | Pega | erro com anterior |
| M6 | Erro com "Ver apps" | Pega | quatro estados; erro com e sem anterior |
| M7 | Hoje e ontem trocados | Pega | conteúdo; `Content(true)`; erro com anterior; datas |
| M8 | Data completa com dia e hora trocados | Pega | datas |
| M9 | Cartão chama a emergência | Pega | cliques |
| M10 | Carregando esconde o cartão | Pega | carregando; quatro estados |
| M11 | Erro sem a mensagem | Pega | erro com e sem anterior |
| M12 | Indicador sem texto | Pega | `Empty(true)`; `Content(true)` |
| M13 | Carregando sem progresso | Pega | carregando |
| M14 | "Ver apps" não chama a navegação | Pega | cliques |

**Nenhuma sobreviveu.** M1 e M2 são as pedidas pelo usuário para este batch. As outras duas pedidas (linha verde com zero e semáforo sem descrição para o leitor de tela) ficam para o BATCH-04, que traz o semáforo e as contagens (emenda 1.4).

**Não mutado, com o motivo:** o espaço reservado do semáforo e das contagens. Ele não desenha nada, e o BATCH-04 o troca; nenhum teste do BATCH-03 o confere, por decisão do usuário.

## BATCH-04 — Semáforo e contagens da T2

### Escopo

O espaço reservado do BATCH-03 vira o semáforo (`RiskLevelIndicator` com `summary.level.toUi()`) e as contagens (`plurals` com `one` e `other`; o vermelho e o amarelo com a frase de zero; a linha verde some no zero). O progresso do `Loading` ganha a descrição "Carregando" para o leitor de tela (nota do usuário depois do review do BATCH-03; emendas 1.5 do contrato e 1.4 do aceite, AC-011).

Os 11 casos do BATCH-03 continuam como estão: o `summary()` deles (amarelo, 0, 1 e 4) passa a desenhar o semáforo e as contagens, e nenhum deles confere a ausência dessas linhas.

Ficam de fora (`excluded`): as cores de cada nível em claro e escuro, que o `RiskLevelIndicatorTest` já confere; aqui o modo escuro é conferido num estado só (resposta 5 do plano).

### Infraestrutura

- A mesma do BATCH-03: Robolectric `@Config(sdk = [36])`, `createEmptyComposeRule` do `v2`, sem Hilt e sem ViewModel, `TapGuardTheme { HomeContent(...) }`.
- **Descrições:** `onNodeWithContentDescription` para o ícone do semáforo ("Nível vermelho", "Nível amarelo") e para o progresso do `Loading` ("Carregando", junto com `ProgressBarRangeInfo.Indeterminate`).
- **Ausência por trecho:** `onNodeWithText(..., substring = true)` para "sem nada suspeito" e "0 app", porque a mutação da linha verde com zero escreveria "0 apps sem nada suspeito".
- **Modo escuro:** `@Config(qualifiers = "+night")` e a cor da frase do semáforo lida no `TextLayoutResult`, comparada com `riskLevelColors(nível, darkTheme = true).content`, como no `RiskLevelIndicatorTest`.
- **Valores escritos à mão:** as frases da §10, as descrições dos ícones e os textos da tabela D7. Os testes não leem `R.string` nem `R.plurals`.

### Unidade (JUnit 4) — `RiskLevelUiTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `toUi()` de cada `RiskLevel` | `GREEN → GREEN`, `YELLOW → YELLOW`, `RED → RED`, e os três níveis do domínio têm par | AC-003 |

### Integração (Robolectric Compose) — `HomeContentTest`, +8 casos

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 12 | `Loading` | Nenhum ícone de nível, nenhuma frase da §10, nenhuma contagem | AC-011 |
| 13 | `Loading` | O progresso indeterminado tem a descrição "Carregando" | AC-011 (emenda 1.4) |
| 14 | `Content` vermelho com 1, 2 e 40 | Ícone "Nível vermelho", "Encontramos um app com perfil de golpe. Veja o que fazer.", "1 app com perfil de golpe", "2 apps merecem atenção", "40 apps sem nada suspeito" | AC-003 |
| 15 | `Content` verde com 0, 0 e 0 | "Nenhum app com perfil de golpe" e "Nenhum app merece atenção"; nada com "sem nada suspeito" nem "0 app" | AC-004 |
| 16 | `Content` vermelho com 1, 1 e 1 | "1 app com perfil de golpe", "1 app merece atenção", "1 app sem nada suspeito" | AC-004 |
| 17 | `Error(previous)` amarelo | Ícone "Nível amarelo", a frase amarela e as contagens anteriores, sem "Ver apps" | AC-015 |
| 18 | `Content(isScanning = true)` amarelo | Ícone descrito "Nível amarelo" e a frase amarela, cada contagem em texto, e "Verificando seu aparelho…" | AC-020 |
| 19 | `Content` vermelho em `+night` | A frase do semáforo com a cor escura do vermelho; as contagens presentes | AC-014 |

### Conferência por mutação planejada (nenhuma commitada)

O mesmo protocolo do BATCH-03, rodando o `HomeContentTest` e o `RiskLevelUiTest`. As quatro pedidas pelo usuário são M1 a M4.

| # | Mutação | Arquivo | Deve cair em |
| --- | --- | --- | --- |
| M1 | **Linha verde com zero aparecendo** (sem o `if (summary.greenCount > 0)`) | `HomeScreen.kt` | 15 |
| M2 | **Semáforo sem descrição para o leitor de tela** (`contentDescription = null` no ícone) | `RiskLevelIndicator.kt` | 14, 17, 18 |
| M3 | **Frase de zero some no vermelho** (`zero = null` no vermelho, que mostra "0 apps com perfil de golpe") | `HomeScreen.kt` | 15, 17, 18 (o `summary()` tem 0 vermelho) |
| M4 | **Frase de zero some no amarelo** (`zero = null` no amarelo, que mostra "0 apps merecem atenção") | `HomeScreen.kt` | 15 |
| M5 | **Carregamento sem descrição** (sem o `Modifier.semantics`) | `HomeScreen.kt` | 13 |
| M6 | Nível fixo em verde no semáforo (`RiskLevelUi.GREEN` no lugar de `toUi()`) | `HomeScreen.kt` | 14, 17, 18, 19 |
| M7 | Vermelho e amarelo trocados no `toUi()` | `RiskLevelUi.kt` | `RiskLevelUiTest`; 14, 17 |
| M8 | Plural sempre `other` (`count = 2`) | `HomeScreen.kt` | 14, 16 |
| M9 | Contagens vermelha e amarela trocadas | `HomeScreen.kt` | 14 |
| M10 | Semáforo sem o modo escuro (`darkTheme = false` no `riskLevelColors`) | `RiskLevelIndicator.kt` | 19 |
| M11 | Erro sem o semáforo anterior (só a data) | `HomeScreen.kt` | 17 |
| M12 | Semáforo também no `Loading` | `HomeScreen.kt` | 12 |

### Resultados do BATCH-04 — 2026-12-10

- **`HomeContentTest`:** 19 testes (11 do BATCH-03 e 8 novos); **`RiskLevelUiTest`:** 1. Todos passaram, com XML novo (14:01 UTC). Nenhum teste só no CI.
- **ktlint e detekt:** o detekt recusou três linhas acima de 120 colunas. As contagens do `summary()` viraram a constante `SUMMARY_COUNTS` do `companion`, e o `forEach` dos ícones ganhou corpo em bloco.

### Conferência por mutação do BATCH-04 (nenhuma commitada)

**Como rodou:** script no scratchpad, fora do repositório, com o mesmo protocolo dos batches anteriores. A cada rodada:
- apaga `app/build/test-results/testDebugUnitTest`;
- roda só o `HomeContentTest` e o `RiskLevelUiTest`;
- exige um XML novo de cada classe, mais novo que o início da rodada (sem eles, a rodada é inválida);
- conta só `failure`/`error`;
- mostra o diff da mutação e devolve o arquivo num `finally`.

**Controle antes, sem mutação:** 20 testes, nenhuma falha. **Depois:** `git status` só com as docs do batch, que estavam sendo escritas.

**Rodada repetida de M7 a M12 (ambiente):**
- Na primeira rodada, de M7 a M12 também falhou o caso 6 do BATCH-03 (toque no botão desativado), que nada tem a ver com essas mutações.
- A causa foi o ambiente, e não o teste: "Unable to load Robolectric native runtime library", com `NoSuchFileException` no `icu` do cache `robolectric-nativeruntime-assets` em `%TEMP%`. A pasta ficou só com o marcador `.complete`, sem o conteúdo, e o Robolectric não extrai de novo quando vê o marcador. Por isso o primeiro teste Robolectric de cada rodada falhava ao carregar a biblioteca nativa.
- A pasta vazia do `icu` foi apagada, e o Robolectric a extraiu de novo. Três rodadas sem mutação deram 19 testes sem falha.
- De M7 a M12 rodaram de novo, com controle (20 testes, nenhuma falha). A tabela traz essa segunda rodada. M1 a M6 são da primeira, antes do problema, e nenhuma delas teve o caso 6 entre as falhas.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | **Linha verde com zero aparecendo** | Pega | zero (15) |
| M2 | **Semáforo sem descrição para o leitor de tela** | Pega | semáforo e contagens (14); erro com o anterior (17); descrição durante a varredura (18) |
| M3 | **Frase de zero some no vermelho** | Pega | zero (15); 17; 18 |
| M4 | **Frase de zero some no amarelo** | Pega | zero (15) |
| M5 | **Carregamento sem descrição** | Pega | progresso descrito (13) |
| M6 | Nível fixo em verde no semáforo | Pega | 14; 17; 18; modo escuro (19) |
| M7 | Vermelho e amarelo trocados no `toUi()` | Pega | `RiskLevelUiTest`; 14; 17; 18; 19 |
| M8 | Plural sempre `other` | Pega | singular (16); 14; 17; 18; 19 |
| M9 | Contagens vermelha e amarela trocadas | Pega | 14; 17; 18; 19 |
| M10 | Semáforo sem o modo escuro | Pega | modo escuro (19) |
| M11 | Erro sem o semáforo anterior | Pega | erro com o anterior (17) |
| M12 | Semáforo também no carregamento | Pega | carregando sem semáforo (12) |

**Nenhuma sobreviveu.** As pedidas pelo usuário são M1 a M5:
- as duas que vieram do BATCH-03: M1 (linha verde com zero) e M2 (semáforo sem descrição);
- a frase de zero sumindo: M3 no vermelho e M4 no amarelo;
- o carregamento sem descrição: M5.

**Não mutado, com o motivo:** as cores de cada nível. O `RiskLevelIndicatorTest` já as confere nos dois modos; a T2 confere o modo escuro num estado só (M10).

## BATCH-05 — Ligação da T2 (`HomeScreen` com estado e navegação)

### Escopo

A `HomeScreen` com estado (`hiltViewModel()` e `collectAsStateWithLifecycle`, chamando o `HomeContent`), o `@AndroidEntryPoint` na `MainActivity`, o parâmetro `homeScreen` do `TapGuardNavHost` (o padrão é o único `hiltViewModel()` do app) e a remoção da `HomeScreen` antiga com os botões duplicados. "Verificar agora" deixa de navegar; a T3 abre por "Ver apps".

Ficam de fora (`excluded`): a `HomeScreen` com estado no Robolectric. Só o instrumentado a cobre, para nenhuma varredura rodar em teste de tela ou de navegação.

### Navegação (Robolectric Compose, sem Hilt) — `TapGuardNavHostTest`

**Infraestrutura:**
- Robolectric `@Config(sdk = [36])` e `createEmptyComposeRule` do `v2`.
- Uma `ComponentActivity` simples, sem `@AndroidEntryPoint`, com `TapGuardTheme { TapGuardNavHost(homeScreen = t2Falsa) }`. Deixa de abrir a `MainActivity`.
- **T2 falsa:** `HomeContent` com um `Content` fixo (amarelo; 0, 1 e 4; "hoje às 14:32"), a navegação recebida do `NavHost` e um `onScanNowClick` que só conta os toques. Sem ViewModel e sem `ScanDevice`. Se o `NavHost` ignorasse o `homeScreen`, o `hiltViewModel()` do padrão quebraria nesta Activity sem Hilt.
- Os cliques da T2 usam `performScrollTo()`, porque a coluna rola. Voltar e fechar continuam conferidos por `activity.isFinishing`.
- Os textos vêm do `getString` da Activity, como antes. O texto da data da T2 falsa é escrito à mão.

| # | Caso | Esperado | Cenário do contrato |
| --- | --- | --- | --- |
| 1 | Abertura | T1 | `existing-edges-still-work` |
| 2 | T1 → "Começar" | T2, e a data da T2 falsa ("Última verificação: hoje às 14:32") | `no-view-model-nor-scan-in-navigation-test` |
| 3 | "Testar meu cartão" | T5 (explicação) | `home-fake-goes-to-card-test-emergency-settings` |
| 4 | "Acho que caí em um golpe" | T7 | `home-fake-goes-to-card-test-emergency-settings` |
| 5 | "Configurações" | T8 com "Histórico de alertas" | `home-fake-goes-to-card-test-emergency-settings` |
| 6 | **"Ver apps"** | **T3** | `see-apps-goes-to-scan-result` |
| 7 | **"Verificar agora"** | Continua na T2, sem a T3; o lambda da T2 falsa contou um toque | `no-view-model-nor-scan-in-navigation-test` |
| 8 | T3 → app provisório | T4 com o pacote provisório | `existing-edges-still-work` |
| 9 | T5 → "Continuar" | T6 | `existing-edges-still-work` |
| 10 | T8 → histórico → alerta | T9 e depois T4 com o pacote provisório | `existing-edges-still-work` |
| 11 | Voltar na T2 | A Activity fecha | `back-on-home-finishes-activity` |
| 12 | T6 → "Voltar ao início" e voltar | A T2 que já estava na pilha; voltar fecha a Activity | `back-on-home-finishes-activity` |

### Instrumentado (Hilt) — `HomeScreenTest`

**Infraestrutura:**
- `app/src/androidTest/.../ui/home`, nomes em camelCase, com o `HiltTestRunner` que já existe.
- `@HiltAndroidTest`, `HiltAndroidRule` (`order = 0`) e `createAndroidComposeRule<MainActivity>()` (`order = 1`), com o `platform(compose-bom)` e o `ui-test-junit4` no `androidTest`.
- Entra sozinho no `connectedDebugAndroidTest` do `ponta-a-ponta.sh`, porque o `notClass` só exclui o `DeviceScanTest`.
- **Espera:** clica em "Começar" e espera até 60 s (`waitUntil`) o "Verificando seu aparelho…" sumir e o "Ver apps" aparecer. O banco pode ter varreduras do `DecoyScanTest`, mas a espera é pela varredura da abertura.
- **Iscas esperadas:** pelo argumento `decoys` (`decoysArgument()` do `DecoyScan.kt`). Sem o argumento, as cinco variantes são esperadas, como no `DecoyScanTest`. Por isso o semáforo nunca pode ser verde: toda isca é pelo menos amarela.

| # | Caso | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `homeShowsContentFromAppOpenScanAndIsNotGreenWithDecoys` | "Última verificação: hoje às" na T2; sem a frase e o ícone verdes; a frase vermelha ou a amarela presente, com uma mensagem que nomeia as iscas esperadas | AC-021 |
| 2 | `seeAppsOpensScanResult` | "Ver apps" leva à T3 ("Resultado") | AC-021 |

### Conferência por mutação planejada (nenhuma commitada)

**Robolectric:** o mesmo protocolo dos batches anteriores, rodando o `TapGuardNavHostTest`.

**Instrumentado:** `bash .github/scripts/ponta-a-ponta.sh rodar nfcOnly HomeScreenTest` no emulador `Medium_Phone_API_37.0`, nunca no A54. A cada rodada:
- apaga `app/build/outputs/androidTest-results/connected`;
- exige um XML mais novo que o início da rodada;
- conta só `failure`/`error`;
- devolve o arquivo num `finally`.

As três pedidas pelo usuário são M1 a M3.

| # | Mutação | Arquivo | Deve cair em |
| --- | --- | --- | --- |
| M1 | **Uma saída da T2 levando à rota errada** (cartão → `EmergencyRoute`) | `TapGuardNavHost.kt` | Robolectric 3 e 9 |
| M2 | **`homeScreen` ignorado pelo `NavHost`** (chama a `HomeScreen` com estado direto) | `TapGuardNavHost.kt` | Robolectric: todos os que passam pela T2 |
| M3 | **Instrumentado aceitando o semáforo verde** (semáforo sempre verde no `HomeContent`) | `HomeScreen.kt` | Instrumentado 1 |
| M4 | "Ver apps" leva às configurações | `TapGuardNavHost.kt` | Robolectric 6 e 8 |
| M5 | Configurações levam à emergência | `TapGuardNavHost.kt` | Robolectric 5 e 10 |
| M6 | A T1 fica na pilha (sem o `popUpTo`) | `TapGuardNavHost.kt` | Robolectric 11 e 12 |
| M7 | `MainActivity` sem `@AndroidEntryPoint` | `MainActivity.kt` | Instrumentado 1 e 2 |

**Não mutado, com o motivo:** o repasse do "Verificar agora" da `HomeScreen` ao `HomeViewModel`. O contrato não tem teste automático do toque com o ViewModel real: o `HomeViewModelTest` cobre o `onScanNowClick()`, o `HomeContentTest` cobre o lambda, e a ligação entre os dois fica na rodada manual do A54 ("Verificar agora" com o app aberto). Uma mutação ali sobreviveria a todos os testes automáticos.

### Resultados do BATCH-05 — 2026-12-10

- **`TapGuardNavHostTest`:** 12 testes, todos passando, sem Hilt e sem a `MainActivity`. Nenhum teste só no CI.
- **`HomeScreenTest`:** 2 testes, os dois passando no emulador `Medium_Phone_API_37.0` (API 37), com a `nfcOnly` instalada (`ponta-a-ponta.sh rodar nfcOnly io.github.valossa515.tapguard.ui.home.HomeScreenTest`). O CI roda o mesmo teste nas APIs 26, 31 e 34, com as cinco iscas.
- **Espresso na API 37:** a primeira rodada falhou nos dois casos com `NoSuchMethodException: android.hardware.input.InputManager.getInstance`. O `ui-test-junit4` traz o `espresso-core` 3.5.0 por transitividade, e ele chama esse método por reflexão; a API 37 não o tem mais. O `espresso-core` 3.7.0 (última estável no Maven do Google, da família do runner 1.7.0) entrou no `androidTest` pela emenda 1.6 do contrato, e a rodada seguinte passou.
- **Nome da classe no script:** o `ponta-a-ponta.sh` põe o pacote `...tapguard.scan` em nome sem ponto. O `HomeScreenTest` fica em `ui.home`, então passa pelo nome completo.

### Conferência por mutação do BATCH-05 (nenhuma commitada)

**Como rodou:** script no scratchpad, fora do repositório.
- Uma rodada de controle de cada conjunto antes das mutações: 12 testes do `TapGuardNavHostTest` e 2 do `HomeScreenTest`, nenhuma falha.
- O Robolectric seguiu o protocolo dos batches anteriores.
- O instrumentado rodou com `INSTALAR=0 … rodar nfcOnly io.github.valossa515.tapguard.ui.home.HomeScreenTest` no emulador, nunca no A54. A cada rodada, apagava os XML de `app/build/outputs/androidTest-results/connected/debug`, exigia um XML mais novo que o início e contava só `failure`/`error`.
- O diff de cada mutação foi mostrado, e o arquivo voltava ao original num `finally`.

**Depois:** `git status` só com as docs do batch, que estavam sendo escritas.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | **Saída da T2 para a rota errada** (cartão → `EmergencyRoute`) | Pega | cartão (3); T5 → T6 (9); T6 volta à T2 (12) |
| M2 | **`homeScreen` ignorado pelo `NavHost`** | Pega | 11 de 12 (só a abertura na T1 passa) |
| M3 | **Instrumentado aceitando o semáforo verde** (semáforo sempre verde) | Pega | instrumentado 1 (`assertDoesNotExist` da frase verde) |
| M4 | "Ver apps" leva às configurações | Pega | "Ver apps" (6); T3 → T4 (8) |
| M5 | Configurações levam à emergência | Pega | configurações (5); T8 → T9 → T4 (10) |
| M6 | A T1 fica na pilha (sem o `popUpTo`) | Pega | voltar na T2 (11); T6 volta à T2 e voltar (12) |
| M7 | `MainActivity` sem `@AndroidEntryPoint` | Pega | instrumentado 1 e 2 |

**Nenhuma sobreviveu.** M1 a M3 são as pedidas pelo usuário.

**M2 e M7 caem por exceção, não por asserção.** O Hilt lança "Given component holder class … does not implement interface dagger.hilt.internal.GeneratedComponentManager" quando o `hiltViewModel()` roda numa Activity sem Hilt. É a falha que esses testes existem para mostrar, e ela acontece na execução, não na compilação.
