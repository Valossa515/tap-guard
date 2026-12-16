# Architecture: SPEC-032 — Detalhe do app (T4)

> Revisão do architect em 2026-12-16 sobre o plano e a spec v1.1 (com as decisões do usuário do mesmo dia). Contrato: `.agent/specs/contracts/spec-032-detalhe-do-app.contract.toon` (v1.1). ADR-028 (`decisions.md`, proposta).
>
> **Emenda 1.1 (2026-12-16, plano aprovado com dois ajustes):**
> 1. **`ON_RESUME`, nunca `ON_START`:** o diálogo "Desinstalar?" do sistema é uma atividade transparente. Com ele aberto, a T4 só pausa, e no retorno vem `ON_RESUME` sem `ON_START`. O efeito vira `ScreenResumedEffect` (BATCH-04), com um teste que pausa e retoma sem parar, e a mutação M16 troca `ON_RESUME` por `ON_START`.
> 2. **Tela do sistema ausente:** o `startSystemScreen` mostra a mensagem curta "Não foi possível abrir essa tela neste celular." (um `Toast` curto) e não fecha o app. Com teste no BATCH-01.
>
> O contrato ganhou o bloco `mutations`, com as mutações de cada batch.

## Summary

A T4 segue o desenho da T3, sem camada nova:
- **A fonte é a porta da T3:** `ScanResultRepository.observeLatestResult()`, a mesma varredura da T2 e da T3.
- **Um ViewModel só de leitura:** o `AppDetailViewModel` recebe o pacote por **injeção assistida** e procura o app nos alertas e nos verdes. Junta a leitura com uma conferência de "ainda instalado", feita a cada volta da T4 ao primeiro plano.
- **Uma tela sem estado testada no Robolectric:** o `AppDetailContent`, mais a `AppDetailScreen` com estado, que só roda pelo padrão de um terceiro parâmetro do `TapGuardNavHost`.
- **As ações só abrem telas do sistema:** por dois intents. O `ACTION_DELETE` exige a `REQUEST_DELETE_PACKAGES` no manifesto do `app` (ADR-028).
- **"Verificar agora" não varre na T4:** o `NavHost` deixa um pedido na entrada da T2 e volta para ela. A T2 o atende pelo mesmo `onScanNowClick`, com a mesma trava do toque duplo.

Nada muda no `core-domain`, no `core-data`, no `core-detection`, no schema, no build nem no CI.

## As nove frases aprovadas (2026-12-16)

| Sinal | Recurso | Texto |
| --- | --- | --- |
| S1 | `signal_untrusted_install_source_explanation` | Foi instalado fora de uma loja de apps confiável. Apps de golpe costumam chegar assim, por um link ou arquivo enviado por mensagem. |
| S2 | `signal_nfc_permission_explanation` | Pode usar o NFC, a aproximação do celular. Apps de golpe usam isso para ler o cartão encostado no aparelho. |
| S3 | `signal_card_emulation_service_explanation` | Pode fazer o celular funcionar como um cartão na maquininha. Golpes usam isso para pagar com o cartão de outra pessoa. |
| S4 | `signal_accessibility_service_enabled_explanation` | Tem a acessibilidade ligada, então pode ver o que aparece na tela e tocar por você. Apps de golpe usam isso para ler senhas e controlar o celular. |
| S5 | `signal_overlay_permission_explanation` | Pode aparecer por cima de outros apps. Golpes usam isso para cobrir o app do banco com uma tela falsa que pede a sua senha. |
| S6 | `signal_recently_installed_explanation` | Foi instalado nos últimos 7 dias. No golpe por aproximação, o app costuma ser usado logo depois de instalado, a pedido de alguém que se passa pelo banco. |
| S7 | `signal_unknown_default_payment_app_explanation` | É o app escolhido para pagar por aproximação neste celular, mas não é uma carteira conhecida. Alguns apps de golpe pedem para ocupar esse lugar. |
| S8 | `signal_sms_permission_explanation` | Pode ler ou receber SMS. Golpes usam isso para pegar os códigos de confirmação que o banco manda por mensagem. |
| S9 | `signal_bank_lookalike_explanation` | Tem o nome parecido com o de um banco, mas não é um dos apps oficiais que o Tap Guard conhece. Apps de golpe se disfarçam assim. |

Cada texto é **um recurso só**, com as duas frases. Assim a explicação de um sinal é um único `Text`: o leitor de tela a lê inteira, e a segunda frase nunca aparece sem a primeira.

## Pattern Analysis

- **Padrões encontrados:**
  - `ScanResultViewModel`: só leitura, `readAttempts` + `flatMapLatest` + `.catch` com `isExpectedFailure()`, `WhileSubscribed(5_000)`;
  - `PackageManagerAppIconLoader` + `AppIconModule`: uma leitura do `PackageManager` no `@IoDispatcher` atrás de uma `fun interface`, com só a exceção estreita virando o caso "ausente";
  - `HomeNavigation` + `homeScreen`/`scanResultScreen` no `TapGuardNavHost`: as saídas num `data class` de lambdas, e a tela com estado só como padrão do parâmetro;
  - `Signal.labelRes()`: `when` exaustivo por sinal em `ui/components`;
  - `MergedManifestTest`: a lista explícita de permissões.
- **Padrão seguido:** o da T3, com um ViewModel, uma tela sem estado, a tela com estado como padrão do parâmetro e o instrumentado no `HomeScreenTest`. O único padrão novo é a injeção assistida do ViewModel, explicada abaixo.

## Layer Decisions

| Camada | Decisão | Justificativa |
| --- | --- | --- |
| `core-domain` | Nada | A busca pelo pacote não é regra de nível. Fica no ViewModel, numa função privada (`alerts + greens`, `firstOrNull`). Pôr no domínio mexeria no módulo com Kover e no README por uma linha |
| `core-data` | Nada | `observeLatestResult()` já dá o app com nível, score e sinais |
| `app` — textos | `Signal.explanationRes()` em `SignalLabel.kt`; 9 recursos `signal_*_explanation`; 6 textos da T4 | Decisão 1 do usuário: a mesma origem dos rótulos |
| `app` — plataforma | `InstalledPackageChecker` (`fun interface`, `suspend fun isInstalled(packageName): Boolean`), `PackageManagerInstalledPackageChecker` e `InstalledPackageModule` (`@Binds`); `SystemScreens.kt` com os dois intents e o lançamento | Mesmo padrão do `AppIconLoader`. Os intents são funções puras, testáveis no Robolectric |
| `app` — estado | `AppDetailUiState` (5 casos) e `AppDetailViewModel` (assistido pelo pacote) | Padrão da T3 |
| `app` — tela | `AppDetailContent` sem estado; `AppDetailActions`; `AppDetailScreen` com estado | ADR-025: tela sem estado no Robolectric |
| `app` — navegação | `appDetailScreen` no `TapGuardNavHost`; o pedido de varredura na entrada da T2; `HomeScanRequest` e o efeito que o atende na `HomeScreen` | Resposta 1 abaixo |
| Manifesto | `REQUEST_DELETE_PACKAGES` no `app/src/main/AndroidManifest.xml`, com comentário | Decisão 2 do usuário; ADR-028 |

## Respostas aos pontos de atenção

### 1. "Verificar agora" na T4: a T2 varre, uma vez só, e nada fica preso na pilha

**Como o pedido chega à T2:**
- O `TapGuardNavHost` passa à T4 um `onScanNowClick` que faz duas coisas, nesta ordem:
  1. `navController.getBackStackEntry<HomeRoute>().savedStateHandle[SCAN_NOW_REQUESTED_KEY] = true`;
  2. `navController.popBackStack<HomeRoute>(inclusive = false)`.
- O `popBackStack` tira a T4 e a T3 (ou a T8 e a T9, no caminho do histórico) e deixa a T2 no topo. **Nada fica preso:** não há `navigate`, e a T2 não é empilhada de novo.
- No `composable<HomeRoute> { entry -> }`, o `NavHost` lê `entry.savedStateHandle.getStateFlow(SCAN_NOW_REQUESTED_KEY, false)` com `collectAsStateWithLifecycle()`. Passa à T2 um `HomeScanRequest(pending, onHandled = { entry.savedStateHandle[KEY] = false })`.
- O `homeScreen` passa a ser `@Composable (HomeNavigation, HomeScanRequest) -> Unit`.
- Na `HomeScreen` com estado, um efeito interno `ScanRequestEffect(request, onScanNow = viewModel::onScanNowClick)` roda `LaunchedEffect` só quando `pending` é verdadeiro: chama `onScanNow()` uma vez e depois `onHandled()`.

**Por que não varre duas vezes:**
- A T2 já está na pilha (a T3 e a T9 só se abrem a partir dela), com o mesmo `HomeViewModel`. Ela não é recriada e não roda o `init` de novo. O pedido vira um `MANUAL` pelo `onScanNowClick`.
- Se a varredura da abertura ainda estiver rodando (a T3 abre durante a varredura), o `startScan` ignora o pedido, porque o `scanJob` está ativo. É a mesma trava do toque duplo, já coberta pelo `HomeViewModelTest`.
- **Morte do processo** entre o pedido e o atendimento: o `savedStateHandle` da entrada sobrevive. O `HomeViewModel` é recriado e roda a `APP_OPEN` no `init`, e o pedido pendente cai na mesma trava. Uma varredura só.
- **Rotação** antes do atendimento: o pedido continua pendente e é atendido uma vez. Depois do `onHandled`, fica `false`.

**Por que não o `SavedStateHandle` do `HomeViewModel`:**
- O `savedStateHandle` de uma `NavBackStackEntry` e o que o Hilt entrega ao ViewModel (`createSavedStateHandle()`, chaveado pelo ViewModel) não são garantidos como o mesmo objeto.
- O padrão documentado da navegação para devolver um valor a uma tela é ler o `savedStateHandle` da entrada na composição. É o que o `NavHost` faz.

**Recusados:**
- **A T4 com o `ScanDevice`:** duplicaria a trava, o indicador e o erro da T2, e a T4 deixaria de ser só leitura;
- **o `HomeViewModel` pego pela entrada da T2 dentro da T4** (`hiltViewModel(homeEntry)`): seria um quarto `hiltViewModel()` composto também no `TapGuardNavHostTest`, que roda sem Hilt;
- **um coordenador de varredura `@Singleton`:** uma camada nova para um caso só;
- **voltar à T2 sem varrer:** o usuário teria de tocar "Verificar agora" de novo.

**Limite registrado:** a T4 de uma notificação (SPEC-053) terá de abrir com a T2 na pilha (pilha sintética), ou `getBackStackEntry<HomeRoute>()` lança `IllegalArgumentException`. Hoje todo caminho até a T4 passa pela T2. O ADR-028 e o KDoc do `NavHost` dizem isso.

### 2. "Ainda instalado" a cada volta ao primeiro plano

**Onde fica:**
- **A leitura:** `PackageManagerInstalledPackageChecker.isInstalled(packageName)`.
  - Lê `packageManager.getApplicationEnabledSetting(packageName)` no `@IoDispatcher`; só o `catch (expected: IllegalArgumentException)` vira `false`.
  - A documentação do Android diz que esse método lança `IllegalArgumentException` "if the named package does not exist", e o Robolectric 4.18 faz o mesmo (conferido no `ShadowApplicationPackageManager` por `javap`: `packageInfos.containsKey` ou lança).
  - **Por que não `getPackageInfo(name, 0)`:** a sobrecarga com `Int` está obsoleta desde a API 33. O `@Suppress("DEPRECATION")` só é permitido no `PackageManagerVersionCompat` do `core-detection` (SKILLS › `@Suppress`), e a ramificação por versão pediria o mesmo `@Suppress`.
  - A `QUERY_ALL_PACKAGES` dá a visibilidade. Nenhuma API obsoleta.
- **O gatilho:** a `AppDetailScreen` com estado usa `LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }` (`lifecycle-runtime-compose`, já no app).
  - O `ON_RESUME` vem também na abertura, então a primeira conferência é a da abertura.
  - O diálogo de desinstalar e a tela de informações tiram a T4 de `RESUMED`, e a volta traz um `ON_RESUME`.
- **No ViewModel:**
  - um `MutableStateFlow<Boolean?>(null)` (`null` quer dizer "ainda não conferido");
  - `onScreenResumed()` lança a conferência no `viewModelScope` e grava o resultado;
  - o `uiState` é `combine(leitura, instalado)`, com esta prioridade:

| Leitura | Instalado | Estado |
| --- | --- | --- |
| ainda não emitiu | qualquer | `Loading` |
| falhou (falha conhecida) | qualquer | `Error` |
| emitiu | `false` | `Uninstalled` (tem prioridade sobre a varredura antiga) |
| `null` ou sem o pacote | `true` ou `null` | `NotInLastScan` |
| com o pacote | `true` ou `null` | `Content(app)` |

  "Ainda não conferido" mostra o conteúdo, para não piscar o `Loading` a cada volta.

**Como entra nos testes:**
- **`AppDetailViewModelTest`** (JUnit 4 na JVM, sem Robolectric: nenhum `LruCache` nem recurso):
  - o falso do `InstalledPackageChecker` tem a resposta trocável e conta as chamadas;
  - casos: nada é conferido antes de `onScreenResumed()`; uma conferência por chamada; `false` dá `Uninstalled` sobre o `Content` e também sobre o `NotInLastScan`; `true` depois de `false` (reinstalado) volta ao `Content`.
- **`PackageManagerInstalledPackageCheckerTest`** (Robolectric): instalado, ausente e a leitura no dispatcher de IO.
  - Outra exceção subindo não é testada: a mutação `catch (expected: RuntimeException)` ou `Exception` é recusada pelo detekt (`allowedExceptionNameRegex: '^$'`, SPEC-031 BATCH-03).
- **O efeito de ciclo de vida** só roda na tela com estado, coberta pelo instrumentado. A conferência à mão no emulador (AC-016) prova o caminho inteiro: desinstalar, voltar e ver "Este app não está mais instalado.".

**Desinstalado com a T4 aberta, sem sair dela** (por `adb`, por outro usuário ou por outro app):
- Não há `ON_RESUME`, então a T4 continua com o `Content` até a próxima volta ao primeiro plano.
- Se o usuário tocar "Desinstalar" nesse meio-tempo, o sistema mostra a própria mensagem de app não encontrado, e na volta a T4 passa a `Uninstalled`.
- **Recusado:** escutar `ACTION_PACKAGE_REMOVED` com um receptor em tempo de execução. Seria um receptor e um estado a mais para um caso raro, e a §8 já trata receptores de pacote como complemento da vigia (SPEC-051).

### 3. A ação "marcar como confiável" para a SPEC-033

- **As saídas da T4** num `data class AppDetailActions`:
  - `onUninstallClick: (String) -> Unit`;
  - `onOpenSettingsClick: (String) -> Unit`;
  - `onScanNowClick: () -> Unit`;
  - `onTrustClick: ((String) -> Unit)? = null`.
- **No `AppDetailContent`:** o botão "Marcar como confiável" (`app_detail_trust`, `TextButton`, abaixo dos outros dois) **já existe na SPEC-032**, mas só aparece com `onTrustClick != null`.
  - A `AppDetailScreen` da SPEC-032 passa `null`, então na tela de verdade o botão não aparece até a SPEC-033.
  - **A SPEC-033 só passa a ação:** a `AppDetailScreen` dela entrega o lambda do ViewModel. Nada muda no `AppDetailContent`, no `appDetailScreen` do `NavHost` nem nos testes da navegação.
  - **Dois casos no `AppDetailContentTest`:** sem `onTrustClick`, nenhum botão de confiável; com `onTrustClick`, o botão aparece e entrega o pacote. O segundo é o caminho que a SPEC-033 vai usar, e já fica provado aqui.
  - O texto existe no `strings.xml` e é usado pelo código. O lint não o acusa como recurso sem uso.
- **Recusado:** deixar a SPEC-033 desenhar o botão. Ela mexeria na tela sem estado e nos testes dela, o contrário de "só passar a ação".
- **Por que um campo anulável, e não um `Boolean` mais um lambda:** um estado só, sem combinação inválida (botão visível sem ação).

### 4. A estimativa, com os fatores reais da SPEC-031

Mesma regra da reestimativa da SPEC-031: o fator real sobre a estimativa crua por arquivo, sem margem à parte. Código ×1,48 e testes de ViewModel e de adaptador do Android ×1,57. Compose ×1,3: a SPEC-031 deu ~25 linhas por caso de tela, com as funções auxiliares. `strings.xml` e o manifesto sem fator.

| Batch | Código (cru → real) | Testes (cru → real) | Total |
| --- | --- | --- | --- |
| BATCH-01 frases e plataforma | `explanationRes` 14 → 21; 9 textos; verificador, implementação e módulo 47 → 70; `SystemScreens.kt` 25 → 37; manifesto 6 = **143** | frases 25 → 39; verificador 45 → 71; módulo 20 → 31; intents 50 → 79; `MergedManifestTest` 8 → 12 = **232** | **~375** |
| BATCH-02 estado | `AppDetailUiState` 25 + ViewModel 70 = 95 → **141** | `AppDetailViewModelTest` (13 casos) 170 → **267** | **~408** |
| BATCH-03 conteúdo | `AppDetailContent` 100 → 148; 4 textos e a remoção do "Pacote" = **152** | `AppDetailContentTest` (9 casos) 175 → **228** | **~380** |
| BATCH-04 ações e ligação | botões (com o de confiável condicional) e `AppDetailActions` 36 → 53; tela com estado 30 → 44; `NavHost` 25 → 37; `HomeScanRequest` e efeito 25 → 37; 3 textos = **174** | conteúdo +4 casos 75 → 98; navegação 46 → 60; efeito da T2 38 → 50; instrumentado 38 → 50 = **258** | **~430** |
| **Total** | **~610** | **~985** | **~1.595, arredondado para 1.600** |

**Contra o plano (~1.300):** 23% a mais. O plano contou cerca de 200 linhas de testes a menos, porque:
- o `AppDetailViewModelTest` tem 13 casos, e não 9, por causa do "instalado";
- há o teste do módulo do Hilt (o Dagger só valida as ligações alcançadas, e nada injeta o verificador antes do BATCH-02, como o `AppIconModuleTest`);
- há o teste do efeito do pedido de varredura da T2, que o plano não tinha.

**Os quatro batches ficam, e nenhum chega a 500:**
- o maior, o BATCH-04 (~430), tem ~70 linhas de folga, e o BATCH-02 (~408), ~90;
- os testes de ViewModel da SPEC-031 ficaram 14% **abaixo** do fator.

**Corte de reserva:** se o BATCH-02 passar de 470 no meio, a conferência de "instalado" (o `onScreenResumed` e 4 casos, ~90 linhas) vai para o BATCH-03 (~380, que ficaria em ~470), e não para o BATCH-04, já o maior. A `feature.estimate-lines` passa a **1600** (emenda 1.2 da spec).

## Dependencies

- **Reusing:**
  - `ScanResultRepository`, `ScanResult`, `ResultApp`, `RiskResult`, `RiskLevel`, `Signal`;
  - `isExpectedFailure()`;
  - `AppIconLoader`, `AppIcon`, `RiskLevelBadge`, `toUi()`, `labelRes()`;
  - `IoDispatcher`;
  - `HomeViewModel.onScanNowClick` (sem mudança);
  - `TapGuardNavHost`, `AppDetailRoute`, `HomeRoute`;
  - `HomeScreenTest` e `DecoyVariant`;
  - `lifecycle-runtime-compose` (`LifecycleEventEffect`, `collectAsStateWithLifecycle`);
  - `hilt-lifecycle-viewmodel-compose` 1.4.0: `hiltViewModel<VM, VMF>(creationCallback = …)`, conferido por `javap` no `HiltViewModelKt`;
  - Hilt 2.60.1, com `@HiltViewModel(assistedFactory = …)` e `@AssistedInject`.
- **New:** nenhuma biblioteca. Uma permissão de manifesto (ADR-028).

**Injeção assistida, e não `SavedStateHandle.toRoute()`:**
- O pacote entra no construtor (`@Assisted packageName: String`), e a `AppDetailScreen(packageName, …)` mantém a assinatura de hoje.
- O teste cria o ViewModel com o pacote direto, sem `SavedStateHandle` nem o decodificador de rota da navegação.
- O padrão é novo no projeto: o SKILLS e o ADR-028 o registram como o jeito de passar um argumento de rota a um ViewModel.

## Database Changes

Nenhuma.

## Test Strategy Rationale

- **JUnit 4 na JVM, sem Robolectric, no `AppDetailViewModelTest`:**
  - o ViewModel não cria `LruCache` nem lê recurso;
  - os falsos são escritos à mão (porta, verificador e carregador de ícones que devolve `null`);
  - `SQLiteException` se constrói na JVM (SKILLS).
  - É o padrão do `HomeViewModelTest`.
- **Robolectric** para o verificador, os intents (`shadowOf(activity).nextStartedActivity`; com `ShadowApplication.checkActivities(true)` o lançamento sem atividade não quebra a tela), as frases (recursos), o `MergedManifestTest`, o conteúdo, o efeito da T2 e a navegação.
- **Frases exatas** só no `AppDetailContentTest` (os nove textos escritos à mão) e no instrumentado (os da isca). O `SignalExplanationTest` confere a estrutura:
  - nove recursos distintos;
  - nenhum igual ao rótulo curto;
  - cada um com duas frases (um ". " no meio e o "." no fim).
- **Navegação:** o `TapGuardNavHostTest` captura o `NavHostController` criado no `setContent` (`rememberNavController()` passado ao `navController`), sem o `navigation-testing`. Confere a pilha (`currentBackStack`) depois do "Verificar agora": a T2 no topo, sem a T3 nem a T4, e o pedido pendente entregue à T2 falsa.
- **Fora dos testes automáticos:**
  - o diálogo do sistema e a tela de informações reais (precisariam do UiAutomator ou do `espresso-intents`, bibliotecas novas);
  - o `ON_RESUME` real.

  Ficam na conferência à mão no emulador (AC-016) e no runbook.

## Trade-offs & Alternatives Considered

- **A busca pelo pacote no domínio** (`ScanResult.find`): recusada por ora. É uma linha e não é regra. A T9 (SPEC-053) pode movê-la se precisar.
- **Cache de ícone na T4:** recusado. Um ícone só; a T3, com o cache dela, continua na pilha.
- **Um `Error` com "Tentar de novo" para a conferência de "instalado":** recusado. A leitura só tem a falha estreita; qualquer outra é defeito e sobe, como no carregador de ícones.
- **`ActivityNotFoundException`:** captura estreita (`catch (expected: ActivityNotFoundException)`) no `startSystemScreen`, que mostra "Não foi possível abrir essa tela neste celular." num `Toast` curto (emenda 1.1). As duas atividades são do sistema e existem nos aparelhos certificados, mas um aparelho sem elas fecharia o app. O `Toast` dispensa um `Scaffold` com `SnackbarHost` só para isso. Testado com `checkActivities(true)` e o `ShadowToast`.

## Risks

- **`getBackStackEntry<HomeRoute>()` sem a T2 na pilha:** não acontece hoje. A SPEC-053 abre a T4 pela notificação com pilha sintética. Registrado no ADR-028 e no KDoc.
- **Silêncio do desinstalar sem a permissão:** o `MergedManifestTest` exige a `REQUEST_DELETE_PACKAGES`.
- **Página da Play lida pela metade:** ressalva no ADR-028; a conferência final é o formulário do Play Console na publicação.
- **BATCH-02 perto de 500:** tem o corte de reserva acima.
- **`getApplicationEnabledSetting` num fabricante que lance outra exceção para um pacote ausente:** sobe e quebra a tela, como no carregador de ícones. A conferência à mão no emulador e o roteiro do aparelho (sem desinstalar nada do A54) olham o caminho feliz.
