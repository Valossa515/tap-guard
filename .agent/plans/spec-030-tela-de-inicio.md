# Plan: SPEC-030 — Tela de início (T2)

> **Status: concluída em 2026-12-10** (BATCH-05, branch `spec-030-tela-de-inicio-batch-05`). Aprovada pelo usuário em 2026-12-07, com o esclarecimento da `android.database.SQLException`.
> [Issue #18](https://github.com/Valossa515/tap-guard/issues/18) · RF-104, RF-109 (e RF-401: emergência sempre visível) · linha T2 e "estados obrigatórios" da §10 · Etapa 3, primeira spec.
> A #18 foi movida com `gh project item-edit` de "Pronta" para **"Em andamento"** no [Project 2](https://github.com/users/Valossa515/projects/2) antes deste plano. Uma nova consulta devolveu "Em andamento". Branch `spec-030-tela-de-inicio` recriada a partir da `main` atualizada (`3e36a82`).
> FT-030 **v1.1**, `interface: ui`, **`feature.estimate-lines: 1500`** (era 1550), **quatro batches** (~390, ~440, ~480 e ~190). **Emenda 1.2 da spec (2026-12-08): cinco batches, ~1.670** (seção Batches). Depende da SPEC-003 (#4) e da SPEC-018 (#14), as duas fechadas.
> Decisões técnicas: `spec-030-tela-de-inicio-architecture.md`. Contrato: `.agent/specs/contracts/spec-030-tela-de-inicio.contract.toon`.

## Decisões do usuário (2026-12-07, revisão do plano)

1. **Leitura como fluxo observado: sim.** A SPEC-051 (vigia) e a SPEC-033 (apps confiáveis) vão mudar o resultado com a T2 aberta. **O `core-domain` continua sem dependências.**
   - A porta de observação fica separada do `ScanRepository`, num módulo onde o `Flow` já é permitido.
   - O `ScanSummary`, puro e com a regra do pior nível, fica no `core-domain`.
   - Lugar escolhido pelo architect: `core-data` (resposta 0 abaixo).
2. **T2 → T3:** botão "Ver apps", **só no estado de conteúdo**. O semáforo não é clicável. Num `Error`, mesmo com o resultado anterior na tela, "Ver apps" não aparece.
3. **Contagens:**
   - A linha verde some quando o número é zero.
   - Amarelo e vermelho com zero mostram a frase de zero: "Nenhum app com perfil de golpe" e "Nenhum app merece atenção".
   - O zero é uma string à parte, porque o pt-BR não usa a categoria `zero` do `plurals`.

## Revisão do architect (respostas, com o motivo)

**0. Onde mora a porta de observação.** Hoje, as corrotinas já são dependência destes módulos:

| Módulo | Corrotinas hoje |
| --- | --- |
| `core-domain` | Nenhuma |
| `core-nfc` | Nenhuma |
| `core-detection` | `api(kotlinx-coroutines-core)` |
| `core-data` | Transitivas pelo `room-runtime`; o `ScanRunDao.observeAll()` já devolve `Flow` |
| `app` | Pelo `api` do `core-detection` |

**Escolha: a interface `ScanSummaryRepository` (`fun observeLatest(): Flow<ScanSummary?>`) fica no `core-data`, pacote `repository`.** O `RoomScanRepository` a implementa ao lado do `ScanRepository`, e o `RepositoryModule` faz o `@Binds`.

Por que não o `core-detection`:
- O `core-data` não depende do `core-detection`. Com a porta lá, o módulo do Room teria de depender do módulo que vai virar SDK, ou o `app` precisaria de um adaptador só para repassar a chamada.
- O SDK (ADR-016) não precisa de leitura do histórico do app.

Como a interface pública do `core-data` passa a expor `Flow` e `ScanSummary`, o `core-data` declara `api(project(":core-domain"))` e `api(libs.kotlinx.coroutines.core)`, pela regra "`api` ou `implementation`" da skill Android. O Room e o DataStore continuam `implementation`.

**1. Erro sem `@Suppress`: resultado selado, com tipos específicos e o cancelamento relançado.**
- **Resultado selado:** a varredura do ViewModel devolve um `ScanOutcome` privado (`Finished` ou `Failed`). A conversão usa `runCatching { scanDevice(trigger) }`, e o `getOrElse` só vira `Failed` quando `isExpectedFailure()` é verdadeiro; qualquer outra exceção é relançada.
- **Os tipos aceitos** são a superfície de falha conhecida do `DefaultScanDevice` e do Room:
  - `SecurityException`: inventário sem a permissão `NFC`, ADR-021;
  - `android.database.SQLException`: Room, inclusive disco cheio;
  - `IllegalStateException`: banco fechado;
  - `IllegalArgumentException`: invariantes do `ScanReport`, do `RiskResult` e do `ScanSummary`.
- **Esclarecimento aprovado pelo usuário em 2026-12-07:** a `SQLException` da lista é `android.database.SQLException`, mãe de `android.database.sqlite.SQLiteException`, que o Room lança (a classe `SQLiteException` estende `android.database.SQLException`, que estende `RuntimeException`). Não é `java.sql.SQLException`, que é uma exceção verificada do JDBC que o Room não lança.

  Onde fica cada captura:

  | Módulo | Captura |
  | --- | --- |
  | `core-domain` | Nenhuma: o `ScanSummary` só lança `IllegalArgumentException` |
  | `core-detection` | Nenhuma: o `DefaultScanDevice` não tem `try` nem `android.*` (ADR-023) |
  | `core-data` | Nenhuma: o erro do Room e o `IllegalArgumentException` de uma linha incoerente saem pelo `Flow` do `ScanSummaryRepository` e pelo `save` |
  | `app` | **As duas capturas, e só ali:** o `runCatching` da varredura e o `.catch` da leitura no `HomeViewModel`, com o predicado `isExpectedFailure()`. É o único módulo que importa `android.database.SQLException` para isso |
- **O cancelamento é sempre relançado:** `isExpectedFailure()` testa `CancellationException` primeiro e devolve falso. Isso é obrigatório, porque `kotlinx.coroutines.CancellationException` estende `IllegalStateException`: sem o teste, um cancelamento viraria erro.
- **A leitura do banco usa o mesmo predicado** no operador `.catch` do fluxo. Uma regra só serve para os dois caminhos.
- **Por que não blocos `catch` comuns:** o detekt 1.23.8 tem ativas `TooGenericExceptionCaught`, `InstanceOfCheckForException` (um `is` dentro de `catch`) e `RethrowCaughtException` (`catch (e: CancellationException) { throw e }`). Os blocos `catch` exigiriam quatro cópias e uma dessas formas.
- **Por que não o nome `expected`:** a regex padrão `allowedExceptionNameRegex` deixa passar `catch (expected: RuntimeException)`, mas isso pegaria tudo, que é o que o usuário quer evitar.
- **Exceção fora da lista:** não é capturada e derruba o app. É um defeito que tem de aparecer, não ficar escondido numa mensagem.

**2. Fuso.**
- O `ClockModule` ganha `@Provides fun provideZoneId(): ZoneId = ZoneId.systemDefault()`, sem escopo.
- O ViewModel recebe `javax.inject.Provider<ZoneId>` e chama `get()` **cada vez que monta a data**, isto é, a cada novo estado.
- **Fuso trocado com o app aberto:** o Android atualiza o fuso padrão do processo (`TimeZone.setDefault(null)` no `ActivityThread`), e a data passa a usar o novo fuso na próxima mudança de estado: fim de varredura, emissão do banco ou toque.
- O que **não** acontece: a data não se refaz sozinha no instante da troca, assim como não se refaz na virada da meia-noite. Ouvir `ACTION_TIMEZONE_CHANGED` é custo sem pedido na especificação.
- Os testes usam `Clock.fixed` e `Provider { ZoneId.of("America/Sao_Paulo") }` (UTC−3). Um caso com 01:30 UTC prova que "ontem" é calculado no fuso injetado, e outro troca o fuso do `Provider` entre dois estados.
- **Recusado:** um `ZoneId` injetado direto no construtor, porque ficaria parado no valor da criação do ViewModel.

**3. Bibliotecas.** As versões foram conferidas no Maven do Google em 2026-12-07.

| Dependência | Versão | Por quê |
| --- | --- | --- |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.11.1 (`lifecycle`) | Última estável (a 2.12 está em alpha). Exige compileSdk 37, que o projeto já tem (ADR-013) |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.1 (`lifecycle`) | `collectAsStateWithLifecycle` |
| `androidx.hilt:hilt-lifecycle-viewmodel-compose` | 1.4.0 (`hiltAndroidx`) | **No lugar do `hilt-navigation-compose`:** desde a 1.3.0, o `hiltViewModel()` do `hilt-navigation-compose` é `@Deprecated("Moved to package: androidx.hilt.lifecycle.viewmodel.compose")` (conferido na fonte da 1.4.0), e o 1.4.0 só repassa a chamada para este artefato. Com o `navigation-compose` 2.10.2, cada entrada da pilha já é o dono do ViewModel, então o escopo é o mesmo |
| Turbine | **Não entra** | O `StateFlow` junta emissões seguidas (conflação), então conferir a sequência exata de estados ficaria frágil. Os testes leem `uiState.value` em pontos controlados: o `ScanDevice` falso fica preso num `CompletableDeferred`, e um coletor em `backgroundScope` mantém o `WhileSubscribed` ativo. Nenhuma dependência de teste nova |

No `androidTest` entram `platform(compose-bom)` e `ui-test-junit4` (já no catálogo), para o teste instrumentado da T2.

**4. Hilt nos testes.**
- **`HomeContent` sem estado:** recebe o `HomeUiState`, o `onScanNowClick` e um `HomeNavigation` com os quatro lambdas de saída. É testado no Robolectric com `createEmptyComposeRule` do `v2`, **sem Hilt e sem ViewModel**.
- **`HomeViewModel`:** testado sozinho em JUnit 4, com falsos escritos à mão.
- **Nenhum teste de navegação precisa do Hilt:**
  - O `TapGuardNavHost` ganha o parâmetro `homeScreen: @Composable (HomeNavigation) -> Unit`. O valor padrão é a `HomeScreen` com estado (`hiltViewModel()` + `collectAsStateWithLifecycle`).
  - O `TapGuardNavHostTest` deixa de abrir a `MainActivity`. Ele abre uma `ComponentActivity` simples com `TapGuardNavHost(homeScreen = { HomeContent(conteudoFixo, {}, it) })`.
  - Assim as arestas são as mesmas, nenhuma varredura roda e não há grafo.
  - Voltar e fechar continua conferido por `activity.isFinishing`.
- **Hilt só no instrumentado:** o teste com Hilt é o instrumentado, com o `HiltTestRunner` que já existe. `@HiltAndroidTest`, `HiltAndroidRule` (`order = 0`) e `createAndroidComposeRule<MainActivity>()` (`order = 1`). Ele confere a `HomeScreen` com estado e a ligação `hiltViewModel()` na `MainActivity`.
- **Bindings do ViewModel sem teste de grafo:** o Dagger valida o grafo do `@HiltViewModel` na compilação. Uma ligação faltando derruba o build, então não precisa de um teste de grafo no Robolectric.

**5. Tamanho.** Cortes feitos:
- sem teste de DAO separado: a consulta é testada pelo repositório, com Room em memória;
- sem Turbine;
- o modo escuro conferido num estado só (as cores já estão no `RiskLevelIndicatorTest`);
- o `DefaultScanDeviceTest` não muda (porta separada);
- o teste de navegação fica menor sem Hilt.

Resultado: **~1.500** (era 1.550), com a margem de 25% dos testes mantida.

**O BATCH-04 não cabe no BATCH-03:** ~480 + ~190 = ~670. Mesmo sem o teste instrumentado (cerca de 95 com margem), daria ~575. Ficam quatro batches. A tabela por arquivo está no documento de arquitetura.

**Conferências pedidas:**
- **A varredura da criação do ViewModel não roda em teste de tela:**
  - o `HomeContent` não tem parâmetro de ViewModel;
  - o `TapGuardNavHostTest` usa o `homeScreen` falso;
  - nenhum teste do Robolectric abre a `MainActivity` (o `MergedManifestTest` só lê o manifesto).

  O `hiltViewModel()` aparece em um lugar só: o valor padrão do `homeScreen`. A revisão confere isso com um `grep`.
- **Botão desativado e ViewModel ignorando, os dois testados:**
  - `HomeViewModelTest`: com o `ScanDevice` preso, dois toques em `onScanNowClick()` (um deles durante a varredura de abertura) mantêm o `ScanDevice` com uma chamada só;
  - `HomeContentTest`: com `isScanning = true`, "Verificar agora" está desativado (`assertIsNotEnabled`), e `performClick` não chama o lambda.
- **Instrumentado na API 26:**
  - Compose (mínimo 23), `java.time` (26) e `collectAsStateWithLifecycle` funcionam na 26. O teste não usa `UiAutomation`, `pm` nem mudança de estado do aparelho.
  - A espera é `waitUntil(timeoutMillis = 60_000)` até o indicador sumir e "Ver apps" aparecer. A varredura a frio no A54 levou 1,1 s, e a margem cobre o emulador lento do CI sem acelerar nada.
  - O indicador de progresso indeterminado não trava o `waitForIdle`: a regra de teste do Compose não roda animações infinitas.
  - O teste entra sozinho no `connectedDebugAndroidTest` do `ponta-a-ponta.sh`; o `notClass` só exclui o `DeviceScanTest`.
  - O banco pode ter varreduras do `DecoyScanTest`: o teste espera a varredura dele terminar antes de conferir.

## Resumo

A T2 deixa de ser vazia. Ela passa a mostrar o semáforo do aparelho: o pior nível da última varredura salva, com cor, ícone e a frase exata da §10, e quantos apps há em cada nível (RF-104). Mostra também a data da última verificação e o botão "Verificar agora". A varredura roda ao abrir o app e pelo botão (RF-109). A tela tem os quatro estados: carregando, vazio ("Ainda não verificamos seu aparelho"), conteúdo e erro. "Testar meu cartão" e "Acho que caí em um golpe" continuam só navegando para a T5 e a T7 e aparecem nos quatro estados (RF-401). "Ver apps" leva à T3, ainda vazia.

## Decisões de comportamento (D1 a D11, revisadas)

| # | Decisão | Motivo (detalhe no documento de arquitetura) |
| --- | --- | --- |
| D1 | `HomeViewModel` (`@HiltViewModel`) com `StateFlow<HomeUiState>`, onde `HomeUiState` é `Loading`, `Empty(isScanning)`, `Content(summary, isScanning)` ou `Error(previous)`. O pior nível vem do `ScanSummary` (`core-domain`). A tela só mapeia `RiskLevel` → `RiskLevelUi` e reusa o `RiskLevelIndicator` | Skill Android (um ViewModel por tela, um `StateFlow`); a regra de nível fica no domínio |
| D2 | `ScanSummaryRepository.observeLatest()` no `core-data`. A consulta pega a última varredura terminada, pelo maior `id` (`WHERE finishedAt IS NOT NULL ORDER BY id DESC LIMIT 1`). Verde = `totalApps − redCount − yellowCount` | Decisão do usuário 1 e resposta 0; ADR-023 (pelo `id`). Uma linha sem fim não é uma verificação feita |
| D3 | `APP_OPEN` uma vez, na criação do ViewModel. Não varre na rotação, na volta do segundo plano nem ao voltar de outra tela. Varre ao reabrir depois de fechar ou de o processo morrer. Uma varredura por vez: o `Job` ativo faz o toque ser ignorado, e o botão fica desativado | É o ciclo de vida do ViewModel; um limite por idade da varredura é coisa da vigia |
| D4 | Durante a varredura: com uma salva, `Content` mais o indicador; sem nenhuma, `Empty` com a mensagem de primeira vez mais o indicador. `Loading` só na primeira leitura do banco | Mostra na hora o que já se sabe (RNF-03), e a frase da §10 aparece de fato |
| D5 | Erro: "Não conseguimos verificar seu aparelho agora. Tente de novo." Na falha da varredura, mantém o último resultado. Na falha da leitura, `Error(null)`, e a leitura volta a ser observada no fim de cada varredura (emenda 1.2). Cancelamento nunca vira erro. Sem log | Resposta 1; o `DefaultScanDevice` não grava nada quando falha (ADR-023) |
| D6 | Data: "Última verificação: hoje às 14:32", "ontem às 09:10" ou "em 05/12/2026 às 14:32", com 24 h, `Clock` injetado e `Provider<ZoneId>` lido a cada estado. Data no futuro: no mesmo dia, "hoje"; em outro dia, a data completa | Resposta 2 |
| D7 | Textos novos em `strings.xml` (tabela abaixo) | Decisão do usuário 3 |
| D8 | "Ver apps" só em `Content`, e o semáforo não é clicável. "Verificar agora" só varre. "Configurações" (provisório) continua | Decisão do usuário 2 |
| D9 | Navegação testada sem Hilt, pelo parâmetro `homeScreen` do `TapGuardNavHost`. A `MainActivity` ganha `@AndroidEntryPoint` | Resposta 4 |
| D10 | A C-10 da SPEC-022 vai para a SPEC-031: a T2 só mostra contagens, e o APK de release precisa ser assinado para instalar | Plano v1.0 |
| D11 | Um teste instrumentado da T2 no job "Ponta a ponta" e no roteiro do A54: depois da T1, `Content` com "hoje", semáforo não verde quando há isca esperada, e "Ver apps" leva à T3. O fluxo completo fica na SPEC-071 | Conferências acima |

**Textos (D7):**

| Uso | Texto |
| --- | --- |
| Primeira vez (§10, exato) | "Ainda não verificamos seu aparelho" |
| Verificando | "Verificando seu aparelho…" |
| Erro | "Não conseguimos verificar seu aparelho agora. Tente de novo." |
| Data | "Última verificação: hoje às %1$s" · "Última verificação: ontem às %1$s" · "Última verificação: em %1$s às %2$s" |
| Vermelho | zero: "Nenhum app com perfil de golpe" · `plurals` `one`: "%d app com perfil de golpe" · `other`: "%d apps com perfil de golpe" |
| Amarelo | zero: "Nenhum app merece atenção" · `one`: "%d app merece atenção" · `other`: "%d apps merecem atenção" |
| Verde | some com zero · `one`: "%d app sem nada suspeito" · `other`: "%d apps sem nada suspeito" |
| Ir para a T3 | "Ver apps" |

As frases do semáforo são as três da §10, já em `strings.xml`. Os `plurals` levam só `one` e `other`: o `values/` não declara `tools:locale`, e o lint aplica as categorias do inglês. Se um dia o `values/` declarar `pt-BR`, o lint (`MissingQuantity`) vai pedir `many`.

## Escopo

| Módulo | Muda |
| --- | --- |
| `core-domain` | `ScanSummary` (contagens, `finishedAt`, `worstLevel`, contagem negativa recusada) e `ScanSummaryTest` (JUnit 5, Kover). **Sem dependência nova** |
| `core-data` | `ScanSummaryRepository`, a consulta `observeLatest` no `ScanRunDao`, a implementação no `RoomScanRepository`, o `@Binds`, `api` do `core-domain` e das corrotinas. Schema e `1.json` **sem mudança** |
| `core-detection` | Nada |
| `app` | `LastScanLabel` (função pura), `HomeUiState`, `HomeViewModel`, o fuso no `ClockModule`, `HomeNavigation`, `HomeContent` e `HomeScreen`, `RiskLevel.toUi()`, `strings.xml`, o `homeScreen` no `TapGuardNavHost`, `@AndroidEntryPoint`, três dependências no catálogo, o `TapGuardNavHostTest` sem `MainActivity` e o teste instrumentado |
| Sem mudança | Coletores, motor, `DefaultScanDevice`, permissões e manifestos (`MergedManifestTest` igual), `decoy-app`, CI |

**Limites desta fase:** nenhuma permissão nova, nada de `INTERNET`, nenhum dado de cartão. Continuam valendo o detekt e o lint por variante (`check` depende do `lintRelease`).

## Batches

| Batch | Escopo | Linhas | PR |
| --- | --- | --- | --- |
| BATCH-01 | `ScanSummary` + teste; `ScanSummaryRepository`, consulta e implementação, `@Binds`, `api` no `core-data`; testes do repositório e do grafo do `core-data`; `LastScanLabel` + teste; **correção do `SKILLS.md`** ("Notification checks: SPEC-030 onwards" → SPEC-053); ADR-025 | ~390 (115 + 220 + 55) | Refs #18 |
| BATCH-02 | `HomeUiState`, `HomeViewModel`, `ZoneId` no `ClockModule`, dependências no catálogo, `HomeViewModelTest` | ~440 (150 + 230 + 58) | Refs #18 |
| ~~BATCH-03~~ | ~~`HomeNavigation`, `HomeContent` com os quatro estados, `RiskLevel.toUi()`, strings, `HomeContentTest` e o teste do mapeamento~~ (dividido na emenda abaixo) | ~~480~~ | — |
| ~~BATCH-04~~ (vira BATCH-05) | `HomeScreen` com estado, `homeScreen` no `TapGuardNavHost`, `@AndroidEntryPoint`, dependências do `androidTest`, `TapGuardNavHostTest` sem Hilt, teste instrumentado, C-10 → SPEC-031, documentação, SPEC-030 concluída | ~190 (40 + 120 + 30) | Closes #18 |

Total ~1.500 (530 de código + 775 de testes + 194 de margem).

### Emenda: cinco batches (decisão do usuário em 2026-12-08, antes do BATCH-03)

O BATCH-03 pedido passaria de 500 linhas antes de começar:
- pela base real, o `HomeContentTest` com 13 casos daria cerca de 330 linhas, e não 190: o `RiskLevelIndicatorTest` tem 126 linhas para um componente, e os testes do ViewModel vieram 63% acima da estimativa;
- só o BATCH-03 do plano daria ~580, e com o `TapGuardNavHost` junto, ~660. O `hiltViewModel()` padrão do `homeScreen` puxa a `HomeScreen` com estado e o `@AndroidEntryPoint`: sem eles, o app quebra ao abrir.

O usuário escolheu cinco batches:
- **BATCH-03:** a estrutura do `HomeContent` com os quatro estados. O semáforo e as contagens ficam num **espaço reservado explícito** dentro do conteúdo, que o BATCH-04 preenche. Os testes do BATCH-03 não conferem nada que o BATCH-04 muda.
- **BATCH-04:** o semáforo e as contagens no espaço reservado.
- **BATCH-05:** o antigo BATCH-04.

| Batch | Escopo | Código | Testes | Margem 25% | Total | Real | PR |
| --- | --- | --- | --- | --- | --- | --- | --- |
| BATCH-01 | (igual) | 116 | 220 | 55 | ~390 | 418 (413 + 5) | Refs #18 |
| BATCH-02 | (igual) | 150 | 230 | 58 | ~440 | 597 (596 + 1) | Refs #18 |
| BATCH-03 | `HomeNavigation` 12; `HomeContent` com os quatro estados, primeira vez, data, indicador, botão desativado, erro, "Ver apps" só em `Content`, cartão, emergência e configurações, e o espaço reservado 120; strings 13 | 145 | `HomeContentTest`, 11 casos da estrutura: 150 | 38 | ~330 | — | Refs #18 |
| BATCH-04 | `toUi()` 8; semáforo e contagens no espaço reservado 55; `plurals` e frases de zero 22 | 85 | `HomeContentTest` +7 casos (semáforo, contagens, zero e um, acessibilidade, modo escuro) 125; `RiskLevelUiTest` 15 | 35 | ~260 | 222 (210 + 12) | Refs #18 |
| BATCH-05 | `HomeScreen` com estado 18; `TapGuardNavHost` +16; `MainActivity` +2; build do `androidTest` +3 | 40 | `TapGuardNavHostTest` ±65; `HomeScreenTest` 100 | 41 | ~250 | 276 (221 + 55) | fecha a #18 |
| **Total** | | 536 | 840 | 227 | **~1.670** | **1.866** | |

Os testes do BATCH-03 a BATCH-05 foram reestimados pela base real. O BATCH-01 e o BATCH-02 ficam com a estimativa original e o real ao lado.

Cada batch compila e passa no `./gradlew build` sozinho. O ViewModel e a tela ficam sem uso até o BATCH-05, como as portas da SPEC-018 ficaram antes do `ScanDevice`.

## Tarefas

1. [x] BATCH-01 — `ScanSummary`, porta, consulta, implementação, `@Binds`, `api`; `ScanSummaryTest`, `RoomScanRepositoryTest`, `DataModuleTest`; `LastScanLabel` + `LastScanLabelTest`; correção do `SKILLS.md`; ADR-025.
2. [x] BATCH-02 — `HomeUiState`, `HomeViewModel`, `ZoneId`, catálogo; `HomeViewModelTest`.
   - **Nova observação depois de falha** (anotado pelo usuário em 2026-12-07, depois do BATCH-01):
     - Quando o fluxo de `observeLatest()` falha, ele termina. Exemplo: a `IllegalArgumentException` de uma linha incoerente (caso 7 do `RoomScanRepositoryTest`).
     - O `HomeViewModel` precisa voltar a observar depois da falha, para que um "Verificar agora" bem-sucedido atualize a tela sem reabrir o app.
     - A falha mostra o estado de erro, e a nova coleta começa quando uma varredura termina. Uma falha não pode deixar a tela parada no erro com o banco já certo.
     - A `CancellationException` continua sempre relançada e não dispara nova observação.
     - **Teste no `HomeViewModelTest`:** o fluxo falso falha e a tela mostra erro; uma nova varredura dá certo e o fluxo passa a emitir um resumo válido; a tela volta ao conteúdo com esse resumo.
3. [x] BATCH-03 — `HomeNavigation`, `HomeContent` com os quatro estados e o espaço reservado do semáforo e das contagens, strings da estrutura; `HomeContentTest` da estrutura.
4. [x] BATCH-04 — semáforo e contagens no espaço reservado, `toUi()`, `plurals`; `HomeContentTest` do semáforo e das contagens, `RiskLevelUiTest`.
   - **Descrição do progresso do carregamento** (anotado pelo usuário em 2026-12-08, depois do review do BATCH-03; feito no BATCH-04 com a emenda 1.5 do contrato e a 1.4 do aceite, AC-011):
     - O indicador do estado `Loading` ganha uma descrição para o leitor de tela, por exemplo "Carregando", num recurso de `strings.xml`. Hoje ele não tem texto nem descrição, e o leitor de tela só anuncia "em andamento".
     - **Teste no `HomeContentTest`:** em `Loading`, o progresso tem a descrição.
     - **Mutação:** tirar a descrição tem de derrubar esse teste.
     - Entra como emenda do contrato e do aceite (AC-011 ou AC-020) no BATCH-04.
5. [x] BATCH-05 — `HomeScreen`, `TapGuardNavHost`, `MainActivity`, `androidTest`; `TapGuardNavHostTest`, `HomeScreenTest` instrumentado; documentação; `./gradlew build` e validação do SDD.

## Conferência do BATCH-01 — 2026-12-07

- **Entrou:**
  - `ScanSummary` (`core-domain`);
  - `ScanSummaryRepository` e `ScanRunDao.observeLatestFinished()`;
  - o `RoomScanRepository` com as duas portas;
  - o `@Binds` e o `api` de `core-domain` e das corrotinas no `core-data`;
  - `lastScanLabel` (`app`);
  - a correção do `SKILLS.md` (notificações a partir da SPEC-053);
  - o ADR-025 e a documentação do batch.
- **Testes:**
  - `ScanSummaryTest`: 7;
  - `RoomScanRepositoryTest`: +7, total 14 (o 7º, a linha incoerente falhando no fluxo, veio do review: emenda 1.1 do contrato);
  - `DataModuleTest`: +1, total 5;
  - `LastScanLabelTest`: 8.

  Nenhum teste só no CI.
- **Mutações:** as 14 caíram (13 da conferência e uma do review), com controle antes e resultados novos exigidos (plano de testes).
- **Tamanho real:** 413 linhas adicionadas e 5 removidas (139 de código e 274 de testes, sem Markdown nem artefatos do SDD), contra ~390 estimadas (116 + 220 + 55 de margem): 6% acima. O código passou pelos KDocs; os testes, pelos cenários de nova emissão e de retenção e pelo caso do review (+22). Abaixo de 500.
- **Divergências do contrato** (nenhuma de comportamento):
  - `observeLatest` ficou em três linhas encadeadas, porque o ktlint (`function-signature`) e o detekt (`MaxLineLength` 120) discordavam da forma numa linha;
  - `toScanSummary` usa `checkNotNull(finishedAt)` para o campo anulável do schema. Não dispara, porque a consulta filtra as linhas sem fim (mutação M8).

## Conferência do BATCH-02 — 2026-12-07

- **Entrou:**
  - `lifecycle-viewmodel-compose` e `lifecycle-runtime-compose` 2.11.1 e `hilt-lifecycle-viewmodel-compose` 1.4.0 no catálogo e no `app`;
  - o `ZoneId` sem escopo no `ClockModule`;
  - `HomeUiState` e `HomeSummary`;
  - `HomeViewModel`.
- **Testes:** `HomeViewModelTest`, 17 casos. Nenhum só no CI.
- **Mutações:** as 18 caíram (M1 a M4 são as pedidas pelo usuário), e a M19 do review também, com controle antes e resultados novos exigidos (plano de testes).
- **Tamanho real:** 596 linhas adicionadas e 1 removida (221 de código e 375 de testes, sem Markdown nem artefatos do SDD), contra ~440 estimadas (150 + 230 + 58 de margem).
  - É 35% acima e **passa do limite de 500 por batch**.
  - **Exceção às 500 linhas, aceita pelo usuário em 2026-12-08:** o batch não foi dividido, porque dividir deixaria o `HomeViewModel` sem testes num PR.
  - **Estimativa dos testes do ViewModel:** 230 linhas estimadas contra 375 reais, ou seja, o real ficou 63% acima do estimado. A estimativa não contou:
    - os falsos escritos à mão: o `ScanDevice` preso num `CompletableDeferred` e o repositório que relança a falha a cada assinatura, cerca de 50 linhas;
    - o controle das corrotinas: `setMain` e `resetMain`, o coletor em `backgroundScope` e o `runCurrent()` antes de cada leitura;
    - os dois casos a mais: 17 contra 15, com a nota do usuário e a exceção fora da lista.
  - O ViewModel tem 163 linhas contra 100 estimadas: KDoc das regras, uma função extraída por causa do ktlint e o `finally` do review.
- **Divergências do plano:**
  - **Nova assinatura da leitura no fim de cada varredura, e não no toque** (emendas 1.2 do contrato e do aceite, AC-016). Segue a nota do usuário: com a linha incoerente ainda como a última, assinar no toque falharia de novo antes de a varredura gravar a linha boa. O toque continua tirando a tela do erro, porque inicia a varredura. Com a leitura sã, a nova assinatura emite o mesmo resumo, e o `StateFlow` não muda.
  - **Dois cenários a mais no `HomeViewModelTest`:** a leitura falha e a varredura seguinte traz o conteúdo (nota do usuário); a exceção fora da lista não vira erro.
  - **Review (2026-12-08):** aprovado com um aviso, o tamanho, que virou a exceção acima. As duas sugestões foram corrigidas:
    - **Indicador preso:** se a varredura fosse cancelada sem o ViewModel ser destruído (um `withTimeout` futuro no `ScanDevice`, por exemplo), o estado ficava em "verificando" para sempre, e o teste de cancelamento esperava esse estado. Agora o estado sai de "verificando" num `finally`, sempre, e o cancelamento continua relançado sem disparar nova observação. O teste passou a esperar `isScanning = false` (emendas 1.3 do contrato e do aceite; mutação M19).
    - **Texto antigo:** a decisão D5 e o critério de aceite ainda diziam "leitura refeita no toque".
  - **Para o BATCH-03:** com a leitura falhando durante uma varredura, o estado é `Error(null)` sem indicador (tabela do documento de arquitetura). O "Verificar agora" fica ativo, mas o ViewModel ignora o toque até a varredura terminar.

## Conferência do BATCH-03 — 2026-12-08

- **Entrou:**
  - os textos da estrutura em `strings.xml` (primeira vez, verificando, erro, as três formas da data e "Ver apps");
  - `HomeNavigation`;
  - `HomeContent` no `HomeScreen.kt`, com o espaço reservado `SummaryPlaceholder` para o semáforo e as contagens do BATCH-04. A `HomeScreen` com lambdas continua ligada no `TapGuardNavHost` até o BATCH-05.
- **Testes:** `HomeContentTest`, 11 casos. Nenhum só no CI.
- **Mutações:** as 14 caíram (M1 e M2 são as pedidas pelo usuário para este batch), com controle antes e resultados novos exigidos (plano de testes).
- **Tamanho real:** 352 linhas adicionadas e 1 removida (154 de código e 198 de testes, sem Markdown nem artefatos do SDD), contra ~330 estimadas (145 + 150 + 38 de margem). É 7% acima e abaixo de 500.
  - O código ficou perto da estimativa: 154 contra 145.
  - Os testes vieram 32% acima (198 contra 150), por causa das funções auxiliares (`show`, `click`, `assertExists`, `assertDoesNotExist`, `assertProgressCount`) e do corpo em bloco que o ktlint e o detekt exigiram. A margem absorveu quase tudo.
- **Divergências do plano:** nenhuma além da emenda dos cinco batches.
  - O indicador de progresso do `Loading` não tem texto. O AC-011 pede só "sem semáforo" e o cartão e a emergência; o texto "Verificando seu aparelho…" é do indicador de varredura (AC-020).
  - Presença conferida com `assertExists`, e não `assertIsDisplayed`, porque a coluna rola e a tela padrão do Robolectric pode deixar o fim para baixo.

## Conferência do BATCH-04 — 2026-12-10

- **Entrou:**
  - `RiskLevel.toUi()` em `RiskLevelUi.kt`, que deixa de ser provisório;
  - os textos das contagens em `strings.xml`: três `plurals` com `one` e `other`, as frases de zero do vermelho e do amarelo, e "Carregando";
  - no `HomeScreen.kt`, o `SummaryPlaceholder` virou o `RiskLevelIndicator` com o nível do domínio, que segue o modo escuro do tema, e as linhas de contagem: a verde some no zero; a vermelha e a amarela mostram a frase de zero;
  - a descrição "Carregando" no progresso do `Loading` (nota do usuário depois do review do BATCH-03; emendas 1.5 do contrato e 1.4 do aceite, AC-011).
- **Testes:** `HomeContentTest` +8, total 19; `RiskLevelUiTest`: 1. Nenhum só no CI.
- **Mutações:** as 12 caíram, com controle antes e resultados novos exigidos (plano de testes). M1 a M5 são as pedidas pelo usuário. De M7 a M12 rodaram de novo, porque o cache do Robolectric em `%TEMP%` perdeu o `icu` no meio da primeira rodada.
- **Tamanho real:** 210 linhas adicionadas e 12 removidas (74 de código e recursos e 136 de testes, sem Markdown nem artefatos do SDD), contra ~260 estimadas (85 + 140 + 35 de margem). É 15% abaixo (222 contra 260) e abaixo de 500.
  - O código ficou abaixo da estimativa: 74 contra 85. As contagens couberam numa função `CountLine` só, para as três cores.
  - Os testes ficaram perto: 136 contra 140. Os casos reaproveitaram as funções auxiliares do BATCH-03, e a margem de 35 não foi usada.
- **Divergências do plano:** nenhuma de comportamento.
  - Um caso a mais no `HomeContentTest`: 8 contra os 7 do contrato 1.4, por causa da descrição do carregamento (emenda 1.5).
  - O review (2026-12-10) aprovou o batch com um aviso: a linha M3 do plano de testes descrevia outra mutação, e foi corrigida antes do registro dos resultados.

## Conferência do BATCH-05 — 2026-12-10

- **Entrou:**
  - a `HomeScreen` com estado (`hiltViewModel()` e `collectAsStateWithLifecycle`, chamando o `HomeContent`);
  - o `@AndroidEntryPoint` na `MainActivity`;
  - o parâmetro `homeScreen` do `TapGuardNavHost`, cujo padrão é a `HomeScreen` com estado e o único `hiltViewModel()` do app. A T2 sai para a T5, a T7, a T8 e, por "Ver apps", a T3; "Verificar agora" deixa de navegar;
  - a remoção da `HomeScreen` antiga com os botões duplicados;
  - no `androidTest`, o Compose BOM, o `ui-test-junit4` e o `espresso-core` 3.7.0 (emenda 1.6 do contrato).
- **Testes:** `TapGuardNavHostTest`: 12 testes, sem Hilt e sem a `MainActivity`. `HomeScreenTest` instrumentado: 2 testes, no emulador da API 37 com a `nfcOnly`. Nenhum teste só no CI.
- **Mutações:** as 7 caíram, com controle antes e resultados novos exigidos (plano de testes). M1 a M3 são as pedidas pelo usuário. As do instrumentado rodaram no emulador, nunca no A54.
- **A54 (pedido do usuário antes do PR; só o app, sem isca):**
  - **Primeira abertura:** varredura de 1.110 ms com 110 apps, e a T2 em conteúdo com o semáforo vermelho, 1, 12 e 97 e "hoje às 12:27".
  - **"Verificar agora":** mostrou "Verificando seu aparelho…" por cima do resultado, com o botão desativado; no fim, "hoje às 12:28".
  - **O vermelho não é isca:** um app de usuário legítimo, instalado fora da loja, com S1, S2, S5 e S6 (score 65), o perfil que a §5 marca. É um falso positivo, e virou a [issue #94](https://github.com/Valossa515/tap-guard/issues/94) (calibrar a regra 4). O nome do app fica fora do repositório. Marcar como confiável é da SPEC-033.
  - **Deslocamento dos botões:** durante a varredura, o indicador entra entre "Ver apps" e "Verificar agora" e empurra os botões de baixo, inclusive o que acabou de ser tocado. Não muda nenhum critério de aceite. Decisão do usuário (2026-12-10): o ajuste fica para a SPEC-031 ou a SPEC-070.
  - O registro completo está no runbook (T2 no aparelho).
- **Tamanho real:** 221 linhas adicionadas e 55 removidas (42 de código e build e 179 de testes adicionadas, sem Markdown nem artefatos do SDD), contra ~250 estimadas (40 + 165 + 41 de margem). É 10% acima e abaixo de 500.
  - O código ficou na estimativa: 42 contra 40, e a `HomeScreen` antiga saiu (31 linhas removidas no código).
  - O `TapGuardNavHostTest` foi reescrito: 96 linhas adicionadas e 24 removidas, contra ±65. A T2 falsa, o `setUp` com a `ComponentActivity` e o clique com rolagem na T2 não estavam na conta.
  - O `HomeScreenTest` ficou abaixo: 83 contra 100.
- **Divergências do plano:**
  - **Emenda 1.6 do contrato:** o `espresso-core` 3.5.0 que o `ui-test-junit4` traz quebra todo teste instrumentado com Compose na API 37 (`InputManager.getInstance`). O 3.7.0 entrou só no `androidTest`.
  - O `HomeScreenTest` passa pelo nome completo no `ponta-a-ponta.sh`, porque o script põe o pacote `scan` em nome sem ponto. No `rodar` sem o terceiro argumento, como no CI, ele entra sozinho.
  - **Review (2026-12-10):** aprovado, sem aviso. Fica uma sugestão: nenhum teste automático cobre o repasse do "Verificar agora" da `HomeScreen` ao `HomeViewModel` com o ViewModel real. Coberto pela rodada manual do A54; automatizar pede uma emenda do contrato com um terceiro cenário no instrumentado.

## Conferência da SPEC-030 — 2026-12-10

- **Entregue:** a T2 com o semáforo da última varredura salva (o pior nível, com cor, ícone e a frase da §10), as contagens, a data, os quatro estados, a varredura ao abrir e por "Verificar agora", e "Ver apps" levando à T3. Cartão e emergência aparecem sempre (RF-104, RF-109, RF-401).
- **Critérios de aceite:** os 24 atendidos.
  - O AC-021 rodou no emulador da API 37. O CI o roda nas APIs 26, 31 e 34.
  - O AC-022 está na linha C-10 do plano da SPEC-022, que vai para a SPEC-031.
- **Tamanho:** 1.866 linhas reais contra ~1.670 estimadas na emenda dos cinco batches (12% acima). Só o BATCH-02 passou de 500 (597), com a exceção aceita pelo usuário.

  | Batch | Estimado | Real | PR |
  | --- | --- | --- | --- |
  | BATCH-01 | ~390 | 418 | #90 |
  | BATCH-02 | ~440 | 597 | #91 |
  | BATCH-03 | ~330 | 353 | #92 |
  | BATCH-04 | ~260 | 222 | #93 |
  | BATCH-05 | ~250 | 276 | este |
- **Mutações:** 14, 19, 14, 12 e 7 por batch, todas pegas.
- **Emendas:**
  - spec: até a 1.2;
  - contrato: até a 1.6;
  - aceite: até a 1.4.
- **Limites da fase:** nenhuma permissão nova, nada de `INTERNET`, nenhum dado de cartão, schema igual (`1.json`) e o `core-domain` sem dependência nova.
- **Fica para outras specs:** a calibração da regra 4 ([issue #94](https://github.com/Valossa515/tap-guard/issues/94)), o deslocamento dos botões durante a varredura (SPEC-031 ou SPEC-070), a T3 com a lista de apps (SPEC-031, com a C-10), a comparação entre varreduras (SPEC-050), a vigia (SPEC-051) e os apps confiáveis (SPEC-033).

## Documentação

- **ADR-025** (`decisions.md`): escrito no BATCH-01, com o status atualizado a cada batch.
- **`SKILLS.md`:**
  - BATCH-01: correção da linha das notificações e a persistência (porta de observação no `core-data`, `api`);
  - BATCH-02: o ViewModel, a captura de erro e o fato de não usar Turbine;
  - BATCH-05: Hilt só no instrumentado e o `homeScreen` nos testes de navegação.
- **Outros documentos:** `architecture.md` (Scan Flow passo 7, ViewModels), `project-reference.md` (`RiskLevelUi` ligado), `context.md`, `glossary.md`.
- **READMEs:** `app/README.md`, `core-domain/README.md`, `core-data/README.md`.
- **Plano da SPEC-022:** a linha C-10 aponta para a SPEC-031.
- **Runbook:** o teste instrumentado novo no roteiro do A54.

## Banco

Nenhuma mudança de schema: sem coluna, sem índice, `1.json` igual. A consulta de leitura usa a chave primária.

## Riscos e pontos em aberto

- **Exceção fora da lista da resposta 1:** derruba o app (escolha deliberada). Se aparecer uma falha conhecida nova, ela entra no predicado com um teste.
- **Data parada até a próxima mudança de estado:** na troca de fuso e na virada da meia-noite (resposta 2).
- **API 26 no CI:** a espera de 60 s cobre o emulador lento. Se ele estourar, o tempo vai ao relatório e a espera é revista no PR.
- **C-10 na SPEC-031:** o APK de release precisa ser assinado para instalar.
- **Fluxo de observação termina na falha:** sem uma nova observação, um erro de leitura deixaria a T2 no erro até reabrir o app. Tratado no BATCH-02 (tarefa 2).

## Critérios de aceite (resumo; detalhe em `spec-030-tela-de-inicio.acceptance.toon`)

- [x] Semáforo com pior nível, ícone, frase e contagens; verde some com zero; regra de nível no `core-domain` (AC-001 a AC-004)
- [x] Última varredura terminada lida pelo `id`, porta no `core-data`, sem mudança de schema nem dependência no domínio (AC-005, AC-006)
- [x] Varredura ao abrir uma vez por ViewModel e pelo botão, uma por vez, testada no ViewModel e na tela (AC-007 a AC-010)
- [x] Quatro estados, primeira vez e indicador sobre o resultado anterior (AC-011 a AC-014)
- [x] Erro com tipos esperados, último resultado mantido, cancelamento relançado sem deixar o indicador ligado, e a leitura volta a ser observada no fim de cada varredura (AC-015, AC-016)
- [x] Data com `Clock` e fuso injetados, fuso lido a cada estado (AC-017)
- [x] Navegação: cartão e emergência sempre, "Ver apps" só em `Content`, `TapGuardNavHostTest` sem Hilt (AC-018, AC-019)
- [x] Acessibilidade: nível nunca só pela cor (AC-020)
- [x] Instrumentado da T2 no job "Ponta a ponta", da API 26 em diante (AC-021)
- [x] C-10 na SPEC-031; limites da fase; qualidade e documentação, com o `SKILLS.md` corrigido (AC-022 a AC-024)
