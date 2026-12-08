# Architecture: SPEC-030 — Tela de início (T2)

> Revisão do architect em 2026-12-07, sobre o plano v1.0 e as decisões do usuário do mesmo dia. **Mudam a forma, não o comportamento:**
> - a porta de observação vai para o `core-data`;
> - o erro passa a ser um resultado selado;
> - o fuso chega por `Provider`;
> - entra o `hilt-lifecycle-viewmodel-compose` no lugar do `hilt-navigation-compose`;
> - não entra Turbine;
> - a navegação é testada sem Hilt.
>
> Os comportamentos novos vêm das decisões do usuário: "Ver apps" só em `Content` e a linha verde some com zero. A estimativa cai de 1.550 para 1.500 (emenda 1.1 da spec).

## Summary

O estado da T2 fica num `HomeViewModel` com Hilt. Ele junta dois fluxos:
- a última varredura salva, observada pelo `ScanSummaryRepository` do `core-data`;
- o andamento da varredura, um `MutableStateFlow` privado.

Desses dois sai um `HomeUiState` selado. A varredura roda uma vez na criação do ViewModel (`APP_OPEN`) e pelo botão (`MANUAL`), com no máximo uma por vez. A regra do pior nível é do `ScanSummary`, no `core-domain`, que continua sem dependências. A tela tem duas partes: a `HomeScreen` com estado, que só existe no grafo de navegação de produção, e o `HomeContent` sem estado, que é o que os testes do Robolectric exercitam.

## Pattern Analysis

- **Portas e repositórios:** `ScanRepository` → `RoomScanRepository` e `TrustedAppRepository` → `RoomTrustedAppRepository`, ligados por `@Binds` no `RepositoryModule` (SPEC-018). A porta nova segue o mesmo desenho, mas mora no `core-data`, porque o domínio não pode ter `Flow`.
- **Leitura de DAO com `Flow` e de preferências com `.catch`:** o `ScanRunDao.observeAll()` (SPEC-004) e o `SettingsDataSource`, que usa `.catch { if (it is IOException) ... else throw it }` (SPEC-018). Esse `.catch` com predicado passa no detekt, e o ViewModel usa a mesma forma.
- **Modelo puro com invariantes no `core-domain`:** `ScanReport` e `RiskResult` (`require` com mensagem e testes JUnit 5).
- **Telas e componentes:** `RiskLevelIndicator` e o seu teste (`createEmptyComposeRule` do `v2` + `Robolectric.buildActivity(ComponentActivity)`) e `TapGuardThemeTest`.
- **Navegação pelo comportamento:** o `TapGuardNavHostTest` clica no rótulo e confere o título, e verifica o fechamento por `isFinishing`.
- **Instrumentado com Hilt:** `DecoyScanTest` (`@HiltAndroidTest`, `HiltAndroidRule`, `HiltTestRunner`) e os ajudantes `decoysArgument()` do `DecoyScan.kt`.
- **Clock no Hilt:** `ClockModule` (`Clock.systemUTC()`).

## Layer Decisions

| Camada | Decisão | Justificativa |
| --- | --- | --- |
| `core-domain` | `data class ScanSummary(finishedAt: Instant, greenCount: Int, yellowCount: Int, redCount: Int)` no pacote `scan`. `init` faz `require` de cada contagem ≥ 0, com a mensagem fixa "Contagem negativa no resumo da varredura". A propriedade `worstLevel: RiskLevel` dá `RED` se `redCount > 0`, senão `YELLOW` se `yellowCount > 0`, senão `GREEN` | Regra de nível no domínio. Sem coleção, então não precisa da forma com `invoke`. Sem fábrica a partir do `ScanReport`, porque nada a usaria |
| `core-data` (porta) | `interface ScanSummaryRepository { fun observeLatest(): Flow<ScanSummary?> }` no pacote `repository`, com KDoc: a última varredura terminada pela ordem de gravação; emite de novo a cada gravação; erro do banco sai pelo fluxo | Decisão do usuário 1. O `core-data` já tem `Flow` pelo Room e não depende do `core-detection` |
| `core-data` (DAO) | `@Query("SELECT * FROM scan_run WHERE finishedAt IS NOT NULL ORDER BY id DESC LIMIT 1") abstract fun observeLatestFinished(): Flow<ScanRunEntity?>` no `ScanRunDao` | Pelo `id`, como diz o ADR-023. Usa a chave primária. Uma linha sem fim não é uma verificação |
| `core-data` (implementação) | O `RoomScanRepository` implementa também o `ScanSummaryRepository`: `observeLatestFinished().map { it?.toScanSummary() }`, com `greenCount = totalApps - redCount - yellowCount` e `finishedAt` de `Instant.ofEpochMilli`. O `RepositoryModule` faz `@Binds bindScanSummaryRepository(impl: RoomScanRepository): ScanSummaryRepository` | Uma classe só cuida de `scan_run`. Uma linha incoerente (contagem negativa) lança `IllegalArgumentException` dentro do fluxo, e o ViewModel a trata como falha de leitura |
| `core-data` (build) | `api(project(":core-domain"))` e `api(libs.kotlinx.coroutines.core)` | A regra "`api` ou `implementation`" da skill: `Flow` e `ScanSummary` aparecem na API pública. Room e DataStore continuam `implementation` |
| `app` (data) | `LastScanLabel.kt` em `ui/home`: `sealed interface LastScanLabel` com `Today(time)`, `Yesterday(time)` e `OnDate(date, time)`. A função pura `lastScanLabel(finishedAt: Instant, now: Instant, zone: ZoneId): LastScanLabel` formata com `DateTimeFormatter.ofPattern("HH:mm")` e `ofPattern("dd/MM/yyyy")` (`Locale.ROOT`, só dígitos) | Apresentação, não regra de risco. Testável sem Android |
| `app` (estado) | `HomeUiState.kt`: `sealed interface HomeUiState` com `Loading`, `Empty(isScanning)`, `Content(summary: HomeSummary, isScanning)` e `Error(previous: HomeSummary?)`. `data class HomeSummary(level: RiskLevel, redCount, yellowCount, greenCount, lastScan: LastScanLabel)` | Os quatro estados da §10. O `HomeSummary` leva o nível já calculado pelo domínio |
| `app` (ViewModel) | `HomeViewModel @Inject constructor(scanDevice: ScanDevice, summaries: ScanSummaryRepository, clock: Clock, zone: Provider<ZoneId>)`, com `@HiltViewModel`. Detalhe abaixo | Skill Android: um `StateFlow`, portas no construtor |
| `app` (DI) | O `ClockModule` ganha `@Provides fun provideZoneId(): ZoneId = ZoneId.systemDefault()`, sem escopo | Resposta 2 do plano |
| `app` (tela) | `HomeNavigation.kt`: `data class HomeNavigation(onTestCardClick, onEmergencyClick, onSettingsClick, onSeeAppsClick)`. Em `HomeScreen.kt`: `HomeScreen(navigation, modifier, viewModel = hiltViewModel())` com estado e `HomeContent(uiState, onScanNowClick, navigation, modifier)` sem estado | Com sete parâmetros, o detekt (`LongParameterList`, limite 6 para funções) recusaria o `HomeContent`, e a isenção dos composables é só de nome. O `HomeNavigation` também é o tipo do parâmetro `homeScreen` |
| `app` (componentes) | `fun RiskLevel.toUi(): RiskLevelUi` (um `when` exaustivo) em `RiskLevelUi.kt`. O KDoc deixa de dizer "provisório" | Mapeamento 1:1, sem regra |
| `app` (navegação) | `TapGuardNavHost(modifier, navController, homeScreen: @Composable (HomeNavigation) -> Unit = { HomeScreen(navigation = it) })`. O `composable<HomeRoute>` monta o `HomeNavigation` com os `navigate` (T5, T7, T8, T3) e chama `homeScreen` | O único `hiltViewModel()` do app fica no valor padrão. O teste de navegação passa um `homeScreen` falso, sem ViewModel e sem varredura |
| `app` (Activity) | `@AndroidEntryPoint` na `MainActivity` | Exigido pelo `hiltViewModel()`. O `TapGuardApplication` já é `@HiltAndroidApp` |

### `HomeViewModel` por dentro

- **Andamento da varredura:** `private val scan = MutableStateFlow(ScanStatus.Idle)`, um `enum` privado com `Idle`, `Running` e `Failed`. O `Job` fica em `private var scanJob: Job?`.
- **Leitura:** `private val readAttempts = MutableStateFlow(0)`. A leitura é `readAttempts.flatMapLatest { summaries.observeLatest().map<ScanSummary?, Read>(Read::Loaded).catch { e -> if (e.isExpectedFailure()) emit(Read.Failed) else throw e } }`.
  - `Read` é privado, com `Loaded(summary?)` e `Failed`.
  - `flatMapLatest` é `@ExperimentalCoroutinesApi` e entra com `@OptIn`. Ele assina a leitura de novo quando `readAttempts` muda.
- **`uiState`:** `combine(leitura, scan) { read, status -> toUiState(read, status) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)`. A conversão para estado:

| Leitura | `Running` | `Idle` | `Failed` |
| --- | --- | --- | --- |
| `Failed` | `Error(null)` | `Error(null)` | `Error(null)` |
| `Loaded(null)` | `Empty(true)` | `Empty(false)` | `Error(null)` |
| `Loaded(s)` | `Content(h, true)` | `Content(h, false)` | `Error(h)` |

  Em `h`, o `HomeSummary` vem de `s` com `lastScanLabel(s.finishedAt, clock.instant(), zone.get())`. O fuso é lido a cada estado montado.
- **Abertura:** `init { startScan(ScanTrigger.APP_OPEN) }`.
- **Botão:** `fun onScanNowClick()` chama `startScan(ScanTrigger.MANUAL)`.
- **`startScan(trigger)`:** se `scanJob?.isActive == true`, volta sem fazer nada. Senão, `scanJob = viewModelScope.launch { scan.value = RUNNING; var finalStatus = IDLE; try { if (runScan(trigger) == FAILED) finalStatus = FAILED; readAttempts.update { it + 1 } } finally { scan.value = finalStatus } }`. O `finally` tira o estado de "verificando" também no cancelamento, que continua relançado e não assina a leitura de novo (emenda 1.3, review do BATCH-02).
- **Nova assinatura no fim de cada varredura** (emenda 1.2, implementada no BATCH-02, depois da nota do usuário): o fluxo da leitura termina quando falha. Assinar de novo no toque, como estava aqui, falharia outra vez enquanto a linha incoerente fosse a última. No fim da varredura, a linha nova já está gravada. Com a leitura sã, a nova assinatura emite o mesmo resumo, e o `StateFlow` não muda (estados iguais).
- **`runScan`:** `private suspend fun runScan(trigger): ScanOutcome = runCatching { scanDevice(trigger) }.fold(onSuccess = { ScanOutcome.Finished }, onFailure = { if (it.isExpectedFailure()) ScanOutcome.Failed else throw it })`.
- **O predicado:** `private fun Throwable.isExpectedFailure(): Boolean = this !is CancellationException && (this is SecurityException || this is SQLException || this is IllegalStateException || this is IllegalArgumentException)`.
  - `SQLException` é `android.database.SQLException`, mãe de `android.database.sqlite.SQLiteException`, que o Room lança. Não é `java.sql.SQLException`, que é verificada, do JDBC, e que o Room não lança (esclarecimento aprovado pelo usuário em 2026-12-07).
  - **As capturas ficam só no `app`** (o `HomeViewModel`). O `core-detection` (`DefaultScanDevice`) não tem `try` nem `android.*`. O `core-data` e o `core-domain` não capturam: o erro sai pelo `save` e pelo `Flow`.
  - O teste de cancelamento vem primeiro, porque `CancellationException` estende `IllegalStateException`.
- **Saída durante a varredura:** quando o ViewModel é destruído, o `viewModelScope` cancela a varredura, e nada é gravado (ADR-023).

**Por que um `runCatching` com predicado, e não blocos `catch`.** Em `TooGenericExceptionCaught`, `InstanceOfCheckForException`, `RethrowCaughtException` e `SwallowedException`, as quatro ativas no detekt 1.23.8, o que conta são os blocos `catch`. Um bloco por tipo repetiria a lista, e o da `IllegalStateException` precisaria de `is CancellationException` (o que `InstanceOfCheckForException` recusa) ou de um `catch` que só relança (o que `RethrowCaughtException` recusa). Com o predicado, a lista existe uma vez só, serve também ao `.catch` da leitura, e o cancelamento é relançado sem exceção à regra. O `runCatching` captura `Throwable`, mas devolve o que não é esperado. O nome `expected` resolveria o detekt, mas pegaria tudo (recusado pelo usuário).

## Dependencies

- **Reusa:**
  - `ScanDevice` e `ScanTrigger` (`core-domain`), `RiskLevel`;
  - `RoomScanRepository`, `ScanRunDao`, `RepositoryModule` e `DataModule` (`core-data`);
  - `DetectionModule` e `ClockModule` (`app`), `RiskLevelIndicator`, `RiskLevelUi`, `TapGuardTheme`, `TapGuardNavHost` e as rotas;
  - o `HiltTestRunner` e o `decoysArgument()` do `androidTest`;
  - `junit4`, `robolectric`, `androidx.test:core`, `ui-test-junit4` e `kotlinx-coroutines-test` (catálogo).
- **Novas no catálogo:**
  - versão `lifecycle = "2.11.1"`, com `androidx-lifecycle-viewmodel-compose` e `androidx-lifecycle-runtime-compose`;
  - versão `hiltAndroidx = "1.4.0"`, com `androidx-hilt-lifecycle-viewmodel-compose`.

  As três vão em `implementation` no `app`. O `hilt-navigation-compose` **não** entra: o `hiltViewModel()` dele é `@Deprecated` desde a 1.3.0 e só repassa a chamada para o `hilt-lifecycle-viewmodel-compose` (conferido na fonte da 1.4.0). O POM do 1.4.0 traz `lifecycle-viewmodel-compose` 2.11.0 e `hilt-android` 2.59; as versões do projeto (2.11.1 e 2.60.1) vencem.
- **No `androidTest`:** `platform(libs.androidx.compose.bom)` e `libs.androidx.compose.ui.test.junit4`, que já estão no catálogo.
- **Não entram:** Turbine, MockK e `hilt-navigation-compose`.
- **Sem permissão nova** (o `MergedManifestTest` não muda).

## Database Changes

Nenhuma. Entra uma consulta de leitura, que usa a chave primária, sem coluna nem índice novo, e o `1.json` fica igual. O passo "Schema do Room commitado" do CI confere.

## Test Strategy Rationale

- **`ScanSummaryTest`** (JUnit 5, `core-domain`): as quatro combinações do pior nível e uma contagem negativa em cada campo. Conta para o Kover.
- **`RoomScanRepositoryTest`** (Robolectric, Room em memória): a consulta é testada pelo repositório, sem um teste de DAO à parte, porque ela só tem sentido com o mapeamento. Casos:
  - sem linha: `null`;
  - a de maior `id`, com `startedAt` mais antigo;
  - linha sem `finishedAt`, inserida pelo DAO, não conta;
  - verde calculado e um app confiável contando como verde;
  - nova emissão depois de um `save`;
  - depois da retenção, continua a última.

  O `DataModuleTest` injeta também o `ScanSummaryRepository`.
- **`LastScanLabelTest`** (JUnit 4 puro): com `America/Sao_Paulo`, os casos hoje, ontem, data completa, futuro no mesmo dia, futuro em outro dia, 01:30 UTC (ainda ontem em São Paulo, quando em UTC já é hoje) e horário de 24 h (`21:05`).
- **`HomeViewModelTest`** (JUnit 4, sem Robolectric):
  - `Dispatchers.setMain(StandardTestDispatcher)`, numa regra local;
  - `ScanDevice` falso preso num `CompletableDeferred` e que conta as chamadas;
  - repositório falso com um `MutableSharedFlow(replay = 1)`, que pode lançar;
  - `Clock.fixed` e `Provider` de `America/Sao_Paulo`;
  - um coletor em `backgroundScope` mantém o `WhileSubscribed` ativo, e os estados são lidos em `uiState.value` depois de `runCurrent()` ou `advanceUntilIdle()`;
  - não usa Turbine, porque o `StateFlow` junta emissões seguidas.
- **`HomeContentTest`** (Robolectric, `createEmptyComposeRule` do `v2`, sem Hilt): os quatro estados e as contagens com zero, um e vários (verde ausente com zero). Também:
  - durante a varredura, o indicador e o botão desativado, com `performClick` sem efeito;
  - erro sem "Ver apps";
  - os cinco cliques;
  - acessibilidade (`contentDescription` do ícone do semáforo, textos);
  - `+night` num estado.
- **`RiskLevelUiTest`** (JUnit 4 puro): `toUi()` para os três níveis.
- **`TapGuardNavHostTest`:** troca o `createAndroidComposeRule<MainActivity>` por `createEmptyComposeRule` com uma `ComponentActivity` que roda `TapGuardTheme { TapGuardNavHost(homeScreen = fake) }`. O falso renderiza `HomeContent` com um `Content` fixo e a navegação recebida. As arestas e o fechamento continuam.
- **`HomeScreenTest`** (instrumentado, `app/src/androidTest/.../ui/home`, nomes em camelCase): `@HiltAndroidTest`, `HiltAndroidRule` (`order = 0`) e `createAndroidComposeRule<MainActivity>()` (`order = 1`). O teste:
  1. clica em "Começar";
  2. `waitUntil(60_000)` até sumir o "Verificando seu aparelho…" e aparecer "Ver apps";
  3. confere o texto de "hoje" e, com isca esperada pelo argumento `decoys`, a ausência da frase verde;
  4. clica em "Ver apps" e vê o título da T3.
- **Excluídos:**
  - `provideZoneId`: uma linha só, e o teste do ViewModel cobre o uso por `Provider`;
  - `HomeNavigation` e `HomeUiState`: dados sem lógica;
  - a `HomeScreen` com estado no Robolectric: só o instrumentado a cobre, para nenhuma varredura rodar em teste de tela.

## Trade-offs & Alternatives Considered

- **Porta no `core-detection`** (recusada): o `core-data` passaria a depender do módulo do SDK, ou o `app` precisaria de um adaptador só de repasse.
- **Porta no `core-domain` com corrotinas** (recusada pelo usuário).
- **Leitura `suspend` relida depois de cada varredura** (recusada pelo usuário): a T2 não veria o que a vigia (SPEC-051) e os apps confiáveis (SPEC-033) mudassem com ela aberta.
- **Blocos `catch` por tipo, `CoroutineExceptionHandler` ou `catch (expected: Exception)`** (recusados): ver acima. O handler pegaria tudo, e o nome `expected` também.
- **`ZoneId` no construtor** (recusado): ficaria parado no valor da criação. Ouvir `ACTION_TIMEZONE_CHANGED`: sem pedido na especificação.
- **`hilt-navigation-compose`** (recusado): API marcada como deprecated.
- **Turbine** (recusado): a conflação do `StateFlow` torna a sequência frágil, e a leitura em pontos controlados basta.
- **`TapGuardNavHostTest` com Hilt e inventário falso** (recusado pelo usuário): poria grafo e varredura num teste de navegação.

## Risks

- **Exceção fora da lista:** derruba o app. É deliberado, e uma falha conhecida nova entra no predicado com um teste.
- **`flatMapLatest` experimental:** um `@OptIn(ExperimentalCoroutinesApi::class)` no ViewModel. Não é `@Suppress`, e a API é estável na prática desde a 1.4.
- **API 26 no CI:** espera de 60 s. O A54 levou 1,1 s para 109 apps.
- **Data parada** até a próxima mudança de estado, na troca de fuso e na virada da meia-noite.

## Estimativa por arquivo

| Batch | Código | Testes | Margem 25% | Total |
| --- | --- | --- | --- | --- |
| BATCH-01 | `ScanSummary` 35, porta 15, DAO 6, repositório 18, módulo 4, build 3, `LastScanLabel` 35 = 116 | `ScanSummaryTest` 65, `RoomScanRepositoryTest` +75, `DataModuleTest` +5, `LastScanLabelTest` 75 = 220 | 55 | ~390 |
| BATCH-02 | `HomeUiState` 35, `HomeViewModel` 100, `ClockModule` +6, catálogo e build 9 = 150 | `HomeViewModelTest` 230 | 58 | ~440 |
| BATCH-03 | `HomeNavigation` 12, `HomeContent` 185, `toUi()` 8, strings 20 = 225 | `HomeContentTest` 190, `RiskLevelUiTest` 15 = 205 | 51 | ~480 |
| BATCH-04 | `HomeScreen` com estado 18, `TapGuardNavHost` +16, `MainActivity` +2, build `androidTest` +3 = 39 | `TapGuardNavHostTest` ±45, `HomeScreenTest` 75 = 120 | 30 | ~190 |
| **Total** | 530 | 775 | 194 | **~1.500** |

Juntar o BATCH-03 com o BATCH-04 daria ~670. Mesmo sem o instrumentado daria ~575. Ficam quatro batches.

**Emenda 1.4 do contrato (2026-12-08):** cinco batches, reestimados pela base real. O BATCH-03 vira dois: a estrutura do `HomeContent` com um espaço reservado (~330) e o semáforo e as contagens (~260). O BATCH-04 vira BATCH-05 (~250). Total ~1.670. A tabela por batch está no plano.
