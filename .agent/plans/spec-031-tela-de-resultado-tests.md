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

## BATCH-02 — Ícones (carregador, cache e ligação)

### Escopo

- `PackageManagerAppIconLoader`: o ícone de um pacote instalado no tamanho pedido, o pacote desinstalado como `null`, a leitura e o desenho no dispatcher de IO e qualquer outra exceção subindo.
- `CachedAppIconLoader`: o mesmo ícone não lido duas vezes (por pacote e por tamanho), `null` nunca guardado e o limite de 4 MiB contado em bytes, com o mais antigo saindo primeiro.
- `AppIconModule`: o `AppIconLoader` do grafo é o `PackageManagerAppIconLoader`.

Fica de fora o tipo `AppIconLoader` (uma `fun interface` sem lógica).

**Emenda 1.2 do contrato (antes dos testes):**
- **Leitura fora da thread principal:** pedida pelo usuário. Entra `reads-and-draws-on-the-io-dispatcher-AC-015`.
- **Outra exceção sobe:** o detekt **não** recusa `catch (expected: Exception)`. O `TooGenericExceptionCaught` usa a `allowedExceptionNameRegex` padrão (`_|(ignore|expected).*`), a mesma que deixa passar o `catch (expected: RuntimeException)` do `PackageManagerAppInventory`. Sem um teste, a captura ampliada sobreviveria. Entra `other-exception-propagates-AC-015`.
- **O `@Binds`:** o contrato o deixava de fora porque "o Dagger valida o grafo na compilação". No BATCH-02, nada injeta o `AppIconLoader`, e o Dagger só valida as ligações alcançadas. Entra o `AppIconModuleTest`, com um caso.
- **O cache:** os dois cenários vêm do antigo BATCH-04, com o tamanho na chave e o "mais antigo primeiro" escritos no nome.

### Infraestrutura

- **Robolectric `@Config(sdk = [36])` e JUnit 4**, como os outros testes do `app`. O `ImageBitmap` precisa do `Bitmap` do Android, por isso o cache também roda no Robolectric.
- **Ícone instalado:** `shadowOf(packageManager).setApplicationIcon(pacote, drawable)`. No Robolectric 4.18, o `getApplicationIcon(String)` lança `NameNotFoundException` para um pacote sem ícone registrado (`robolectric.useValidGetApplicationIcon`, verdadeiro por padrão): é o pacote desinstalado.
- **O drawable do teste:** um `ColorDrawable` que anota os limites, a thread e o número de desenhos, ou lança uma `IllegalStateException` no `draw`. Assim o teste não depende do modo gráfico do Robolectric.
- **A thread de IO:** um `Executor` de uma thread chamada `icon-io`, como `CoroutineDispatcher`, fechado num `finally`. O teste confere que roda na thread principal do Robolectric antes de pedir o ícone.
- **Os outros casos:** o `UnconfinedTestDispatcher` do `runTest`.
- **O carregador falso do cache:** um lambda (`fun interface`) que anota `pacote@tamanho` e devolve um bitmap novo do tamanho pedido, ou `null` para o pacote ausente. O bitmap sai do `Bitmap.createBitmap(w, h, ARGB_8888)`, como no carregador real: o `ImageBitmap(w, h)` do Compose usa a forma com `ColorSpace`, que no Robolectric devolve `null`.
- **Os pesos escritos à mão:** 64 × 64 × 4 = 16.384 bytes (pequeno) e 512 × 512 × 4 = 1.048.576 bytes (1 MiB). O teste confere o `byteCount` de um de cada antes de contar. O limite de 4 MiB é o padrão do construtor: o teste não lê a constante de produção.
- **O grafo:** `@HiltAndroidTest` com o `HiltTestApplication`, como o `DetectionModuleTest`.

### Integração — `PackageManagerAppIconLoaderTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Pacote com ícone, pedido em 48 px | `ImageBitmap` de 48 × 48; o drawable desenhado uma vez, com os limites `(0, 0, 48, 48)` | AC-015 |
| 2 | Pacote sem ícone registrado (desinstalado) | `null`, sem exceção | AC-015 |
| 3 | Dispatcher de IO numa thread `icon-io`; o pedido feito na thread principal | O desenho roda na `icon-io`, e não na thread principal | AC-015 |
| 4 | Um ícone que lança `IllegalStateException` ao desenhar | A mesma exceção sai do `load` | AC-015 |

### Integração — `CachedAppIconLoaderTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | O mesmo pacote duas vezes em 48 px; depois em 96 px; um pacote ausente duas vezes | A mesma instância nos dois pedidos de 48 px; o de 96 px lido de novo e com 96 px; o ausente pedido duas vezes ao carregador (`null` não é guardado) | AC-015 |
| 2 | Limite padrão. Oito ícones pequenos (128 KiB), pedidos de novo; quatro de 1 MiB (`a` a `d`), pedidos de novo; um quinto de 1 MiB (`e`); `b` a `e` de novo; `a` de novo; um pequeno de novo | Os oito pequenos ficam (por bytes, e não por itens); com `d`, os oito pequenos saem (os mais antigos), e `a` a `d` ficam: 4 MiB cabem; com `e`, sai `a`, o mais antigo, e `b` a `e` ficam; `a` e o pequeno são lidos de novo | AC-015 |

### Grafo — `AppIconModuleTest`

O `AppIconLoader` injetado é o `PackageManagerAppIconLoader` (AC-015).

### Conferência por mutação planejada (nenhuma commitada)

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | Cache sem limite (`LruCache(Int.MAX_VALUE)`) | cache 2 |
| M2 | Limite contado em itens: sem o `sizeOf` (cada ícone conta 1, até 4.194.304 itens) | cache 2 |
| M2b | Limite contado em itens: `LruCache(4)` sem o `sizeOf` (quatro ícones, qualquer peso) | cache 2 (os oito pequenos não cabem) |
| M3 | Pacote desinstalado lança (`throw expected` no `catch`) | carregador 2 |
| M4 | Captura ampliada para `Exception` (`catch (expected: Exception)`), com o detekt rodado também | carregador 4 (o detekt deve passar, pela `allowedExceptionNameRegex`) |
| M5 | Leitura na thread de quem chama (sem o `withContext(ioDispatcher)`) | carregador 3 |
| M6 | O mesmo ícone lido duas vezes (sem o `cache.get`) | cache 1 |
| M7 | Chave sem o tamanho (só o pacote) | cache 1 |
| M8 | Desenho sem o `setBounds` | carregador 1 |
| M9 | Bitmap na metade do tamanho pedido | carregador 1 |

**Não mutados, com o motivo:**
- **`null` guardado:** o `LruCache.put` recusa `null` com `NullPointerException`. Guardar a ausência pediria um valor sentinela, que é outro código, e não uma troca de uma linha. O caso 1 do cache prova o comportamento.
- **O `@Binds`:** sem ele, o grafo do `AppIconModuleTest` não compila, e uma falha de compilação não conta como mutação pega. Não há outra implementação para ligar no lugar.

### Resultados do BATCH-02 — 2026-12-14

- **`PackageManagerAppIconLoaderTest`:** 4. **`CachedAppIconLoaderTest`:** 2. **`AppIconModuleTest`:** 1.
- Todos passaram, com XML novo.
- **Só no CI:** nenhum; todos rodam no Windows.
- **Ajuste antes do primeiro verde:** o carregador falso do cache começou com `ImageBitmap(w, h)`, que no Robolectric devolve um bitmap nulo (nota em "Infraestrutura"). Nenhum código de produção mudou por causa dos testes.

### Conferência por mutação do BATCH-02 (nenhuma commitada)

**Como rodou:** script no scratchpad, fora do repositório (`spec031_b02_mutations.py`), com as mesmas regras do BATCH-01:
- uma troca exata por mutação, que precisa aparecer uma vez só, com o diff mostrado;
- a pasta de resultados do `app` apagada antes de cada rodada, e um XML mais novo que o início exigido;
- só as classes de teste da mutação rodadas;
- o arquivo devolvido byte a byte num `finally`.

**Controle antes, sem mutação:** 6 testes do carregador e do cache, sem falha. **Depois:** `git status` limpo.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | Cache sem limite (`Int.MAX_VALUE`) | Pega | 4 MiB em bytes, o mais antigo primeiro |
| M2 | Sem o `sizeOf` (limite em itens) | Pega | 4 MiB em bytes, o mais antigo primeiro |
| M2b | `LruCache(4)` sem o `sizeOf` | Pega | 4 MiB em bytes, o mais antigo primeiro (os oito pequenos não cabem) |
| M3 | Pacote desinstalado lança (`throw expected`) | Pega | pacote desinstalado dá `null` |
| M4 | `catch (expected: Exception)` | Pega pelo teste; **o detekt passou** (saída 0, nenhum achado) | outra exceção sobe |
| M5 | Sem o `withContext(ioDispatcher)` | Pega | leitura e desenho na thread de IO |
| M6 | Sem o `cache.get` | Pega | segundo pedido do cache; 4 MiB em bytes |
| M7 | Chave sem o tamanho | Pega | segundo pedido do cache (o de 96 px saía do cache com 48 px) |
| M8 | Sem o `setBounds` | Pega | ícone no tamanho pedido |
| M9 | Bitmap na metade do tamanho | Pega | ícone no tamanho pedido |

**Nenhuma sobreviveu.**
- A M4 confirma a emenda 1.2: o detekt não recusa a captura ampliada, e sem o caso 4 ela passaria.
- As duas formas de "limite em itens" (M2 e M2b) caem: a primeira porque nada sai, a segunda porque os oito ícones pequenos (128 KiB) não cabem em quatro itens.

### A captura ampliada depois do `app/detekt.yml` (emenda 1.3, antes do push)

O usuário pediu para fechar a brecha que a M4 mostrou: `allowedExceptionNameRegex: '^$'` na `TooGenericExceptionCaught` do `app/detekt.yml`. A `SwallowedException` ficou com o padrão. Com a regra nova, o detekt no código atual passou, então o `catch (expected: NameNotFoundException) { null }` continua aceito. A mesma rodada do script (controle com 6 testes verdes, XML novo e `git status` só com o `detekt.yml`) refez a M4 e acrescentou as outras duas formas genéricas:

| # | Mutação | detekt antes | detekt depois | Testes que falharam |
| --- | --- | --- | --- | --- |
| M4 | `catch (expected: Exception)` | passou (saída 0) | **recusou** (`TooGenericExceptionCaught`, linha 42; saída 1) | outra exceção sobe |
| M4b | `catch (expected: RuntimeException)` | não rodada | **recusou** (saída 1) | outra exceção sobe; pacote desinstalado dá `null` (o `NameNotFoundException` não é `RuntimeException`) |
| M4c | `catch (expected: Throwable)` | não rodada | **recusou** (saída 1) | outra exceção sobe |

## BATCH-03 — Estado da T3 (ViewModel)

### Escopo

- `ScanResultViewModel`:
  - os quatro estados, inclusive o caso só com verdes;
  - o erro pelo predicado comum, o "Tentar de novo", o cancelamento e a exceção fora da lista;
  - a T3 sem varredura;
  - o cache dos ícones preso a cada ViewModel.
- **`ExpectedFailure.kt`:** movido sem mudança. O `HomeViewModelTest` não muda e passa (17 de 17).

Ficam de fora, como manda o `excluded`: o `ScanResultUiState` (tipos) e o `ExpectedFailure` isolado.

**Emenda 1.5 do contrato e 1.3 do aceite, antes dos testes.** Os casos novos foram pedidos pelo usuário:
- **Só verdes** (`only-greens-is-content-without-alerts`): pega a mutação "os verdes contando como alerta". A separação é do `ScanResult` (domínio), e o teste usa o domínio real.
- **A T3 nunca chama a varredura** (`injected-constructor-has-only-the-result-port-and-icon-loader`):
  - um `@HiltViewModel` só recebe dependências pelo construtor com `@Inject`: o Hilt não injeta campos num ViewModel, e o ViewModel não tem `Context`;
  - o teste confere, por reflexão, que esse construtor recebe exatamente o `ScanResultRepository` e o `AppIconLoader`;
  - sem `ScanDevice`, a T3 não tem como varrer.
- **O cache preso ao ViewModel** (`icon-cache-lives-with-each-view-model`): o AC-015 pedia "o cache é campo do `ScanResultViewModel`".
- **Tipo do teste: Robolectric**, e não JUnit puro como o `HomeViewModelTest`. O construtor do ViewModel cria o `CachedAppIconLoader`, e o `android.util.LruCache` do `android.jar` da JVM lança `Method ... not mocked`.

### Infraestrutura

- **Execução:** Robolectric `@Config(sdk = [36])` e JUnit 4.
- **Corrotinas:** como o `HomeViewModelTest`:
  - `Dispatchers.setMain(StandardTestDispatcher())` no `@Before` e `resetMain()` no `@After`;
  - um coletor no `backgroundScope` com `UnconfinedTestDispatcher`, para o `WhileSubscribed` ficar ativo;
  - `runCurrent()` antes de ler `uiState.value`.
- **Repositório falso:** como o `FakeSummaries` da T2. A linha atual vale para cada assinatura nova; uma assinatura que falhou termina, como no Room. Ele conta as assinaturas.
- **Resultados:** `ScanResult` real, montado de `ResultApp` com `aRiskResult` (`testFixtures` do `core-domain`).
- **Carregador de ícones falso:** um lambda que conta as leituras e devolve `Bitmap.createBitmap(...).asImageBitmap()` (nota do BATCH-02).
- **Valores escritos à mão:** pacotes, nomes, scores e a ordem esperada.

### Unitários — `ScanResultViewModelTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Sem emissão | `Loading` | AC-006 |
| 2 | A porta emite `null` | `Empty` | AC-006 |
| 3 | Um vermelho, um amarelo e um verde | `Content` com o `ScanResult` recebido: alertas vermelho e amarelo (score decrescente), verde nos verdes | AC-006 |
| 4 | Só verdes | `Content` sem alertas, com os verdes em ordem alfabética | AC-006 |
| 5 | Um resultado e depois outro | `Content` com o segundo, sem nova assinatura | AC-006 |
| 6 | Uma leitura que lança `SecurityException`, `SQLiteException`, `IllegalStateException` e `IllegalArgumentException`, um ViewModel por tipo | `Error` em cada um | AC-007 |
| 7 | Leitura que falha; depois a porta volta com um resultado; depois `onRetryClick()` | `Error` até o toque (o fluxo que falhou terminou); `Content` depois dele; duas assinaturas | AC-007 |
| 8 | Leitura que lança `CancellationException` | Continua `Loading`, nunca `Error` | AC-008 |
| 9 | Leitura que lança `UnsupportedOperationException` | A exceção sai do `runTest`, e o estado não é `Error` | AC-008 |
| 10 | O construtor com `@Inject` | Recebe exatamente `ScanResultRepository` e `AppIconLoader`, nessa ordem | AC-006 |
| 11 | O mesmo ícone duas vezes pelo `icons` de um ViewModel; depois pelo `icons` de um segundo ViewModel com o mesmo carregador | Uma leitura no primeiro ViewModel; uma nova no segundo: o cache é de cada ViewModel, e não do processo | AC-015 |

### Conferência por mutação planejada (nenhuma commitada)

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | "Tentar de novo" sem voltar a observar: `onRetryClick` vazio | 7 |
| M1b | "Tentar de novo" sem voltar a observar: a leitura fora do `flatMapLatest` (assinada uma vez só) | 7 |
| M2 | A T3 chamando a varredura: um segundo construtor com `@Inject` que recebe o `ScanDevice` e varre no `viewModelScope` (o primário fica sem `@Inject`, então os testes compilam) | 10 |
| M3 | Erro sem o predicado comum: `.catch { emit(Error) }` para tudo | 8, 9 |
| M3b | Erro sem o predicado comum: um predicado próprio só com `SQLException` | 6 |
| M4 | Os verdes contando como alerta: no `ScanResult`, os alertas com todos os apps | 4 (e os casos 1 e 6 do `ScanResultTest`) |
| M5 | Sem cache: `icons = iconLoader` | 11 |
| M6 | Cache do processo, e não do ViewModel: o `CachedAppIconLoader` num `companion object` | 11 |
| M7 | Vazio como conteúdo: `null` vira `Content(ScanResult(emptyList()))` | 2 |

**Não mutado, com o motivo:**
- **O predicado em si** (`ExpectedFailure.kt`): é o mesmo da SPEC-030, cujas mutações já caíram no `HomeViewModelTest`. A M3b troca o predicado do ViewModel da T3.
- **A forma natural da M2** (o `ScanDevice` no único construtor): os outros testes deixariam de compilar, e uma falha de compilação não conta como mutação pega.

### Resultados do BATCH-03 — 2026-12-14

- **`ScanResultViewModelTest`:** 11, todos verdes, com XML novo.
- **`HomeViewModelTest`:** 17, sem mudança no arquivo, verdes com o predicado movido.
- **Só no CI:** nenhum.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação. O `koverVerify` do `core-domain` passou, com 97,39% das linhas.

### Conferência por mutação do BATCH-03 (nenhuma commitada)

**Como rodou:** script no scratchpad (`spec031_b03_mutations.py`), com as mesmas regras do BATCH-02:
- uma ou mais trocas exatas por mutação, cada uma aparecendo uma vez só;
- o diff mostrado;
- os resultados do `app` apagados antes de cada rodada, e um XML novo exigido;
- o arquivo devolvido byte a byte num `finally`.

**Controle antes, sem mutação:** 11 testes, sem falha. **Depois:** `git status` limpo.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | `onRetryClick` vazio | Pega | "Tentar de novo" volta ao conteúdo |
| M1b | Leitura fora do `flatMapLatest` (`.let { read() }`) | Pega | "Tentar de novo" volta ao conteúdo |
| M2 | Segundo construtor com `@Inject` que recebe o `ScanDevice` e varre | Pega (compilou) | construtor injetado só com a porta e o carregador |
| M3 | `.catch { emit(Error) }` para tudo | Pega | cancelamento; exceção fora da lista |
| M3b | Predicado próprio só com `SQLException` | Pega | cada falha conhecida vira erro |
| M4 | No `ScanResult`, os alertas com todos os apps (verdes contando como alerta) | Pega | só verdes sem alertas; conteúdo com o resultado do domínio |
| M5 | `icons = iconLoader` (sem cache) | Pega | cache de cada ViewModel |
| M6 | Cache num `companion object` (do processo) | Pega | cache de cada ViewModel |
| M7 | `null` vira `Content` vazio | Pega | sem varredura é vazio |

**Nenhuma sobreviveu.** A M4 também é a M6 do BATCH-01 no `ScanResultTest`. Aqui ela cai no teste do ViewModel, que usa o domínio real.

### A configuração comum do detekt (emenda 1.4, antes do BATCH-03)

Não é teste, mas foi conferida do mesmo jeito:
- **Mutação `catch (expected: Exception)` no `core-data`:** o `RoomScanRepository.kt:112` com `try { RiskLevel.valueOf(level) } catch (expected: Exception) { RiskLevel.GREEN }`. Com o `main`, o detekt do `core-data` usava a configuração padrão, que aceita o `expected`. Agora ele recusou (`TooGenericExceptionCaught`, saída 1). O arquivo foi restaurado, com diff vazio.
- **Nenhuma outra regra mudou:** duas sondas temporárias com `x * 4242`:
  - no `core-domain/src/testFixtures`, o detekt acusou `MagicNumber`: o arquivo local vence o comum, e as fixtures continuam analisadas como produção;
  - no `decoy-app/src/testFull`, não acusou: a pasta de teste da variante continua isenta.
- **Código atual que caiu:** só o `catch (expected: RuntimeException)` do `PackageManagerAppInventory`. Ganhou `@Suppress` pontual, por decisão do usuário.

## BATCH-04 — Linha da T3

### Escopo

- **`ScanResultRow`** (a linha sem estado, em `ScanResultScreen.kt`):
  - a frase dos motivos: um, dois e três motivos, e a linha com os nove sinais;
  - a `lookalike` com o motivo do banco, na ordem dos sinais;
  - o verde sem frase;
  - um nó só para o leitor de tela, com o texto do selo de cada nível;
  - o toque com o pacote nos três níveis;
  - o quadrado neutro no lugar do ícone.
- **Por tabela, pela linha:** o `RiskLevelBadge` (texto curto e ícone sem descrição), o `Signal.labelRes()` (os nove rótulos) e o `AppIconPlaceholder`.

O `ScanResultContent` (estados, lista e lista recolhida) é do BATCH-05. O `AppIcon` com o carregador é do BATCH-06: no BATCH-04 a linha ainda não tem ícone, e o quadrado neutro é o que aparece.

**Emenda 1.6 do contrato e 1.4 do aceite, antes do código.** Pedidos do usuário:
- **O quadrado neutro** (`row-without-icon-shows-neutral-placeholder-AC-015`): o `AppIconPlaceholder` ganha o `testTag` `app-icon-placeholder`. O quadrado não tem texto pelo qual um teste o ache, e o `testTag` não é lido pelo leitor de tela. É o caso que a skill de testes do Android admite ("só quando não há texto estável").
- **Os nove rótulos exatos:** o caso de muitos motivos usa os nove sinais. Assim, um "pode" num sinal que é fato e um sinal sem rótulo derrubam um teste. Só a `lookalike` (S1, S2, S6 e S9) deixaria S4, S5, S7 e S8 sem conferência.
- **O texto do selo no nó unido e nenhuma descrição de ícone:** um selo sem texto para o leitor de tela e um ícone com descrição repetindo o nível derrubam o caso do nó único.
- **O verde com sinais:** um verde sem sinais não teria frase nem com a condição do nível tirada.

### Infraestrutura

- **Execução:** Robolectric `@Config(sdk = [36])`, JUnit 4 e `createEmptyComposeRule()` do `v2`, sem Hilt, como o `HomeContentTest`.
- **Tela:** `Robolectric.buildActivity(ComponentActivity::class.java)` com `TapGuardTheme` e as linhas numa `Column` com rolagem.
- **Dados:** `ResultApp` com `aRiskResult` (`testFixtures` do `core-domain`). Os sinais entram fora da ordem de S1 a S9: o `RiskResult` guarda a ordem de entrada (`LinkedHashSet`), então ordenar pelo conjunto derruba um teste.
- **Valores escritos à mão:** os textos esperados, com a junção e a maiúscula.
- **Nó unido:** a lista `SemanticsProperties.Text` do nó clicável da linha.

### Unitários — `ScanResultContentTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Linhas com um (S2), dois (S6 e S1), três (S8, S3 e S5) e os nove motivos (de S9 a S1) | "Pode usar NFC"; "Instalado fora da loja e instalado há poucos dias"; "Pode se passar por cartão, pode aparecer por cima de outros apps e pode ler ou receber SMS"; a frase dos nove, na ordem de S1 a S9 | AC-010, AC-011 |
| 2 | A `lookalike` com S9, S6, S2 e S1 | "Instalado fora da loja, pode usar NFC, instalado há poucos dias e nome parecido com o de um banco" | AC-010, AC-011 |
| 3 | Um verde confiável com S1 e S2 | O nome e "Nada suspeito"; nenhum texto com "fora da loja" nem "NFC" | AC-010 |
| 4 | Um vermelho, um amarelo e um verde | Três nós clicáveis; o texto de cada um é o nome, o selo ("Perfil de golpe", "Merece atenção" ou "Nada suspeito") e, nos alertas, a frase; nenhum com descrição | AC-010 |
| 5 | Toque no vermelho, no amarelo e no verde | O lambda recebe o pacote de cada um, nessa ordem | AC-013 |
| 6 | Duas linhas | Dois quadrados neutros, de 40 por 40 dp | AC-015 |

### Conferência por mutação planejada (nenhuma commitada)

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | Verde com a frase dos motivos: sem a condição do nível | 3, 4 |
| M2 | Selo sem texto para o leitor de tela: `clearAndSetSemantics {}` no texto do selo | 4 |
| M2b | Ícone do selo com descrição ("Nível vermelho"), repetindo o nível | 4 |
| M3 | "pode" num sinal que é fato: S9 como "pode ter nome parecido com o de um banco" | 1, 2 |
| M3b | "pode" num sinal que é fato: S4 como "pode ter acessibilidade ligada" | 1 |
| M4 | Um sinal sem rótulo: S5 com o texto vazio | 1 |
| M4b | Um sinal sem rótulo: o S8 fora do filtro | 1 |
| M5 | Junção errada com dois motivos: a última junção com vírgula | 1 |
| M5b | Junção errada: os dois lados da última junção trocados | 1, 2 |
| M6 | Os rótulos na ordem do conjunto, e não de S1 a S9 | 1, 2 |
| M7 | Sem a maiúscula | 1, 2, 4 |
| M8 | A linha sem o quadrado neutro | 6 |
| M9 | O toque passando o nome, e não o pacote | 5 |

### Resultados do BATCH-04 — 2026-12-15

- **`ScanResultContentTest`:** 6, todos verdes, com XML novo.
- **Só no CI:** nenhum.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação.

### Conferência por mutação do BATCH-04 (nenhuma commitada)

**Como rodou:** script no scratchpad (`spec031_b04_mutations.py`), com as mesmas regras do BATCH-03:
- uma ou mais trocas exatas por mutação, cada uma aparecendo uma vez só;
- o diff mostrado;
- os resultados do `app` apagados antes de cada rodada, e um XML novo exigido;
- o arquivo devolvido byte a byte num `finally`.

**Controle antes, sem mutação:** 6 testes, sem falha. **Depois:** `git status` sem mudança em produção.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | Verde com a frase (sem a condição do nível) | Pega | verde sem motivos; nó único |
| M2 | `clearAndSetSemantics {}` no texto do selo | Pega | nó único; verde sem motivos; `lookalike` |
| M2b | Ícone do selo com a descrição "Nível vermelho" | Pega | nó único |
| M3 | S9 como "pode ter nome parecido com o de um banco" | Pega | um, dois, três e nove; `lookalike`; nó único |
| M3b | S4 como "pode ter acessibilidade ligada" | Pega | um, dois, três e nove |
| M4 | S5 com o texto vazio | Pega | um, dois, três e nove |
| M4b | S8 fora do filtro | Pega | um, dois, três e nove; nó único |
| M5 | A última junção com vírgula | Pega | um, dois, três e nove; `lookalike` |
| M5b | Os lados da última junção trocados | Pega | um, dois, três e nove; `lookalike` |
| M6 | Os rótulos na ordem do conjunto | Pega | um, dois, três e nove; `lookalike` |
| M7 | Sem a maiúscula | Pega | um, dois, três e nove; `lookalike`; nó único |
| M8 | A linha sem o quadrado neutro | Pega | quadrado neutro |
| M9 | O toque passando o nome | Pega | toque com o pacote |

**Nenhuma sobreviveu.** A M3b e a M4 só caem no caso dos nove sinais: a `lookalike` sozinha não confere S4 nem S5 (emenda 1.6).

## BATCH-05 — Conteúdo da T3

### Escopo

- **`ScanResultContent`** (sem estado, em `ScanResultScreen.kt`):
  - os quatro estados e o caso só com verdes;
  - os alertas por cima, na ordem do domínio, com o texto do selo;
  - a lista recolhida dos verdes: o cabeçalho como botão, com o estado "recolhida" ou "aberta", abrindo e fechando, e sumindo sem verdes;
  - o estado aberto depois da restauração;
  - o toque numa linha pelo conteúdo.
- **Só verdes:** a mensagem "Nada suspeito encontrado." e os verdes a um toque, no cabeçalho recolhido (D7 e D8 do plano).

A chave e o `contentType` do `LazyColumn` não têm teste neste batch. A rolagem, a janela de 300 linhas e a chave numa nova emissão são do BATCH-06 (`key-keeps-the-same-row-on-new-emission-AC-016`).

**Emenda 1.7 do contrato e 1.5 do aceite, antes do código.** Pedidos do usuário:
- **O toque pelo conteúdo** (`row-click-in-content-passes-package-for-alert-and-green-AC-013`): o caso do BATCH-04 toca a linha sozinha. Só um toque pelo `ScanResultContent` pega um `onAppClick` não repassado.
- **A ordem dos nós clicáveis** no caso dos alertas (os alertas, o cabeçalho e, aberta, os verdes): pega os verdes misturados com os alertas.
- **O fechar de novo e o papel de botão do cabeçalho**, no caso da lista recolhida.
- **A restauração por um `SaveableStateRegistry` no próprio teste:** o `StateRestorationTester` pede um `ComposeContentTestRule` ou um `ComposeUiTest`, e os dois pedem o `ui-test-manifest`, que o app não usa. O teste guarda o estado pelo registro, descarta o conteúdo e o compõe de novo com os valores guardados, como o `StateRestorationTester` faz.

### Infraestrutura

- **A mesma do BATCH-04:** Robolectric `@Config(sdk = [36])`, `createEmptyComposeRule()` do `v2`, `TapGuardTheme`, a função `app(...)` e a `ComponentActivity` montada pelo Robolectric. A montagem da tela vira uma função comum (`setContent`) para a linha e o conteúdo.
- **Estado:** um `mutableStateOf<ScanResultUiState>` para trocar o estado sem montar a tela de novo.
- **Resultados:** `ScanResult` real, montado de `ResultApp` (a ordem é do domínio).
- **Tela mais alta** (`h800dp`) nos casos com dois alertas e dois verdes abertos: na altura padrão do Robolectric, o `LazyColumn` não compõe a última linha.
- **Valores escritos à mão:** os textos, a contagem do cabeçalho e a ordem esperada.

### Unitários — `ScanResultContentTest` (+8)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 7 | `Loading` | O título e um progresso indeterminado descrito como "Carregando"; sem a frase de primeira vez nem o erro | AC-009 |
| 8 | `Empty` | "Ainda não verificamos seu aparelho"; sem progresso | AC-009 |
| 9 | `Error` e o toque em "Tentar de novo" | A mensagem de erro; o lambda chamado uma vez; sem progresso | AC-009 |
| 10 | Só verdes (dois) | "Nada suspeito encontrado." e "2 apps sem nada suspeito"; os verdes escondidos | AC-009 |
| 11 | Um vermelho, um amarelo e dois verdes; depois o cabeçalho tocado | Recolhida: os alertas na ordem do domínio, com "Perfil de golpe" e "Merece atenção", e o cabeçalho; aberta: os verdes abaixo do cabeçalho; nunca "Nada suspeito encontrado." | AC-010, AC-012 |
| 12 | Cabeçalho tocado duas vezes; depois um conteúdo só com alertas | Botão com "recolhida", depois "aberta" com os verdes, depois "recolhida" sem eles; sem verdes, nenhum cabeçalho | AC-012 |
| 13 | Lista aberta, estado guardado e o conteúdo composto de novo | Continua "aberta", com os verdes | AC-012 |
| 14 | Toque num alerta e, aberta a lista, num verde | O lambda recebe os dois pacotes, nessa ordem | AC-013 |

### Conferência por mutação planejada (nenhuma commitada)

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | Verdes começando abertos | 10, 11, 12 |
| M2 | Verdes misturados com os alertas: os verdes na lista dos alertas, sem a lista recolhida | 10, 11 |
| M3 | Cabeçalho sem estado para o leitor de tela | 12 |
| M3b | Cabeçalho sem o papel de botão | 12 |
| M4 | "Tentar de novo" sem chamar o lambda | 9 |
| M5 | Chave do `LazyColumn` pela posição, e não pelo pacote | Nenhum do BATCH-05: `key-keeps-the-same-row-on-new-emission-AC-016`, no BATCH-06 |
| M6 | `remember` no lugar do `rememberSaveable` | 13 |
| M7 | "Nada suspeito encontrado." também com alertas | 11 |
| M8 | Cabeçalho também sem verdes | 12 |
| M9 | O conteúdo não repassa o toque | 14 |
| M10 | Progresso sem descrição | 7 |
| M11 | Vazio com a mensagem de erro | 8 |

### Resultados do BATCH-05 — 2026-12-15

- **`ScanResultContentTest`:** 14 (6 do BATCH-04 e 8 novos), todos verdes, com XML novo.
- **Só no CI:** nenhum.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação.

### Conferência por mutação do BATCH-05 (nenhuma commitada)

**Como rodou:** script no scratchpad (`spec031_b05_mutations.py`), com as mesmas regras do BATCH-04. **Controle antes, sem mutação:** 14 testes, sem falha. **Depois:** `git status` sem mudança em produção.

| # | Mutação | Resultado | Testes que falharam |
| --- | --- | --- | --- |
| M1 | Verdes começando abertos | Pega | só verdes; alertas por cima; recolhida e aberta; restauração; toque pelo conteúdo |
| M2 | Verdes na lista dos alertas, sem a lista recolhida | Pega | alertas por cima; recolhida e aberta |
| M3 | Cabeçalho sem `stateDescription` | Pega | recolhida e aberta; restauração |
| M3b | Cabeçalho sem `Role.Button` | Pega | recolhida e aberta; restauração |
| M4 | "Tentar de novo" com `onClick = {}` | Pega | erro e "Tentar de novo" |
| M5 | Chave pela posição (sem `key` nas duas listas) | **Sobreviveu** | nenhum |
| M6 | `remember` no lugar do `rememberSaveable` | Pega | restauração |
| M7 | "Nada suspeito encontrado." também com alertas | Pega | alertas por cima |
| M8 | Cabeçalho também sem verdes | Pega | recolhida e aberta |
| M9 | O conteúdo passa `onAppClick = {}` às linhas | Pega | toque pelo conteúdo |
| M10 | Progresso sem descrição | Pega | carregando |
| M11 | Vazio com a mensagem de erro | Pega | vazio |

**A M5 sobreviveu, como a emenda 1.7 previa.** Sem rolagem nem nova emissão com a lista mudando de posição, a chave pela posição dá a mesma tela. Quem a pega é o `key-keeps-the-same-row-on-new-emission-AC-016`, no BATCH-06: a lista rolada, uma nova emissão com um app a mais no topo e a mesma linha à vista. Com a chave pela posição, o `LazyListState` fica no mesmo índice, e a linha à vista muda.

## BATCH-06 — Ligação e fecho

### Escopo

- **`ScanResultContentTest`** (Robolectric, sem Hilt):
  - **os 300 itens:** só uma janela composta, a rolagem até o fim, a mesma linha no mesmo lugar depois de uma nova emissão e os ícones pedidos só para as linhas compostas;
  - **a seta do cabeçalho:** troca com o estado;
  - **o carregador devolvendo `null`:** quadrado neutro. Este caso substitui o 6º caso do BATCH-04, porque agora a linha tem o `AppIcon`.
  - **Os outros casos:** só passam o carregador às linhas e ao conteúdo.
- **`TapGuardNavHostTest`** (sem Hilt): "Ver apps" leva à T3 falsa, e o toque numa linha leva à T4 com o pacote dela. Os dois casos substituem os antigos do item provisório.
- **`HomeContentTest`:** os botões no mesmo lugar com e sem varredura, em `Empty` e em `Content`. Os 18 casos da SPEC-030 passam sem mudança.
- **`HomeScreenTest`** (instrumentado, job "Ponta a ponta"): a T3 com as iscas.

**Emenda 1.8 do contrato e 1.6 do aceite, antes do código.**
- **A seta em vetor** (nota do plano depois do review do BATCH-05): `ic_expand_more` e `ic_expand_less`, decorativa. O desenho vai numa chave de semântica própria (`ArrowDrawableKey`), que o leitor de tela não lê, porque um `Icon` sem descrição não aparece na árvore de semântica.
- **O `ScanResultContent` sem o `listState`:** com o carregador de ícones, ele teria seis parâmetros, e o detekt recusa (`LongParameterList`, sem `@Suppress`). O teste da chave confere o lugar da mesma linha na tela (`getUnclippedBoundsInRoot`). Com a chave pela posição, o `LazyColumn` fica no mesmo índice, e a linha desce uma posição.
- **Os rótulos das iscas** ficam escritos à mão no instrumentado (o `DecoyVariant` não tem rótulo).

### Infraestrutura

- **Os 300:** 150 alertas vermelhos ("App a000" a "App a149", score 80, ordem pelo nome) e 150 verdes ("App g000" a "App g149"). A lista dos verdes é aberta pelo cabeçalho depois de `performScrollToKey("header:greens")`. Só alertas (300) no caso da chave e no dos ícones.
- **Carregadores falsos:** um que devolve `null`; um que devolve um `Bitmap` de 40 por 40 para um pacote e `null` para o outro; um que anota o pacote e fica suspenso (`awaitCancellation()`).
- **Navegação:** a T3 falsa é o `ScanResultContent` com um resultado fixo, sem ViewModel.
- **T2:** `getUnclippedBoundsInRoot()` de "Verificar agora" e de "Acho que caí em um golpe".
- **Instrumentado:** `performScrollToNode(hasText(rótulo))` no `LazyColumn` da T3, com a lista dos verdes recolhida. Uma isca só é achada se for um alerta.

### Unitários

| # | Teste | Cenário | Esperado | Aceite |
| --- | --- | --- | --- | --- |
| 6 | `ScanResultContentTest` | Duas linhas: o carregador dá um ícone para uma e `null` para a outra | Um quadrado neutro só, de 40 por 40 dp; os dois pacotes pedidos | AC-015 |
| 15 | `ScanResultContentTest` | 300 itens com os verdes abertos | No máximo 40 linhas clicáveis na abertura e com a lista aberta | AC-016 |
| 16 | `ScanResultContentTest` | 300 itens: rolar até o último índice | "App g149" à vista | AC-016 |
| 17 | `ScanResultContentTest` | 300 alertas, rolados até "App a100"; nova emissão com um app novo no topo | "App a100" no mesmo lugar da tela | AC-016 |
| 18 | `ScanResultContentTest` | 300 alertas com um carregador que fica suspenso; depois rolar até o fim | Na abertura, de 1 a 40 pacotes pedidos, com "a000" e sem "a299", e um quadrado por linha composta; no fim, "a299" pedido e menos de 300 no total | AC-015, AC-016 |
| 19 | `ScanResultContentTest` | O cabeçalho dos verdes antes e depois do toque | A seta para baixo, depois para cima (a chave e a imagem do nó por `captureToImage`, diferentes nos dois estados); o cabeçalho sem descrição | AC-012 |
| N1 | `TapGuardNavHostTest` | "Ver apps" | A T3 falsa com a linha "App falso" | AC-014 |
| N2 | `TapGuardNavHostTest` | Toque em "App falso" | A T4 com "Pacote: com.example.fake" | AC-014 |
| H1 | `HomeContentTest` | `Empty` e `Content`, sem e com varredura | "Verificar agora" e "Acho que caí em um golpe" nos mesmos limites; "Verificando seu aparelho…" só com varredura | AC-019 |

### Instrumentado — `HomeScreenTest` (+1)

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| I1 | Depois da varredura da abertura, "Ver apps" | Cada isca do argumento `decoys` achada na lista recolhida, com "Perfil de golpe"; a `lookalike` com "nome parecido com o de um banco"; o toque na primeira isca abre a T4 com o pacote dela | AC-017 |

### Conferência por mutação planejada (nenhuma commitada)

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | Chave pela posição (sem `key` nas duas listas), a que sobreviveu no BATCH-05 | 17 |
| M2 | Ícones pedidos para todas as linhas: um `AppIcon` por alerta antes do `LazyColumn` | 18 |
| M3 | A seta que não muda com o estado | 19 |
| M4 | O botão da T2 que desce durante a varredura (o aviso só com varredura, como antes) | H1 |
| M5 | O toque numa linha levando à rota errada (o pacote provisório) | N2 |
| M6 | O carregador devolvendo `null` sem o quadrado neutro (nada no lugar) | 6 |
| M7 | O ícone nunca aparece (sempre o quadrado) | 6 |
| M8 | Sem o `LazyColumn`: o `items` dos alertas trocado por um laço que compõe todas as linhas | 15, 18 |
| M9 | "Ver apps" levando à rota errada | N1 |
| M10 | O aviso da T2 lido pelo leitor de tela fora da varredura (sem o `clearAndSetSemantics`) | testes da SPEC-030 (`assertDoesNotExist(SCANNING)`) |

### Resultados do BATCH-06

- **Robolectric:** os 129 testes unitários do `app` passaram, com 19 no `ScanResultContentTest` (13 do BATCH-04 e do BATCH-05, o 6º trocado pelo caso do carregador e 5 novos), 2 casos trocados no `TapGuardNavHostTest` e 1 novo no `HomeContentTest`.
- **Um caso antigo ajustado:** `card test reading returns to existing home and back closes the app`. Com o lugar do aviso sempre ocupado, a T2 passa da altura padrão do Robolectric (470 dp) e volta rolada até "Testar meu cartão". O teste rola até o título antes de conferir.
- **Instrumentados, no emulador da API 37** (`ponta-a-ponta.sh rodar`, as cinco iscas, 2026-12-15): os 11 passaram, com o `seeAppsListsDecoysAsScamProfileAndOpensDetail` em 9 s. No CI, o job "Ponta a ponta" roda o mesmo script nas APIs 26, 31 e 34.
- **Infraestrutura que mudou:** no caso dos ícones, um `waitForIdle()` depois da rolagem, porque os `produceState` das linhas novas só rodam quando o relógio do teste avança.

### Conferência por mutação do BATCH-06

Controle antes (51 testes das três classes, todos verdes). Para cada mutação: trocas exatas que aparecem uma vez só, o diff mostrado, os resultados apagados antes e um XML novo exigido; o arquivo foi devolvido byte a byte num `finally`. Nenhuma mutação foi commitada.

| # | Mutação | Resultado | Pega por |
| --- | --- | --- | --- |
| M1 | Chave pela posição (sem `key` nas duas listas) | Pega | `key keeps the same row in the same place on a new emission` (a que sobreviveu no BATCH-05) |
| M2 | Ícones pedidos para todas as linhas (`LaunchedEffect` por alerta antes do `LazyColumn`) | Pega | `icons are requested only for composed rows…` |
| M3 | A seta que não muda com o estado | Pega | `greens header arrow points down collapsed and up expanded…` |
| M4 | O botão da T2 que desce durante a varredura (o aviso só com varredura) | Pega | `buttons keep their place when the scan starts…` |
| M5 | O toque numa linha levando ao pacote provisório | Pega | `scan result row goes to app detail with its package` |
| M6 | O carregador devolvendo `null` sem o quadrado neutro | Pega | o caso do carregador e o dos ícones |
| M7 | O ícone nunca aparece | Pega | `row shows the neutral placeholder when the loader returns null` |
| M8 | Os alertas compostos todos num item só | Pega | os quatro casos dos 300 itens |
| M9 | "Ver apps" levando à T4 | Pega | os dois casos novos da navegação |
| M10 | O aviso da T2 lido pelo leitor de tela fora da varredura | Pega | três casos da SPEC-030 e o novo da T2 |
| M11 | A pintura da seta fixa, com a chave seguindo o estado | Pega (na segunda rodada) | `greens header arrow…`, pela comparação das imagens ("a seta desenhada não mudou com o estado") |

**11 de 11 pegas.**

- **Primeira rodada:** a M11 sobreviveu. O teste lia só a chave de semântica, e um `Icon` sem descrição não deixa o desenho na árvore de semântica.
- **Correção, pedida pelo usuário antes do push:** o caso 19 captura a imagem do nó da seta com `captureToImage`, com a lista recolhida e com ela aberta, e confere que as duas são diferentes. O caso roda com `@GraphicsMode(NATIVE)`, só nele: é o primeiro uso no projeto. A chave continua para dizer qual seta, e a imagem prova que a pintura mudou.
- **Segunda rodada** (controle verde antes, com a M3 junto): a M11 caiu pela comparação das imagens, e a M3 continua pega.
