# Architecture: SPEC-031 — Tela de resultado (T3)

> Revisão do architect em 2026-12-11 sobre o plano v1.0, com as decisões do usuário Q1 a Q5. Contrato: `.agent/specs/contracts/spec-031-tela-de-resultado.contract.toon` (v1.0). Spec FT-031 v1.1 e aceite v1.1.

## Resumo

A T3 segue o desenho da T2 (ADR-025):
- **`core-domain`:** um tipo puro com a separação e a ordem dos apps;
- **`core-data`:** uma porta de observação, implementada pelo `RoomScanRepository` sobre uma `@Relation` do Room;
- **`app`:** um `@HiltViewModel` que só observa e lê de novo no "Tentar de novo", uma tela sem estado testada no Robolectric sem Hilt e a tela com estado ligada pelo parâmetro `scanResultScreen` do `TapGuardNavHost`.

Os ícones dos apps vêm de um carregador no `app`. O cache em bytes pertence ao ViewModel da T3 e morre com ele.

São **quatro batches, ~1.570 linhas**, contra ~1.900 no plano v1.0.

## Respostas às perguntas do usuário

### 1. Tamanho: de ~1.900 para ~1.570, em quatro batches

**Reaproveitado da SPEC-030:**

| O quê | Como |
| --- | --- |
| Predicado de erro | Sai do `HomeViewModel` para `ui/ExpectedFailure.kt` (`internal`), usado pelos dois ViewModels. O `HomeViewModelTest` não muda e continua cobrindo o predicado pela T2 |
| Nova observação depois de falha | O mesmo padrão do `HomeViewModel`: `readAttempts` + `flatMapLatest` + `.catch` com o predicado. O gatilho é o "Tentar de novo", não o fim da varredura. **Não extraio um helper genérico:** mudaria o `HomeViewModel` em mais linhas do que pouparia na T3 |
| Falso do repositório | A forma do `FakeSummaries` (`MutableStateFlow<Result<T>?>` e um `flow` que relança a falha a cada assinatura, como o Room), escrita de novo com ~15 linhas no teste novo |
| Funções auxiliares dos testes de Compose | A forma de `show`, `assertExists` e `assertDoesNotExist`, copiada no teste novo (~20 linhas). **Não extraio para um arquivo comum:** mexeria no `HomeContentTest`, estável, com mais linhas de diferença do que poupa |
| Tela sem estado + parâmetro de navegação | O `HomeContent` e o `homeScreen` como modelo: `ScanResultContent` e `scanResultScreen` |
| Teste instrumentado | Um teste novo **dentro do `HomeScreenTest`**, reaproveitando o `openHomeAfterAppOpenScan()`; cerca de 55 linhas contra 90 numa classe nova |
| Textos e componentes | "Carregando", "Ainda não verificamos seu aparelho", "Nada suspeito encontrado.", o `plurals` `home_count_green`, o `riskLevelColors`, os ícones de nível (o `iconRes()` do `RiskLevelIndicator` passa de `private` a `internal`) |
| Consulta | O `observeLatestFinished` já existe; a `@Relation` usa a mesma cláusula |

**O ViewModel (era ~470, agora ~325 sem os ícones):**
- A margem de 63% veio de um ViewModel com varredura presa num `CompletableDeferred`, toque duplo, relógio e fuso. A T3 não tem nada disso.
- O código fica em cerca de 50 linhas, mais o estado (20) e o predicado movido (28 linhas de diferença: 15 novas e 12 tiradas do `HomeViewModel`, mais um import).
- O teste tem 8 casos curtos (cerca de 12 linhas cada, mais 60 de preparo, falso e dados), ~165 linhas, com **32%** de margem. Os 25% padrão seriam pouco para um teste de corrotinas; os 63% eram do caso com varredura.

**Base real por arquivo** (linhas por caso dos testes da SPEC-030, mais a preparação):
- Domínio: o `ScanSummaryTest` dá cerca de 10 linhas por caso.
- Repositório: os 7 casos do resumo no `RoomScanRepositoryTest` têm cerca de 15 linhas cada, com os helpers `scanned` e `report` reaproveitados.
- Compose: o `HomeContentTest` tem 16,5 linhas por caso com os helpers; sem eles, cerca de 13.

**Quatro batches:**

| Batch | Escopo | Código | Testes | Margem | Total |
| --- | --- | --- | --- | --- | --- |
| BATCH-01 | Domínio e dados | 95 | 185 | 46 (25%) | **~330** |
| BATCH-02 | Estado da T3 e carregador de ícones | 161 | 210 | 64 (32% no ViewModel, 25% no carregador) | **~435** |
| BATCH-03 | Tela sem estado | 200 | 196 | 63 (32%) | **~460** |
| BATCH-04 | Cache dos ícones, ligação, 300 itens, T2, ponta a ponta e C-10 | 81 | 205 | 64 (25% no cache, 32% no resto) | **~350** |
| **Total** | | **537** | **796** | **237** | **~1.570** |

A tabela por arquivo está em "Estimativa por arquivo". O mais apertado é o BATCH-03 (~460). Se ele passar de 500 no meio, o corte natural já existe: a lista recolhida dos verdes e os seus três casos (~90 linhas com a margem) vão para o BATCH-04, que fica em ~440.

### 2. Ícones: app desinstalado, cache e memória

- **Pacote desinstalado sem `SwallowedException` e sem `@Suppress`:**
  - `try { packageManager.getApplicationIcon(packageName) } catch (expected: PackageManager.NameNotFoundException) { return null }`.
  - O nome `expected` está na `allowedExceptionNameRegex` padrão do detekt (`_|(ignore|expected).*`). É o mesmo precedente de produção do `PackageManagerAppInventory` (SPEC-011, `catch (expected: PackageManager.NameNotFoundException)`).
  - O ADR-025 recusou o `expected` para pegar `RuntimeException` porque isso pegaria tudo. Aqui o tipo é **um só e estreito**: só "o pacote não existe mais". Qualquer outra exceção do `PackageManager` sobe e é um defeito, como na SPEC-030.
  - **Recusados:**
    - `runCatching` (pega tudo, inclusive o cancelamento);
    - consultar a lista de pacotes antes (custo, e uma corrida com a desinstalação);
    - uma isenção no `detekt.yml` (desnecessária).
- **O ícone genérico é da tela, não do carregador:** o carregador devolve `null`, e o `AppIcon` mostra o mesmo espaço neutro (um quadrado arredondado na cor `surfaceVariant`) enquanto carrega e quando não há ícone. Sem drawable novo e sem `material-icons`.
- **Cache em bytes, não em itens:** o tamanho de um ícone depende da densidade da tela. Um ícone de 40 dp tem 40 px em mdpi (6,4 KB) e 160 px em xxxhdpi (100 KB), 16 vezes mais memória para o mesmo número de itens.
  - `android.util.LruCache` com `sizeOf` = `bitmap.byteCount` e limite de **4 MiB**.
  - Isso dá cerca de 72 ícones em xxhdpi (120 px, ~58 KB) e 41 em xxxhdpi: de quatro a sete telas de linhas, o bastante para rolar para trás sem recarregar.
  - A chave é o pacote mais o tamanho em px: a troca de tamanho de tela é uma mudança de configuração, e o ViewModel sobrevive a ela.
- **A memória quando a tela sai:**
  - O cache é um campo do `ScanResultViewModel` (`CachedAppIconLoader` em volta do carregador).
  - Ao ir da T3 para a T4, a entrada da T3 fica na pilha, e o cache também (no máximo 4 MiB), então a volta é instantânea.
  - Ao voltar para a T2, a entrada da T3 sai da pilha, o ViewModel é destruído, e o cache fica sem referência para o coletor de lixo. Nada fica preso no processo.
  - **Recusados:**
    - um cache `@Singleton` (ficaria até o processo morrer, ou pediria `onTrimMemory`);
    - um `remember` na tela (perderia o cache na rotação e na ida à T4).
- **Custo:**
  - Só as linhas compostas pedem ícone: umas 10 na tela, mais o `prefetch` do `LazyColumn`.
  - O desenho é feito no `IoDispatcher`: `Bitmap.createBitmap` no tamanho da linha, `Canvas`, `setBounds` e `draw`. Ícone adaptativo inclusive. Um `Drawable` sem `View` pode ser desenhado fora da thread principal.
  - O tempo por ícone no A54 se mede no BATCH-04, como registro.

### 3. A ordem como função pura do `core-domain`

- **Não depende de texto localizado nem do idioma do aparelho:**
  - A comparação não usa `Locale.getDefault()`, `Collator` nem recurso nenhum.
  - A chave do nome é `label.lowercase()` (o `lowercase()` do Kotlin usa `Locale.ROOT`), depois `Normalizer.normalize(_, NFD)` e a retirada das marcas `\p{Mn}`. Assim "Banco", "Ágil" e "agenda" ficam na ordem "agenda", "Ágil", "Banco", com o acento e a caixa ignorados, como um leitor de português espera. Uma comparação crua poria "Banco" antes de "agenda" e "Ágil" depois de "Zoom".
  - O `java.text.Normalizer` é do JDK: o `core-domain` continua sem dependência e sem Android. A NFD é definida pelo Unicode, então dá o mesmo resultado na JVM dos testes e no ART.
- **O nome vem do sistema, já gravado:**
  - O `app_snapshot.label` é o `loadLabel` da hora da varredura, no idioma que o aparelho tinha.
  - A função não localiza nada: ordena o dado que recebe. Duas varreduras em idiomas diferentes podem ter rótulos diferentes, e a ordem segue o rótulo gravado. É o comportamento certo.
- **Ordem total, garantida e não suposta:**
  - **Alertas:** score decrescente, depois a chave do nome, depois o nome cru (`compareTo` ordinal, separa "banco" de "Banco"), depois o pacote.
  - **Verdes:** as mesmas três chaves do nome, sem o score.
  - O pacote é único na varredura (chave `scanId` + `packageName`), e o `ScanResult` **confere isso**: pacote repetido lança `IllegalArgumentException`, com mensagem fixa.
  - Dois apps distintos nunca comparam iguais, e o `sortedWith` (estável) dá a mesma ordem para qualquer ordem de entrada. O teste embaralha a entrada e confere.
  - A `IllegalArgumentException` está na lista de falhas conhecidas, então uma linha repetida (impossível pelo schema) vira `Error` e não derruba o app.

### 4. A C-10 no release assinado com a chave de debug

- **Nada muda no build nem no CI:**
  - nenhum `signingConfig` no `app/build.gradle.kts`;
  - nenhuma mudança no `ci.yml` nem no `ponta-a-ponta.sh`;
  - o CI continua montando o `app-release-unsigned.apk` e conferindo, pelo dex, que o banco fictício não está nele.
- **A assinatura é um passo local e manual:**
  - o `apksigner` do build-tools 36.0.0 do SDK local, com a chave de debug que o AGP gerou em `%USERPROFILE%\.android\debug.keystore` (alias `androiddebugkey`, senha padrão `android`);
  - a entrada é `app/build/outputs/apk/release/app-release-unsigned.apk`;
  - **a saída vai para o scratchpad da sessão, fora do repositório**. O `app/build` já está no `.gitignore`.
- **O APK assinado não sai da máquina:**
  - ele só é instalado por `adb` no emulador local;
  - não entra em commit, PR, issue, artefato do CI nem upload;
  - é apagado depois da conferência.
  - Com a chave de debug, ele não se passa por um release de verdade: nenhuma chave de release existe ainda.
- **Os passos:**
  1. `adb uninstall` do app de debug, para não misturar o banco;
  2. instalar o release assinado e a `lookalike` de debug;
  3. abrir o app, passar a T1 e ir à T3 por "Ver apps";
  4. guardar o `uiautomator dump`, também no scratchpad.

  Antes do emulador, peço ao usuário para desligar a depuração sem fio do A54 (protocolo do aparelho).
- **O que se confere:** a linha "Banco Tap Guard Teste" diz "Instalado fora da loja, pode usar NFC e instalado há poucos dias", sem "nome parecido com o de um banco". O nível não é conferido.

## Análise de padrões (três exemplos ou mais)

| Padrão | Exemplos no código | Seguido em |
| --- | --- | --- |
| Tipo do domínio com construtor privado, fábrica `invoke` e cópias imutáveis | `ScanReport`, `RiskResult`, `InstalledApp` | `ScanResult` |
| Porta de observação no `core-data`, implementada pelo `RoomScanRepository` e ligada por `@Binds` | `ScanSummaryRepository`, `ScanRepository`, `TrustedAppRepository` no `RepositoryModule` | `ScanResultRepository` |
| ViewModel com `StateFlow`, `stateIn(WhileSubscribed(5_000))` e captura só pelo predicado | `HomeViewModel` | `ScanResultViewModel` |
| Tela sem estado testada no Robolectric sem Hilt e tela com estado só no padrão do parâmetro do `NavHost` | `HomeContent`, `HomeScreen`, `homeScreen` | `ScanResultContent`, `ScanResultScreen`, `scanResultScreen` |
| `catch (expected: NameNotFoundException)` | `PackageManagerAppInventory` (três `expected`) | `PackageManagerAppIconLoader` |
| Componente da interface em `ui/components` com `@StringRes` por `when` exaustivo | `RiskLevelIndicator`, `RiskLevelUi.toUi()` | `RiskLevelBadge`, `Signal.labelRes()` |

## Decisões por camada

| Módulo | Decisão | Motivo |
| --- | --- | --- |
| `core-domain` | `ResultApp(packageName, label, risk: RiskResult)` e `ScanResult` (`alerts`, `greens`), com a fábrica `ScanResult(apps)` que confere pacote único, separa pelo nível e ordena (resposta 3) | Separar por nível é regra de nível (BR-002). O `RiskResult` já valida o score (0 a 100) e copia os sinais. Sem dependência nova |
| `core-data` | `ScanRunWithApps` (`@Embedded` + `@Relation`), `ScanRunDao.observeLatestFinishedWithApps()` com `@Transaction`, e a porta `ScanResultRepository.observeLatestResult(): Flow<ScanResult?>` no `RoomScanRepository`. O mapeamento usa `RiskLevel.valueOf` e `signalsFromBitMask`, e nível desconhecido ou máscara inválida lançam `IllegalArgumentException` dentro do fluxo | **`observeLatestResult` e não `observeLatest`:** as duas portas são da mesma classe, e duas funções com a mesma assinatura e retornos diferentes não compilam. **`@Relation` numa `@Transaction`:** lê a linha e os snapshots dela de forma coerente, numa consulta só, e o fluxo observa as duas tabelas. **Recusado:** `observeLatestFinished().flatMapLatest { snapshots(id) }`, duas leituras sem transação. A classe da relação não é `@Entity`: o schema e o `1.json` não mudam |
| `app`, estado | `ui/ExpectedFailure.kt` (`internal fun Throwable.isExpectedFailure()`, movido sem mudar); `ScanResultUiState` (`Loading`, `Empty`, `Content(result: ScanResult)`, `Error`); `ScanResultViewModel(results, iconLoader)` com `readAttempts`, `flatMapLatest`, `.catch`, `stateIn`, `onRetryClick()` e `val icons` | Resposta 1. `Error` sem resultado anterior: a T3 não varre, então uma falha é sempre de leitura |
| `app`, ícones | `fun interface AppIconLoader { suspend fun load(packageName: String, sizePx: Int): ImageBitmap? }` em `ui/components`; `PackageManagerAppIconLoader` (`@Inject`, `@ApplicationContext`, `@IoDispatcher`); `AppIconModule` com `@Binds`; no BATCH-04, o `CachedAppIconLoader` e o `AppIcon` (`produceState` pelo pacote e o tamanho) | Resposta 2. Em `ui/components`, porque a T4 (SPEC-032) mostra o mesmo ícone. A `fun interface` deixa os testes passarem um lambda |
| `app`, tela | `ScanResultContent(uiState, onAppClick: (String) -> Unit, onRetryClick, modifier, listState)`, com um `LazyColumn` só. As chaves são o pacote nas linhas e `"header:greens"` e `"message:no-alerts"` nos outros itens (pacote nunca tem `:`). O `contentType` é `app`, `header` ou `message`. A lista dos verdes usa `rememberSaveable` | BR-012, BR-009 |
| `app`, componentes | `RiskLevelBadge`: o ícone do nível sem descrição, porque o texto curto já diz o nível e o leitor de tela não repetiria "Nível vermelho, Perfil de golpe"; cor e texto. `Signal.labelRes()` em `ui/components/SignalLabel.kt` | Q1: os rótulos ficam onde a SPEC-032 os reaproveita. O RNF-06 continua: cor, ícone e texto na tela |
| `app`, frase dos motivos | Os rótulos na ordem de `Signal.entries` (S1 a S9), juntados por dois recursos: `scan_result_reasons_join` ("%1$s, %2$s") e `scan_result_reasons_join_last` ("%1$s e %2$s"), com a primeira letra maiúscula. O texto não é cortado | **Recursos e não `ListFormatter`:** o `ListFormatter` seguiria o idioma do aparelho e daria "a, b, and c" com rótulos em português num aparelho em inglês. Os recursos traduzem junto com os rótulos (RNF-07) |
| `app`, navegação | `scanResultScreen: @Composable ((String) -> Unit) -> Unit = { ScanResultScreen(onAppClick = it) }`. A T3 navega para `AppDetailRoute(packageName)`. O item provisório e o `scan_result_provisional_app` saem; o `PROVISIONAL_PACKAGE_NAME` fica para a T9 | O mesmo padrão do `homeScreen`. Os dois `hiltViewModel()` do app ficam só nos padrões |
| `app`, T2 | O lugar do indicador fica sempre ocupado. Sem varredura, a mesma `Row` tem um `Box` de 24 dp no lugar do progresso e o mesmo `Text` com `alpha(0f)`, com `clearAndSetSemantics {}` na linha. As duas formas medem o mesmo em qualquer tamanho de fonte | Q4. **Recusados:** <br>• o indicador dentro do botão (o texto do botão mudaria, e os testes da SPEC-030 procuram "Verificar agora" durante a varredura); <br>• altura fixa em dp (corta com fonte grande); <br>• o progresso invisível girando (animação infinita sem uso). <br>Sem varredura, o leitor de tela não acha o texto nem o progresso, e os testes da SPEC-030 continuam valendo (`assertDoesNotExist(SCANNING)`, `assertProgressCount(0)`). Custo: uma linha vazia acima de "Verificar agora" fora da varredura |

## Dependências

- **Reaproveitadas:**
  - `RiskResult`, `RiskLevel`, `Signal`, `signalsFromBitMask`, `unmodifiableCopy` e `aRiskResult` (`testFixtures`);
  - `RoomScanRepository`, `ScanRunDao`, `AppSnapshotEntity` e `RepositoryModule`;
  - `IoDispatcher`, `RiskLevelIndicator` (`iconRes`) e `riskLevelColors`;
  - `TapGuardNavHost`, `AppDetailRoute`, `HomeScreenTest` e `DecoyVariant`;
  - `lifecycle-*` e `hilt-lifecycle-viewmodel-compose` (SPEC-030).
- **Novas:** nenhuma. `android.util.LruCache` e `java.text.Normalizer` são da plataforma e do JDK.

## Banco

Sem mudança de schema. O `ScanRunWithApps` não é `@Entity`. A relação lê o `app_snapshot` pelo `scanId`, o prefixo da chave primária composta, então não precisa de índice novo. O `1.json` fica igual e é conferido por `git diff` no review.

## Estratégia de testes, com o motivo

- **`ScanResultTest` (JUnit 5, Kover):** a ordem e a separação ficam todas aqui. A tela e o ViewModel recebem o `ScanResult` pronto e não testam a ordem de novo.
- **`RoomScanRepositoryTest` (Room em memória):**
  - o mapeamento, inclusive os sinais pela máscara;
  - `null` contra a lista vazia;
  - a nova emissão a cada gravação;
  - a falha no fluxo.

  Não há teste do DAO separado: a relação só tem sentido com o mapeamento.
- **`ScanResultViewModelTest` (JUnit 4):** estados, erro, "Tentar de novo" e cancelamento. Sem Robolectric, como o `HomeViewModelTest`.
- **`PackageManagerAppIconLoaderTest` e `CachedAppIconLoaderTest` (Robolectric):** o `ShadowPackageManager` instala um pacote com ícone, e o `ImageBitmap` precisa do `Bitmap`.
- **`ScanResultContentTest` (Robolectric + Compose, sem Hilt):** os estados, as linhas e a lista recolhida (BATCH-03). Os 300 itens e os ícones vêm no BATCH-04, com o `listState` passado para conferir a chave estável.
- **`TapGuardNavHostTest`:** a T3 falsa e o toque levando à T4 com o pacote.
- **`HomeContentTest` +1:** as posições dos botões com e sem varredura (`getUnclippedBoundsInRoot`).
- **`HomeScreenTest` +1 (instrumentado):** a T3 com as iscas, no job "Ponta a ponta".
- **Fora dos testes automáticos:**
  - a C-10 (à mão, resposta 4);
  - a medida de `gfxinfo` e dos ícones no A54 (registro, Q5);
  - o `@Binds` do `AppIconModule` (o Dagger valida na compilação);
  - a `ScanResultScreen` com estado no Robolectric (só o instrumentado);
  - a linguagem (grep no review: nenhum "S1" a "S9", "HCE", "APDU" nem "score" em `strings.xml`).

## Estimativa por arquivo

| Batch | Arquivo | Linhas |
| --- | --- | --- |
| 01 | `ResultApp.kt` 10 · `ScanResult.kt` 35 | 45 |
| 01 | `ScanRunWithApps.kt` 15 · `ScanRunDao` +5 · `ScanResultRepository.kt` 12 · `RoomScanRepository` +15 · `RepositoryModule` +3 | 50 |
| 01 | `ScanResultTest` 8 casos 85 · `RoomScanRepositoryTest` +6 casos 90 · `DataModuleTest` +1 10 | 185 (+46) |
| 02 | `ExpectedFailure.kt` 15 · `HomeViewModel` −12 +1 · `ScanResultUiState.kt` 20 · `ScanResultViewModel.kt` 50 | 98 |
| 02 | `AppIconLoader.kt` 10 · `PackageManagerAppIconLoader.kt` 38 · `AppIconModule.kt` 15 | 63 |
| 02 | `ScanResultViewModelTest` 8 casos 165 · `PackageManagerAppIconLoaderTest` 2 casos 45 | 210 (+53 +11) |
| 03 | `ScanResultScreen.kt` (conteúdo, linha, lista recolhida, motivos) 150 · `RiskLevelBadge.kt` 22 · `SignalLabel.kt` 18 · `AppIcon.kt` (só o espaço neutro) 8 · `RiskLevelIndicator` ±2 | 200 (com os textos) |
| 03 | `ScanResultContentTest` 12 casos | 196 (+63) |
| 04 | `AppIcon` +12 · `CachedAppIconLoader.kt` 24 · `ScanResultViewModel` +2 · `ScanResultScreen` com estado +18 · `TapGuardNavHost` +10 · `HomeScreen` (T2) +15 | 81 |
| 04 | `CachedAppIconLoaderTest` 2 casos 30 · `ScanResultContentTest` +4 casos 60 · `TapGuardNavHostTest` ±30 · `HomeContentTest` +1 30 · `HomeScreenTest` +1 55 | 205 (+64) |

Os textos novos em `strings.xml` (~22 linhas: três selos, nove rótulos, dois padrões de junção, erro, tentar de novo, recolhida e aberta) estão no BATCH-03. A saída do `scan_result_provisional_app` está no BATCH-04.

## Alternativas consideradas

- **A T3 ler pela porta da T2 com um campo a mais:** o `ScanSummary` ficaria com 300 apps só para contar. Recusado.
- **A ordem no ViewModel:** quebraria a regra "nenhuma regra de nível fora do `core-domain`", porque a separação é por nível.
- **`Collator` (pt-BR ou raiz):** depende de um `Locale`, e o `java.text.Collator` do ART (ICU) pode diferir do da JVM dos testes nos casos de borda. A NFD sem marcas resolve o que importa (caixa e acento) de forma idêntica nos dois.
- **Coil ou outra biblioteca de imagens:** dependência nova para algo que o `Drawable.draw` resolve em poucas linhas.
- **Cinco batches:** cabia em quatro com a base real e o reaproveitamento (resposta 1).

## Riscos

- **BATCH-03 perto do limite (~460):** o corte de reserva está na resposta 1.
- **Prefetch do `LazyColumn`:** as linhas compostas incluem uma ou duas fora da tela. O teste de 300 confere "bem menos de 300" (até 40), não um número exato.
- **`StateRestorationTester` com `LazyColumn`:** o estado aberto é um `rememberSaveable` fora da lista, no corpo do `ScanResultContent`, e não depende da lista.
- **API 26 no instrumentado:** `produceState`, `LruCache` e `Bitmap` funcionam desde antes da 26. A espera continua de 60 s, como no `HomeScreenTest`.
- **C-10:** se o release assinado não instalar, o motivo vai para o runbook e a C-10 volta à revisão. O CI continua guardando o dex.
