# app

Aplicativo Tap Guard: telas, navegação, vigia agendada, notificações e injeção de dependências.

> **Estado (SPEC-030):** Activity com Compose, tema Material 3 claro e escuro, componente de nível e as nove telas da especificação (T1 a T9), ligadas pela navegação provisória (SPEC-003). Desde a SPEC-018, os módulos do Hilt da detecção (`di/`) montam o caso de uso da varredura. Desde a SPEC-030, a **T2 Início** tem dados: o `HomeViewModel` varre ao abrir e por "Verificar agora", e a tela mostra o semáforo da última varredura, as contagens e a data, nos quatro estados. As outras oito telas continuam vazias. Permissões: a lista do `MergedManifestTest` (seção Regras).

## Dependências

- **Módulos:** `core-domain`, `core-detection`, `core-nfc` e `core-data`.
- **Plugins:** `com.android.application` (Kotlin embutido do AGP 9), `org.jetbrains.kotlin.plugin.compose`, `org.jetbrains.kotlin.plugin.serialization`, ktlint e detekt (com a configuração comum `config/detekt/detekt.yml` e, por cima, o `detekt.yml` deste módulo).
- **Bibliotecas:** Compose BOM 2026.09.00 (Material 3), `activity-compose` 1.13.0, `navigation-compose` 2.10.2 (traz o `kotlinx-serialization-core` usado pelas rotas tipadas); desde a SPEC-030, `lifecycle-viewmodel-compose` e `lifecycle-runtime-compose` 2.11.1 e `hilt-lifecycle-viewmodel-compose` 1.4.0 (o `hiltViewModel()` fora do pacote `@Deprecated` do `hilt-navigation-compose`).
- **Testes:** JUnit 4, Robolectric 4.18, `androidx.test:core` 1.7.0 e `ui-test-junit4` (do BOM); desde a SPEC-018, `hilt-android-testing` 2.60.1 (com `kspTest(hilt-compiler)`), `kotlinx-coroutines-test` 1.11.0 e as fixtures do domínio (`testFixtures(project(":core-domain"))`). Em `src/test`, sem aparelho. Desde a SPEC-022, os instrumentados em `src/androidTest`: `androidx.test:runner` 1.7.0, `androidx.test.ext:junit` 1.3.0, JUnit 4, `hilt-android-testing` (com `kspAndroidTest(hilt-compiler)`) e `kotlinx-coroutines-test`; desde a SPEC-030, o Compose BOM, o `ui-test-junit4` e o `espresso-core` 3.7.0 (o 3.5.0 que o `ui-test-junit4` traz chama `InputManager.getInstance`, que não existe mais na API 37).
- **applicationId e namespace:** `io.github.valossa515.tapguard` · minSdk 26 · targetSdk 36 · **compileSdk 37** (ADR-013).

## Estrutura

Pacote base `io.github.valossa515.tapguard`:

| Pacote | Conteúdo |
|--------|----------|
| raiz | `MainActivity` (`@AndroidEntryPoint` desde a SPEC-030): única Activity exportada; só chama `TapGuardTheme { Surface { TapGuardNavHost() } }` |
| `di` | Hilt da detecção (SPEC-018): `DispatcherQualifiers.kt` (`@IoDispatcher`, `@DefaultDispatcher`), `DispatchersModule`, `ClockModule`, `InventoryModule`, `DetectionModule` e `AppIconModule` (SPEC-031) (seção Hilt) |
| `navigation` | `Routes.kt` (rotas `@Serializable`, uma por tela) e `TapGuardNavHost.kt` (o grafo; único lugar que conhece o `NavController`). Os parâmetros `homeScreen` e `scanResultScreen` desenham a T2 e a T3; os padrões são as telas com estado, com os dois `hiltViewModel()` do app (SPEC-030 e SPEC-031). O toque numa linha da T3 abre a T4 com o pacote dela |
| `ui/theme` | `Color.kt` (paleta fixa, inclusive as cores dos níveis) e `Theme.kt` (`TapGuardTheme`: segue claro/escuro do sistema, sem cores dinâmicas; fornece o modo em uso por `LocalTapGuardDarkTheme`) |
| `ui/components` | `RiskLevelUi` (`GREEN`, `YELLOW`, `RED`) e `RiskLevel.toUi()` (um para um, SPEC-030), `riskLevelColors` (função pura) e `RiskLevelIndicator(level, modifier)` (cor + ícone + frase, no modo do `TapGuardTheme` em volta). Ícones dos apps (SPEC-031 BATCH-02, ADR-027): `AppIconLoader` (`fun interface`), `PackageManagerAppIconLoader` (lê e desenha no `@IoDispatcher`; pacote desinstalado vira `null`, o resto sobe) e `CachedAppIconLoader` (4 MiB em bytes, chave pacote e tamanho, para o ViewModel da T3). Linha da T3 (SPEC-031 BATCH-04): `RiskLevelBadge(level, modifier)` (selo com cor, ícone sem descrição e texto curto), `Signal.labelRes()` (rótulo curto de cada sinal; "pode" só em S2, S3, S5 e S8). Explicações da T4 (SPEC-032 BATCH-01): `Signal.explanationRes()` (duas frases curtas por sinal, num recurso só, com os textos aprovados pelo usuário) e `AppIconPlaceholder` (`internal`; quadrado neutro de 40 dp, com o `testTag` `app-icon-placeholder`) |
| `ui/home` | T2 (SPEC-030): `HomeScreen` com estado (`hiltViewModel()` e `collectAsStateWithLifecycle`), `HomeContent` sem estado, `HomeViewModel`, `HomeUiState` e `HomeSummary`, `HomeNavigation` (as quatro saídas) e `lastScanLabel` (hoje, ontem ou a data) |
| `ui` (raiz) | `ExpectedFailure.kt`: `isExpectedFailure()` (`internal`), as falhas que a T2 e a T3 mostram como erro (`SecurityException`, `android.database.SQLException`, `IllegalStateException`, `IllegalArgumentException`; o cancelamento nunca), movido do `HomeViewModel` na SPEC-031 |
| `ui/scanresult` | T3 (SPEC-031): `ScanResultScreen` com estado (`hiltViewModel()` e `collectAsStateWithLifecycle`, BATCH-06),  `ScanResultUiState` (carregando, vazio, conteúdo com o `ScanResult` e erro) e `ScanResultViewModel` (só lê; "Tentar de novo" assina a leitura de novo; `icons` com o cache de 4 MiB, que vive e morre com o ViewModel) e `ScanResultRow` (`internal`, BATCH-04: o ícone pelo `AppIcon` (BATCH-06), o nome, o selo e, só nos amarelos e vermelhos, os motivos juntados por `scan_result_reasons_join` e `scan_result_reasons_join_last`; um nó só para o leitor de tela; o toque passa o pacote) e `ScanResultContent` (BATCH-05, sem estado: carregando, vazio, erro com "Tentar de novo" e o conteúdo num `LazyColumn` com chave pelo pacote; os alertas por cima ou "Nada suspeito encontrado."; o cabeçalho dos verdes como botão, com "recolhida" ou "aberta" para o leitor de tela e uma seta decorativa; os verdes só abaixo dele, com a lista aberta guardada num `rememberSaveable`). |
| `ui/<tela>` | um `{Feature}Screen` vazio por tela: `onboarding`, `appdetail`, `cardtestintro`, `cardtestreading`, `emergency`, `settings`, `alerthistory` |

### Navegação provisória (especificação, seção 10)

| Tela | Rota | Sai para |
|------|------|----------|
| T1 Boas-vindas | `OnboardingRoute` | T2 (a T1 sai da pilha) |
| T2 Início | `HomeRoute` | T3 (por "Ver apps", só com resultado), T5, T7, T8; "Verificar agora" só varre |
| T3 Resultado | `ScanResultRoute` | T4 |
| T4 Detalhe do app | `AppDetailRoute(packageName)` | — |
| T5 Teste do cartão: explicação | `CardTestIntroRoute` | T6 |
| T6 Teste do cartão: leitura e resultado | `CardTestReadingRoute` | T2 existente (sem empilhar outra) |
| T7 Emergência | `EmergencyRoute` | — |
| T8 Configurações | `SettingsRoute` | T9 |
| T9 Histórico de alertas | `AlertHistoryRoute` | T4 |

O app começa sempre na T1, sem persistência. A T3 e a T9 abrem a T4 com o pacote provisório `io.github.valossa515.tapguard.decoy`.

### Níveis

| Nível | Ícone | Frase |
|-------|-------|-------|
| `GREEN` | visto | "Nada suspeito encontrado." |
| `YELLOW` | alerta | "Encontramos apps que merecem atenção." |
| `RED` | erro | "Encontramos um app com perfil de golpe. Veja o que fazer." |

Cada par fundo/texto tem contraste AA (4,5:1) ou melhor, em claro e escuro.

### T2 Início (SPEC-030, ADR-025)

- **Estados:** `Loading` (progresso descrito como "Carregando"), `Empty` ("Ainda não verificamos seu aparelho"), `Content` (semáforo, contagens, data e "Ver apps") e `Error` ("Não conseguimos verificar seu aparelho agora. Tente de novo.", com o resultado anterior quando a falha foi da varredura). Durante a varredura, "Verificando seu aparelho…" aparece por cima do que já está na tela, e "Verificar agora" fica desativado. Fora dela, o lugar do aviso fica reservado (invisível e fora da semântica), e os botões não mudam de lugar quando ela começa (SPEC-031).
- **Contagens:** vermelho e amarelo sempre, com a frase de zero ("Nenhum app…"); a linha verde some no zero; `plurals` com `one` e `other`.
- **Varredura:** `APP_OPEN` uma vez por ViewModel (não na rotação nem na volta de outra tela) e `MANUAL` pelo botão, uma por vez. Só as falhas conhecidas viram erro; o cancelamento é relançado.
- **Testes sem Hilt:** `HomeContentTest` (os quatro estados, o semáforo, as contagens e o modo escuro, no Robolectric), `HomeViewModelTest` (JUnit 4 com falsos à mão), `LastScanLabelTest`, `RiskLevelUiTest` e o `TapGuardNavHostTest`, que abre uma `ComponentActivity` com uma T2 falsa pelo parâmetro `homeScreen`: nenhum teste do Robolectric abre a `MainActivity` nem roda varredura. O Hilt só entra no instrumentado (`HomeScreenTest`).

### T3 Resultado (SPEC-031, ADR-027)

- **Estados:** carregando, vazio ("Ainda não verificamos seu aparelho"), erro com "Tentar de novo" e o conteúdo: os amarelos e os vermelhos por score, e os verdes numa lista recolhida, abaixo de um cabeçalho com a contagem e a seta.
- **Linha:** o ícone, o nome gravado na varredura, o selo do nível ("Perfil de golpe", "Merece atenção" ou "Nada suspeito") e, só nos amarelos e nos vermelhos, os motivos. O toque abre a T4 com o pacote.
- **Ícones:** pedidos só para as linhas compostas, pelo `AppIcon`, ao carregador com o cache de 4 MiB do `ScanResultViewModel`. O quadrado neutro fica enquanto carrega e quando o app foi desinstalado.
- **Testes sem Hilt:** `ScanResultContentTest` (a linha, os estados, a lista recolhida, a restauração e os 300 itens: a janela composta, a rolagem, a mesma linha numa nova emissão e os ícones só das linhas à vista), `ScanResultViewModelTest` e o `TapGuardNavHostTest` com uma T3 falsa. O Hilt só entra no instrumentado (`HomeScreenTest`).

## Provisórios

- **Nome exibido "Tap Guard"** e **ícone de escudo**: o nome em português é decisão em aberto (especificação, seção 13).
- Rótulos de botão que não estão na especificação, marcados como provisórios no `strings.xml`.

## Ícones

Vetores em `src/main/res/drawable`, sem a dependência `material-icons`: `ic_launcher_shield` (`shield`), `ic_level_green` (`check_circle`), `ic_level_yellow` (`warning`) e `ic_level_red` (`error`); desde a SPEC-031, `ic_expand_more` e `ic_expand_less`, a seta do cabeçalho dos verdes da T3 (Material Icons, mesma licença).

**Origem:** [Material Symbols](https://github.com/google/material-design-icons) (estilo Rounded, preenchido), do Google, sob a licença **Apache 2.0**. Arquivos Android do repositório `google/material-design-icons`, commit `10ecc14`. O `android:tint` de tema foi retirado: a cor vem do componente, e no ícone do app vem da cor primária fixa.

## Hilt

`TapGuardApplication` (`@HiltAndroidApp`) é a raiz do grafo e está ligada no manifesto (`android:name`). O banco, os DAOs e o DataStore vêm do `DataModule` do `core-data`, e os repositórios de varreduras e de apps confiáveis do `RepositoryModule`. Nenhuma tela é injetada ainda.

Módulos do `app` (SPEC-018, ADR-023), todos em `SingletonComponent` e sem escopo (tudo é barato e sem estado):

| Módulo | Fornece |
|--------|---------|
| `DispatchersModule` | `@IoDispatcher` = `Dispatchers.IO` (inventário) e `@DefaultDispatcher` = `Dispatchers.Default` (laço de coletores e score) |
| `ClockModule` | `Clock.systemUTC()`, o mesmo para o S6 e para o início e o fim da varredura |
| `InventoryModule` | `AppInventory` = `PackageManagerAppInventory` com `@IoDispatcher`. Separado para o teste ponta a ponta trocá-lo (`@UninstallModules`) |
| `DetectionModule` | `List<SignalCollector>` com os nove coletores (S1 a S9) e o `ScanDevice` = `DefaultScanDevice` com `@DefaultDispatcher` |
| `AppIconModule` | `AppIconLoader` = `PackageManagerAppIconLoader` (`@Binds`, SPEC-031). Sem cache: o cache em bytes é do ViewModel da T3 e morre com a tela |
| `InstalledPackageModule` | `InstalledPackageChecker` = `PackageManagerInstalledPackageChecker` (`@Binds`, SPEC-032): "ainda instalado" para a T4, por `getApplicationEnabledSetting` no `@IoDispatcher` |

- **Conjuntos do S1 dentro do provider:** `InstallSourceCollector(trustedInstallers = TrustedStores.packageNames, knownBankPackages = KnownBanks.apps.map { it.packageName }.toSet(), knownCloneApps = KnownCloneApps.packageNames)`, com argumentos nomeados. Nenhum `Set<String>` entra no grafo: três ligações do mesmo tipo seriam fáceis de trocar. S7 com `KnownWallets.packageNames`, S9 com `KnownBanks.apps`, S6 com o `Clock` do grafo.
- **`@JvmSuppressWildcards`** na lista recebida pelo provider do `ScanDevice` (e no campo do teste): sem ele, o Dagger vê `List<? extends SignalCollector>` e não acha a ligação.
- **Testes:** `DetectionModuleTest` (o grafo, uma classe de cada coletor, os conjuntos do S1 não trocados, as listas do S7 e do S9) e `ScanDeviceEndToEndTest` (grafo real com o inventário trocado por um falso: 300 apps em até 5 s, medidos só na chamada, e um app com os nove sinais em score 100, vermelho). O custo do `PackageManager` em aparelho fica na SPEC-022. Ícones (SPEC-031 BATCH-02): `AppIconModuleTest` (a ligação, que nada injeta antes do BATCH-03), `PackageManagerAppIconLoaderTest` (tamanho, pacote desinstalado, thread de IO e outra exceção subindo) e `CachedAppIconLoaderTest` (mesmo ícone não lido duas vezes, `null` não guardado, 4 MiB em bytes com o mais antigo saindo primeiro). T4 (SPEC-032 BATCH-01): `InstalledPackageModuleTest` (a ligação, que nada injeta antes do BATCH-02), `PackageManagerInstalledPackageCheckerTest` (instalado, ausente como `false` e a leitura pelo dispatcher de IO), `SystemScreensTest` (os dois intents, o lançamento e o aviso sem a tela) e `SignalExplanationTest` (nove explicações distintas, cada uma com duas frases).

## Backup

Nada sai do aparelho por backup (RNF-01):

- `android:allowBackup="false"`;
- `res/xml/data_extraction_rules.xml` (Android 12+): exclui os nove domínios em `<cloud-backup>` e em `<device-transfer>`, porque em alguns aparelhos o `allowBackup` sozinho não desliga a transferência direta entre aparelhos;
- `res/xml/full_backup_content.xml` (Android 11 ou anterior): exclui os nove domínios.

## Regras

- O manifesto nunca declara `android.permission.INTERNET`. O CI falha se ela aparecer.
- A `android.permission.REQUEST_DELETE_PACKAGES` (SPEC-032, ADR-028) abre o diálogo de desinstalar do sistema pela T4 (`ACTION_DELETE`). Sem ela, o sistema recusa o pedido em silêncio desde o targetSdk 28. O app nunca desinstala sozinho: quem confirma é o usuário. As telas do sistema saem de `ui/appdetail/SystemScreens.kt`; num celular sem a tela, aparece "Não foi possível abrir essa tela neste celular." e o app não fecha.
- O `MergedManifestTest` lê o manifesto mesclado e falha se:
  - houver permissão fora da lista explícita, ou a `INTERNET` entrar nela;
  - faltar a `QUERY_ALL_PACKAGES`, a `NFC` ou a `REQUEST_DELETE_PACKAGES`;
  - a `Application` não for a `TapGuardApplication`;
  - houver componente exportado (Activity, serviço, receptor ou provedor) além da `MainActivity` e do `ProfileInstallReceiver`;
  - o backup estiver ligado, ou alguma das duas regras deixar um domínio de fora.
- A ligação das regras de backup no manifesto, que o teste não consegue ler, é conferida pelo passo "Regras de backup no manifesto" do CI.
- Todo texto visível fica em `strings.xml` (RNF-07). O nível nunca é comunicado só por cor (RNF-06).
- Composables podem ter nome em PascalCase: `.editorconfig` (ktlint) e `detekt.yml` (detekt) ignoram a regra de nome de função só para `@Composable`.
- Providers do Hilt (`@Provides`) ficam fora da `LongParameterList` do detekt (`detekt.yml`, SPEC-018): o provider do `ScanDevice` recebe as 6 dependências do que constrói. Uma função comum de 6 parâmetros continua recusada, e `@Suppress` continua proibido.

## Testes instrumentados (SPEC-022)

- **Runner:** `HiltTestRunner` (`src/androidTest/.../HiltTestRunner.kt`, ligado em `testInstrumentationRunner`) sobe o processo com o `HiltTestApplication`, que o `@HiltAndroidTest` exige.
- **`DecoyScanTest`:** o `ScanDevice` do grafo real (inventário real, os nove coletores, o motor e o Room do app) varre o aparelho e confere cada isca do `decoy-app` instalada por `adb install`:
  - os sinais esperados e os proibidos;
  - o nível;
  - o score (com ou sem o S6);
  - o instalador `null` ou `com.android.shell`, com o S1.
  Os valores ficam escritos à mão no `DecoyVariant`. Roda no build de debug, o único com o banco fictício da `lookalike`.
- **`HceCasesTest`** (casos 2 e 3 da #17):
  - o serviço de HCE da `hce` desligado em tempo de execução (`setComponentEnabledSetting` com a permissão do shell adotada, API 29+; o shell não muda componente de app que não é `testOnly`);
  - o app inteiro desligado por `pm disable-user`.

  Nos dois, o S3 continua, e o estado de antes é devolvido num `finally` e conferido.
- **`FullAccessibilityScanTest`:** acrescenta o serviço de acessibilidade da `full` a `enabled_accessibility_services`, sem tirar os outros. Exige S4 e score 100 e devolve a chave ao valor de antes. Sem a `full` no argumento, é ignorado antes de tocar na chave.
- **`DeviceScanTest`** (só no aparelho; o script o deixa fora sem o argumento `testes`):
  - bancos e carteiras da loja verdes;
  - um imitador com o rótulo real de cada banco instalado ganha S9;
  - a primeira varredura em até 5 s.

  O log tem só contagens e tempos.
- **`HomeScreenTest` (SPEC-030, `ui/home`):** a `MainActivity` com o grafo real do Hilt. Passa a T1, espera até 60 s a varredura da abertura terminar e confere a T2 com "hoje" na data e o semáforo não verde com as iscas esperadas; "Ver apps" leva à T3. Na T3 (SPEC-031), cada isca esperada está entre os alertas com "Perfil de golpe", a `lookalike` com "nome parecido com o de um banco", e o toque numa isca abre a T4 com o pacote dela.
- **Ajudante `DecoyScan.kt`:** acha a isca, aplica a regra "contém e nunca" e roda comandos pelo shell da instrumentação.
- **Argumento `decoys`:** variantes esperadas, separadas por vírgula. Ausente: as cinco. Variante fora do argumento: ignorada com o motivo. Esperada e não instalada: falha. Nome desconhecido: falha.
- **Como rodar:** `bash .github/scripts/ponta-a-ponta.sh montar` e `... rodar [variantes] [testes]`, com `INSTALAR=0` para não reinstalar as iscas (runbook › How to Test). O job "Ponta a ponta" do CI roda o mesmo script nas APIs 26, 31 e 34; o roteiro do aparelho está no runbook › "Teste ponta a ponta no aparelho (SPEC-022)".
- **detekt e ktlint:** os dois leem `src/androidTest`. As regras de nome e de número mágico já isentam `**/androidTest/**` pela lista padrão repetida na configuração comum (`config/detekt/detekt.yml`, desde a SPEC-031).

## Comandos

```bash
./gradlew :app:build
./gradlew :app:testDebugUnitTest   # T2 (HomeContent e HomeViewModel), navegação sem Hilt, níveis, tema, cores, manifesto, grafo do Hilt e varredura ponta a ponta (Robolectric)
./gradlew :app:assembleDebug
./gradlew :app:installDebug        # instala no aparelho ou emulador conectado
bash .github/scripts/ponta-a-ponta.sh montar && bash .github/scripts/ponta-a-ponta.sh rodar   # instrumentados com as iscas
```
