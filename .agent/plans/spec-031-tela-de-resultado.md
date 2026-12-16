# Plan: SPEC-031 — Tela de resultado (T3)

> **Status: concluída em 2026-12-15** (BATCH-06, branch `spec-031-tela-de-resultado-batch-06`; PRs #98, #99, #100, #101 e #103 antes). Seis batches, com a divisão aprovada pelo usuário em 2026-12-14.
> [Issue #19](https://github.com/Valossa515/tap-guard/issues/19) · RF-105 · linha T3 e "estados obrigatórios" da §10 · Etapa 3, segunda spec. Depende da SPEC-030 (#18), fechada.
> A #19 foi movida com `gh project item-edit` de "Pronta" para **"Em andamento"** no [Project 2](https://github.com/users/Valossa515/projects/2) antes deste plano. Uma nova consulta devolveu "Em andamento". Branch `spec-031-tela-de-resultado` criada a partir da `main` atualizada (`a3ae5d6`).
> FT-031 **v1.1**, `interface: ui`, **`feature.estimate-lines: 1570`** (era 1.900), **quatro batches** (~330, ~435, ~460 e ~350).
> Decisões técnicas: `spec-031-tela-de-resultado-architecture.md`. Contrato: `.agent/specs/contracts/spec-031-tela-de-resultado.contract.toon` (v1.0).
> **Emenda 1.2 (2026-12-14):** FT-031 **v1.2**, **`feature.estimate-lines: 2058`**, **seis batches** (~435 real, ~247, ~399, ~305, ~320 e ~356), pela "Reestimativa com a base real do BATCH-01". Contrato e aceite também em 1.2.

## Decisões do usuário (2026-12-11, revisão do plano)

1. **Q1, frase da linha:**
   - A linha dos amarelos e dos vermelhos mostra os motivos, com um rótulo curto por sinal.
   - Os rótulos ficam num lugar que a SPEC-032 reaproveita: `Signal.labelRes()` em `ui/components`.
   - A frase completa de cada sinal (RF-106) é da T4.
   - A C-10 fica na T3.
2. **Q2, ordem dos verdes:** alfabética, pelo nome e depois pelo pacote, como no empate dos alertas.
3. **Q3, textos:**
   - Os rótulos de permissão dizem o que o app **pode** fazer, não o que faz: "pode usar NFC", e o mesmo cuidado com a sobreposição, o SMS e o resto.
   - "Perfil de golpe", "Merece atenção" e "Nada suspeito" ficam.
4. **Q4:** os botões da T2 entram no último batch, com o teste de posição.
5. **Q5:** nenhum teste de travadas no CI. A prova é pela estrutura no Robolectric, e a medida no A54 fica como registro.

## Revisão do architect (respostas, com o motivo; detalhe no documento de arquitetura)

**1. Tamanho: ~1.570 em quatro batches** (era ~1.900 em cinco).
- **Reaproveitado da SPEC-030:**
  - o predicado de erro vai para `ui/ExpectedFailure.kt`, e o `HomeViewModelTest` não muda;
  - a nova observação depois de falha segue o mesmo padrão (`readAttempts` + `flatMapLatest` + `.catch`), com o gatilho no "Tentar de novo";
  - a forma do falso do repositório e das funções auxiliares do Compose;
  - a tela sem estado e o parâmetro de navegação;
  - o teste instrumentado entra dentro do `HomeScreenTest`, pelo `openHomeAfterAppOpenScan()`;
  - os textos, as cores e os ícones de nível da T2;
  - a cláusula do `observeLatestFinished`.
- **Por que não extrair helpers comuns:** extrair o observador genérico ou as funções dos testes mexeria em arquivos estáveis da SPEC-030 com mais linhas do que pouparia.
- **O ViewModel cai de ~470 para ~325, sem os ícones.** A T3 não varre: sem `CompletableDeferred`, sem toque duplo, sem relógio nem fuso. São 8 casos curtos (~165 linhas) com **32%** de margem: a de 63% era do ViewModel com varredura.
- **A base é a real:** cerca de 10 linhas por caso no domínio, 15 no repositório (com os helpers reaproveitados) e 13 no Compose, mais o preparo.
- **Corte de reserva:** se o BATCH-03 (~460) passar de 500 no meio, a lista recolhida e os seus três casos (~90) vão para o BATCH-04, que fica em ~440.

**2. Ícones:**
- **Pacote desinstalado:** `catch (expected: PackageManager.NameNotFoundException)` devolve `null`, e a tela mostra o espaço neutro.
  - O nome `expected` passa na `SwallowedException` (`allowedExceptionNameRegex` padrão) sem `@Suppress` e sem mexer no `detekt.yml`. É o precedente do `PackageManagerAppInventory` (SPEC-011).
  - O tipo é um só e estreito. Qualquer outra exceção sobe.
- **Cache em bytes, não em itens:** o mesmo ícone de 40 dp pesa de 6,4 KB (mdpi) a 100 KB (xxxhdpi).
  - `LruCache` com limite de **4 MiB**: cerca de 72 ícones em xxhdpi e 41 em xxxhdpi;
  - a chave é o pacote mais o tamanho em px;
  - `null` não é guardado.
- **Memória quando a tela sai:** o cache é um campo do `ScanResultViewModel`.
  - Na ida à T4, a T3 fica na pilha, e o cache também (até 4 MiB): a volta é instantânea.
  - Na volta à T2, o ViewModel é destruído, e o cache fica sem referência. Nada fica preso no processo.
  - Recusados: um cache `@Singleton` (vive até o processo morrer) e um `remember` na tela (perde o cache na rotação e na ida à T4).

**3. Ordem pura no `core-domain`:**
- **Sem texto localizado:** nenhum `Locale` padrão, nenhum `Collator`, nenhum recurso.
  - A chave do nome é `lowercase()` (que usa `Locale.ROOT`), depois NFD (`java.text.Normalizer`, do JDK) e depois sem as marcas `\p{Mn}`: "agenda", "Ágil", "Banco".
  - A NFD é do Unicode e dá o mesmo resultado na JVM e no ART.
- **O nome vem do sistema:** é o `app_snapshot.label` gravado na varredura. A função ordena esse dado e não localiza nada.
- **Ordem total garantida:**
  - as chaves são o nome normalizado, o nome cru (ordinal) e, por fim, o pacote;
  - o `ScanResult` **confere** que o pacote é único: um repetido lança `IllegalArgumentException`, que está na lista de falhas conhecidas;
  - dois apps distintos nunca comparam iguais, e a entrada embaralhada dá a mesma ordem (teste).

**4. C-10 com o release assinado com a chave de debug:**
- **Nada muda no build nem no CI:** nenhum `signingConfig`; `ci.yml` e `ponta-a-ponta.sh` iguais; o CI continua com o `app-release-unsigned.apk` e a conferência do dex.
- **A assinatura é um passo local e manual:** o `apksigner` do build-tools 36.0.0, com a chave `%USERPROFILE%\.android\debug.keystore` que o AGP gerou. A saída vai para o scratchpad da sessão, fora do repositório.
- **O APK assinado não sai da máquina:** só vai para o emulador local por `adb`. Não entra em commit, PR, issue, artefato nem upload, e é apagado depois.

**Também decidido na revisão:**
- **Nome da leitura:** `observeLatestResult` (e não `observeLatest`), porque o `RoomScanRepository` implementa as duas portas, e duas funções com a mesma assinatura e retornos diferentes não compilam.
- **Consulta:** uma `@Relation` numa `@Transaction`, que lê a varredura e os apps dela de forma coerente. A classe não é `@Entity`, então o schema não muda.
- **Junção dos motivos:** feita por recursos ("%1$s, %2$s" e "%1$s e %2$s"), e não pelo `ListFormatter`, que seguiria o idioma do aparelho.
- **Selo:** o ícone do nível no selo não tem descrição, porque o texto curto já diz o nível. A T2 da SPEC-030 continua com a descrição no semáforo.
- **T2:**
  - o lugar do indicador fica sempre ocupado pela mesma linha, com o progresso trocado por um espaço de 24 dp e o texto invisível e fora da semântica quando não há varredura;
  - os testes da SPEC-030 continuam valendo;
  - fora da varredura, sobra uma linha vazia acima de "Verificar agora";
  - recusado: o indicador dentro do botão, que mudaria o texto que os testes da SPEC-030 procuram.

## Resumo

A T3 deixa de ser vazia. Ela mostra os apps da última varredura terminada:
- primeiro os vermelhos e os amarelos, do maior score para o menor;
- depois os verdes, numa lista recolhida que o usuário abre com um toque (RF-105).

Cada linha mostra o ícone do app, o nome, o nível (cor, ícone e texto) e, nos alertas, os motivos em rótulos curtos. O toque na linha abre a T4 com o pacote; a T4 continua vazia até a SPEC-032. A tela tem os quatro estados: carregando, vazio, conteúdo e erro. A lista de 300 apps rola sem travar.

A spec também fecha duas pendências:
- a **C-10 da SPEC-022**: no APK de release, a isca `lookalike` não tem o S9;
- o **deslocamento dos botões da T2** durante a varredura.

## Decisões (D1 a D12, revistas)

| # | Decisão | Motivo |
| --- | --- | --- |
| D1 | Porta `ScanResultRepository.observeLatestResult(): Flow<ScanResult?>` no `core-data`, implementada pelo `RoomScanRepository` sobre `ScanRunWithApps` (`@Relation`, `@Transaction`). É a mesma varredura da T2 (a de maior `id`, já terminada). `null` sem varredura; `ScanResult` vazio numa varredura sem apps; nova emissão a cada gravação. Uma linha incoerente falha no fluxo | ADR-025; revisão acima |
| D2 | `ScanResult(apps)` no `core-domain` separa pelo nível. **Alertas:** score decrescente, depois o nome (sem caixa nem acento), o nome cru e o pacote. **Verdes:** em ordem alfabética, pelas mesmas chaves do nome. O pacote é único (conferido) | RF-105; Q2; resposta 3 |
| D3 | A ordem dos alertas é só pelo score. Com as faixas da §5, todo vermelho vem antes de todo amarelo. Um app confiável é verde | §5, regra 4 em 59 |
| D4 | **A linha:** ícone, nome (`app_snapshot.label`), selo do nível e, nos alertas, os motivos. Os motivos são os rótulos na ordem de S1 a S9, juntados ("Instalado fora da loja, pode usar NFC e instalado há poucos dias") e sem cortar o texto. Os verdes não têm motivos. Os rótulos ficam em `Signal.labelRes()` (`ui/components`) | Q1, Q3; RNF-06 e RNF-07; a C-10 fica conferível na tela |
| D5 | **Ícones:** `AppIconLoader` (`fun interface`) e `PackageManagerAppIconLoader` no IO; o cache `CachedAppIconLoader` (4 MiB) no ViewModel; o `AppIcon` com `produceState`; o espaço neutro enquanto carrega e quando falta o pacote | Resposta 2 |
| D6 | **"Rola sem travar":** com 300 itens no Robolectric, só uma janela composta (até 40), rolagem até o fim, chave estável numa nova emissão e ícones só das linhas compostas. `LazyColumn` com chave pelo pacote e `contentType`. `gfxinfo` no A54 como registro | Q5 |
| D7 | **Estados:** <br>• `Loading`, com "Carregando"; <br>• `Empty`, com "Ainda não verificamos seu aparelho"; <br>• `Content`, e no caso só com verdes, "Nada suspeito encontrado."; <br>• `Error`, com "Não conseguimos mostrar a lista agora. Tente de novo." e "Tentar de novo". <br>O predicado é o compartilhado com a T2. O cancelamento é relançado. A T3 não varre, mas se atualiza quando uma varredura grava | §10; resposta 1 |
| D8 | **Lista recolhida dos verdes:** fecha ao abrir a tela. O cabeçalho mostra "%d apps sem nada suspeito", com o estado "recolhida" ou "aberta". O estado sobrevive à rotação (`rememberSaveable`). Sem verdes, não há cabeçalho | RF-105 |
| D9 | **Toque:** abre a T4 com o pacote (`AppDetailRoute`), nos três níveis. A T3 chega pelo parâmetro `scanResultScreen` do `TapGuardNavHost`. Saem o item e o texto provisórios da T3 | ADR-025 |
| D10 | **C-10 à mão no emulador (BATCH-04):** release assinado só na máquina; a linha "Banco Tap Guard Teste" sem "nome parecido com o de um banco" e com os outros três motivos; o nível não é conferido. O controle positivo é o instrumentado no debug | Resposta 4 |
| D11 | **Instrumentado no `HomeScreenTest`:** cada isca esperada com "Perfil de golpe"; a `lookalike` com o motivo do banco; nenhuma isca depois de um verde; o toque abre a T4 com o pacote | §11 |
| D12 | **T2 sem deslocamento (BATCH-04):** o lugar do indicador sempre ocupado; o teste compara as posições de "Verificar agora" e de "Acho que caí em um golpe" | Q4 |

**Textos novos (`strings.xml`):**

| Uso | Texto |
| --- | --- |
| Selos vermelho / amarelo / verde | "Perfil de golpe" · "Merece atenção" · "Nada suspeito" |
| S1 · S2 · S3 | "instalado fora da loja" · "pode usar NFC" · "pode se passar por cartão" |
| S4 · S5 · S6 | "tem acessibilidade ligada" · "pode aparecer por cima de outros apps" · "instalado há poucos dias" |
| S7 · S8 · S9 | "é o app de pagamento por aproximação" · "pode ler ou receber SMS" · "nome parecido com o de um banco" |
| Junção | "%1$s, %2$s" · "%1$s e %2$s" (primeira letra maiúscula) |
| Erro · botão | "Não conseguimos mostrar a lista agora. Tente de novo." · "Tentar de novo" |
| Estado da lista dos verdes | "recolhida" · "aberta" |
| Reaproveitados | "Carregando", "Ainda não verificamos seu aparelho", "Nada suspeito encontrado.", `home_count_green`, "Resultado" |
| Sai | "App de teste" (`scan_result_provisional_app`) |

S1, S6 e S9 descrevem um fato, e S4 e S7 um estado do aparelho, por isso não levam "pode". S2, S3, S5 e S8 vêm de declaração ou de pedido de permissão e levam "pode" (Q3). "NFC" fica: é o nome que o Android usa nas configurações. O RNF-07 barra HCE e APDU.

## Escopo

| Módulo | Muda |
| --- | --- |
| `core-domain` | `ResultApp`, `ScanResult` e `ScanResultTest` (JUnit 5, Kover). **Sem dependência nova** |
| `core-data` | `ScanRunWithApps`, a consulta com a relação no `ScanRunDao`, `ScanResultRepository`, a implementação no `RoomScanRepository` e o `@Binds`. **Schema e `1.json` iguais** |
| `core-detection` | Nada |
| `app` | O predicado compartilhado; o estado e o ViewModel da T3; os ícones (`AppIconLoader`, implementação, cache, `AppIcon`, `AppIconModule`); o `RiskLevelBadge`; o `Signal.labelRes()`; a tela sem estado e a com estado; o `scanResultScreen`; os textos; o ajuste da T2; os testes |
| Sem mudança | Coletores, motor, `DefaultScanDevice`, permissões e manifestos, `decoy-app`, build, catálogo, CI |

**Limites desta fase:**
- nenhuma permissão nova, nada de `INTERNET` e nenhum dado de cartão;
- nenhuma regra de nível ou de score fora do `core-domain`;
- nenhuma biblioteca nova e nenhum `@Suppress` novo — com uma exceção decidida pelo usuário no BATCH-03: `@Suppress("TooGenericExceptionCaught")` no `askDefaultPaymentServices` do `PackageManagerAppInventory`, quando a regra do detekt passou a todos os módulos (emenda 1.4);
- continuam o detekt e o lint por variante.

## Batches

| Batch | Escopo | Código | Testes | Margem | Total | PR |
| --- | --- | --- | --- | --- | --- | --- |
| BATCH-01 | **Domínio e dados:** `ResultApp` e `ScanResult`; `ScanRunWithApps`, a consulta, `ScanResultRepository`, a implementação e o `@Binds`; `ScanResultTest` (8), `RoomScanRepositoryTest` +6, `DataModuleTest` +1; ADR-027; plano de testes | 95 | 185 | 46 (25%) | **~330** | Refs #19 |
| BATCH-02 | **Estado e carregador:** `ExpectedFailure.kt` e o `HomeViewModel` usando-o; `ScanResultUiState` e `ScanResultViewModel`; `AppIconLoader`, `PackageManagerAppIconLoader` e `AppIconModule`; `ScanResultViewModelTest` (8) e `PackageManagerAppIconLoaderTest` (2) | 161 | 210 | 64 (32% e 25%) | **~435** | Refs #19 |
| BATCH-03 | **Tela sem estado:** `ScanResultContent` com os estados, as linhas, os motivos e a lista recolhida; `RiskLevelBadge`; `Signal.labelRes()`; o espaço neutro do ícone; os textos; `ScanResultContentTest` (12) | 200 | 196 | 63 (32%) | **~460** | Refs #19 |
| BATCH-04 | **Ligação e fecho:** <br>• código: o cache e o `AppIcon`; a tela com estado; o `scanResultScreen`, com a T3 abrindo a T4; o ajuste da T2; <br>• testes: `CachedAppIconLoaderTest` (2), `ScanResultContentTest` +4 (300 itens e ícones), `TapGuardNavHostTest`, `HomeContentTest` +1, `HomeScreenTest` +1; <br>• à mão e no papel: a C-10 no emulador, a rodada no A54 e a documentação; a SPEC-031 concluída | 81 | 205 | 64 (25% e 32%) | **~350** | fecha a #19 |
| **Total** | | **537** | **796** | **237** | **~1.570** | |

> **Reestimativa depois do BATCH-01 (2026-12-11):** com a base real, o BATCH-02 e o BATCH-03 passam de 500. A divisão proposta, em seis batches, está em "Reestimativa com a base real do BATCH-01", logo abaixo. A tabela acima fica como a estimativa da versão 1.1.

Cada batch compila e passa no `./gradlew build` sozinho. O ViewModel, o carregador e a tela ficam sem uso até o BATCH-04, como na SPEC-030.

Nos PRs do BATCH-01 ao BATCH-03, só "Refs #19": nenhum Closes, Fixes ou Resolves seguido do número, nem em tabela.

## Reestimativa com a base real do BATCH-01 (2026-12-11, proposta para o usuário conferir no relatório do BATCH-02)

**A base:**
- **BATCH-01:**
  - testes de domínio e de banco: 290 linhas contra 185 estimadas, **×1,57**;
  - código Kotlin: 141 contra 95, **×1,48** (os KDocs e as quebras do detekt).
- **SPEC-030 BATCH-02:** os testes de ViewModel deram ×1,63 (375 contra 230), mais que o ×1,57. Para o `ScanResultViewModelTest` fica o maior dos dois.
- **Como se aplica:** os fatores entram sobre as linhas por arquivo do documento de arquitetura, sem a margem antiga, porque o fator real já cobre o que a margem cobria.
- **O que não escala:** o `strings.xml` (~22 linhas) entra sem fator.
- **Os testes de Compose:** na SPEC-030 eles deram ×1,32 e ×0,97. Aqui fica o ×1,57 do BATCH-01, mais conservador, como pedido.

**Com o escopo da versão 1.1:**

| Batch | Código | Testes | Total | Limite |
| --- | --- | --- | --- | --- |
| BATCH-02 (estado e carregador) | 161 × 1,48 = 238 | 165 × 1,63 + 45 × 1,57 = 340 | **~578** | passa de 500 |
| BATCH-03 (tela sem estado) | 178 × 1,48 + 22 = 285 | 196 × 1,57 = 308 | **~593** | passa de 500 |

O corte de reserva da arquitetura (a lista recolhida para o BATCH-04) tira só ~120 linhas do BATCH-03. Ele ficaria em ~470, sem folga. O BATCH-04, que com a base real já fica em ~442 (81 × 1,48 + 205 × 1,57), iria a ~565. Não basta.

**Divisão proposta: seis batches, sem mudar o comportamento nem os arquivos do contrato, só a ordem.**

| Novo | Escopo | Código | Testes | Total | PR |
| --- | --- | --- | --- | --- | --- |
| BATCH-01 | Feito: domínio e dados | 141 | 290 | **435** (real) | Refs #19 |
| BATCH-02 | **Ícones:** `AppIconLoader`, `PackageManagerAppIconLoader`, `AppIconModule` e o `CachedAppIconLoader`, que vem do BATCH-04; `PackageManagerAppIconLoaderTest` (2) e `CachedAppIconLoaderTest` (2) | 87 × 1,48 = 129 | 75 × 1,57 = 118 | **~247** | Refs #19 |
| BATCH-03 | **Estado da T3:** `ExpectedFailure.kt` e o `HomeViewModel` usando-o; `ScanResultUiState` e `ScanResultViewModel`, já com o cache (o "+2" do BATCH-04); `ScanResultViewModelTest` (8) | 88 × 1,48 = 130 | 165 × 1,63 = 269 | **~399** | Refs #19 |
| BATCH-04 | **Linha da T3:** `RiskLevelBadge`, `Signal.labelRes()`, `AppIconPlaceholder`, o `iconRes()` interno, os textos e a linha (nome, selo, motivos com a junção, um nó só e o clique); `ScanResultContentTest` com os 5 casos da linha (motivos com um, dois e muitos rótulos; a `lookalike` na ordem dos sinais; o verde sem motivos; um nó só; o clique pelo pacote em cada nível) | 105 × 1,48 + 22 = 177 | 82 × 1,57 = 128 | **~305** | Refs #19 |
| BATCH-05 | **Conteúdo da T3:** `ScanResultContent` com o título, os quatro estados, a lista dos alertas, a mensagem sem alertas e a lista recolhida com o estado salvo; `ScanResultContentTest` +7 (carregando; vazio; erro e tentar de novo; só verdes; alertas na ordem dada com os selos; recolhida e aberta; restauração do estado) | 95 × 1,48 = 141 | 114 × 1,57 = 179 | **~320** | Refs #19 |
| BATCH-06 | **Ligação e fecho:** o resto do antigo BATCH-04 (o `AppIcon` com o carregador, a tela com estado, o `scanResultScreen`, a T3 abrindo a T4, o ajuste da T2, os 300 itens, a navegação, o `HomeContentTest`, o instrumentado, a C-10, o A54 e a documentação) | 55 × 1,48 = 81 | 175 × 1,57 = 275 | **~356** | fecha a #19 |
| **Total** | | **~799** | **~1.259** | **~2.058** (contra ~1.570) | |

**Por que essa ordem:**
- **Os ícones vêm antes do ViewModel:** o `ScanResultViewModel` recebe um `AppIconLoader`. Sem o `@Binds` no mesmo PR ou num PR anterior, o grafo do Hilt do `app` não compila.
- **O cache sai do último batch** e vai para junto do carregador: os dois são do mesmo assunto e têm testes parecidos. O ViewModel já nasce com o cache.
- **A linha e o conteúdo se separam pela fronteira que os testes já têm:** os 5 casos da linha não dependem da lista, e os 7 do conteúdo usam a linha pronta.
- **Nenhum batch fica acima de ~400**, e o maior é o do ViewModel, que é o que mais erra na estimativa.

**O que muda além da ordem:**
- **A emenda 1.2 do contrato**, no início do novo BATCH-02, depois da sua conferência: só os rótulos de batch dos arquivos e das estratégias de teste. Nenhum cenário muda.
- **As tarefas abaixo** passam a ter seis itens.
- **Nos PRs do BATCH-02 ao BATCH-05**, só "Refs #19", sem nenhuma palavra de fechamento seguida do número. Só o BATCH-06 fecha a issue.

## Tarefas

Seis tarefas desde a emenda 1.2 (2026-12-14), uma por batch:

1. [x] BATCH-01 — domínio e dados, com os testes; ADR-027; `spec-031-tela-de-resultado-tests.md`.
2. [x] BATCH-02 — **ícones:**
   - `AppIconLoader`, `PackageManagerAppIconLoader` (no `IoDispatcher`, com só o `NameNotFoundException` virando `null`), `CachedAppIconLoader` (4 MiB em bytes) e o `@Binds` no `AppIconModule`;
   - `PackageManagerAppIconLoaderTest` (4), `CachedAppIconLoaderTest` (2) e `AppIconModuleTest` (1);
   - conferência por mutação; documentação do batch.
3. [x] BATCH-03 — **estado da T3:** `ExpectedFailure.kt` e o `HomeViewModel` usando-o; `ScanResultUiState` e `ScanResultViewModel` já com o cache; `ScanResultViewModelTest` (8). O `HomeViewModelTest` passa sem mudança.
4. [x] BATCH-04 — **linha da T3:** `RiskLevelBadge`, `Signal.labelRes()`, `AppIconPlaceholder`, o `iconRes()` interno, os textos da linha e a linha; `ScanResultContentTest` com os 5 casos da linha.
5. [x] BATCH-05 — **conteúdo da T3:** `ScanResultContent` com os quatro estados, só verdes e a lista recolhida com o estado salvo; os textos dos estados; `ScanResultContentTest` +7.
6. [x] BATCH-06 — **ligação e fecho:**
   - o `AppIcon`; a tela com estado e a navegação; a T2 sem deslocamento;
   - os testes dos 300 itens, da navegação, da T2 e o instrumentado;
   - **a seta do cabeçalho dos verdes** (pedido do usuário depois do review do BATCH-05), com emenda do contrato antes do código:
     - uma seta em vetor no `res/drawable` (sem `material-icons`), que muda com o estado aberto ou recolhido;
     - decorativa, sem descrição, porque o estado já vai para o leitor de tela pelo `stateDescription`;
     - com teste e conferência por mutação (a seta que não muda com o estado);
   - a C-10 no emulador (com a depuração sem fio do A54 desligada antes); a rodada no A54 (ícones e `gfxinfo`), feita antes do push, a pedido do usuário;
   - a documentação; `./gradlew build` e a validação do SDD. Fecha a #19.

## Documentação

- **ADR-027** (`decisions.md`): escrito no BATCH-01, com o status a cada batch. No BATCH-04, o ADR-025 passa a citar os dois `hiltViewModel()`.
- **Documentos e READMEs:** `SKILLS.md`, `architecture.md`, `project-reference.md`, `context.md`, `glossary.md`; os READMEs do `app`, do `core-domain` e do `core-data`.
- **Especificação e planos:** a §11 da especificação (bloco "Tela de resultado (SPEC-031)" e a C-10); o runbook (a C-10, o teste novo e as medidas); a linha C-10 do plano da SPEC-022.

## Banco

Nenhuma mudança de schema: sem coluna, sem índice, `1.json` igual. A relação lê `app_snapshot` pelo `scanId`, o prefixo da chave primária.

## Riscos e pontos em aberto

- **BATCH-03 perto do limite:** tem o corte de reserva da resposta 1.
- **Prefetch:** o teste de 300 confere uma janela de até 40 linhas, não um número exato.
- **C-10:** se o release assinado não instalar, o motivo vai para o runbook e a C-10 volta à revisão. O dex continua guardado pelo CI.
- **Frase longa:** a `full` tem seis motivos, cerca de três linhas na tela. O texto não é cortado, para nunca esconder um motivo.
- **Linha vazia na T2:** fora da varredura, o espaço reservado do indicador deixa uma linha em branco acima de "Verificar agora" (escolha da Q4).

## Critérios de aceite (resumo; detalhe em `spec-031-tela-de-resultado.acceptance.toon`)

- [ ] Separação e ordem no domínio, total e sem `Locale` (AC-001 a AC-003)
- [ ] Porta de observação: mesma varredura da T2, `null` contra a lista vazia, nova emissão, falha no fluxo, schema igual (AC-004, AC-005)
- [ ] ViewModel: estados, erro com a lista da SPEC-030, "Tentar de novo", cancelamento (AC-006 a AC-008)
- [ ] Tela: quatro estados e só verdes; linha com selo e motivos com "pode"; linguagem (AC-009 a AC-011)
- [ ] Lista recolhida com estado salvo (AC-012); toque na T4 e navegação sem Hilt (AC-013, AC-014)
- [ ] Ícones com espaço neutro, cache em bytes no ViewModel (AC-015); 300 itens (AC-016)
- [ ] Instrumentado da T3 (AC-017); C-10 sem mudar o build nem o CI (AC-018); T2 sem deslocamento (AC-019)
- [ ] Limites da fase, qualidade e documentação (AC-020, AC-021)

## Conferência do BATCH-01 — 2026-12-11

- **Entrou:**
  - `ResultApp` e `ScanResult` (`core-domain`), com a ordem e a recusa do pacote repetido;
  - `ScanRunWithApps`, `ScanRunDao.observeLatestFinishedWithApps()` (`@Transaction`), `ScanResultRepository` e o `RoomScanRepository` com as três portas;
  - o `@Binds`;
  - o ADR-027 e a documentação do batch.
- **Testes:**
  - `ScanResultTest`: 8;
  - `RoomScanRepositoryTest`: +7, total 21 (o 7º é a T2 e a T3 na mesma varredura, pedida pelo usuário: emenda 1.1 do contrato);
  - `DataModuleTest`: +1, total 6.

  Nenhum teste só no CI.
- **Mutações:** as 14 caíram, com controle antes e resultados novos exigidos (plano de testes).
- **Tamanho real:** 431 linhas adicionadas e 4 removidas (141 de código e 290 de testes, sem Markdown nem artefatos do SDD), contra ~330 estimadas (95 + 185 + 46 de margem): 31% acima, e abaixo de 500.
  - **O código (+46):** os KDocs da porta, da consulta e do `ScanResult`, e o mapeamento em forma de argumentos nomeados, que o `MaxLineLength` pediu.
  - **Os testes (+105):**
    - no `RoomScanRepositoryTest`, 151 linhas contra 90: um caso a mais, o helper do `app_snapshot` incoerente e as quebras de linha do detekt;
    - no `ScanResultTest`, 130 contra 85: listas de quatro a sete apps por caso.
  - **Para os BATCH-02 a BATCH-04:** a margem de testes de 25% foi pouca para testes de repositório com Room. Os testes de ViewModel já levam a margem maior da SPEC-030.
- **Divergências do contrato** (nenhuma de comportamento):
  - o `RoomScanRepositoryTest` tem 7 cenários, e não 6 (emenda 1.1);
  - o caso de acento ganhou "Alto" para pegar a M3.

## Conferência do BATCH-02 — 2026-12-14

- **Entrou:**
  - `AppIconLoader` (`fun interface`) e `PackageManagerAppIconLoader`: a leitura e o desenho no `IoDispatcher`, e só o `NameNotFoundException` virando `null`;
  - `CachedAppIconLoader`: `LruCache` de 4 MiB em bytes, chave pacote e tamanho;
  - `AppIconModule` com o `@Binds`;
  - a emenda 1.2 (contrato, spec e aceite) e a documentação do batch: ADR-027 com os ícones, SKILLS.md, architecture.md e o README do `app`.
- **Testes:**
  - `PackageManagerAppIconLoaderTest`: 4;
  - `CachedAppIconLoaderTest`: 2;
  - `AppIconModuleTest`: 1.

  Nenhum teste só no CI.
- **Mutações:** as 10 caíram, com controle antes e resultados novos exigidos (plano de testes).
  - Na M4 (`catch (expected: Exception)`), o detekt passou, e quem pegou foi o teste.
  - A M5 rodou de novo depois da mudança do review no caso da thread, e caiu.
- **Review:**
  - dois achados de aviso: os avisos de compilação do `UnconfinedTestDispatcher` sem `@OptIn` e esta conferência, que faltava;
  - uma sugestão: o `assertNotSame` com mensagem.

  Os três foram corrigidos.
- **Build:** `./gradlew build --rerun-tasks` verde, com ktlint, detekt, `lintDebug`, `lintRelease` e `lintVitalAnalyzeRelease`. `validate-spec.sh` com as 62 especificações válidas.
- **Tamanho real:** 364 linhas adicionadas e nenhuma removida (136 de código e 228 de testes, sem Markdown nem artefatos do SDD), contra ~247 (129 + 118): 46% acima, e abaixo de 500.
  - **O código (+7):** dentro do fator ×1,48.
  - **Os testes (+110, ×1,93 sobre os 118):**
    - **três casos a mais da emenda 1.2** (~55 linhas): a thread de IO, outra exceção subindo e o `AppIconModuleTest`;
    - **o caso do limite em bytes** (~30 linhas): oito ícones pequenos, cinco de 1 MiB e a conferência dos pesos, para pegar também um limite em itens pequeno (M2b);
    - **o drawable que anota o desenho** e o executor com nome.
  - **Para os BATCH-03 a BATCH-06:** o código seguiu o fator. Os testes passaram dele, por causa de cenários pedidos depois da estimativa. O BATCH-03 (~399, com o ViewModel em ×1,63) tem folga de ~100 linhas até 500.
- **Brecha do detekt fechada antes do push (emenda 1.3):**
  - o `app/detekt.yml` recusa `Exception`, `RuntimeException` e `Throwable` com qualquer nome de variável;
  - a `SwallowedException` continua aceitando `expected`;
  - nenhum código atual caiu na regra;
  - M4, M4b e M4c recusadas pelo detekt e pegas pelos testes (plano de testes).
- **Divergências do contrato:** só as das emendas 1.2 e 1.3, nenhuma de comportamento.

## Conferência do BATCH-03 — 2026-12-14

- **Antes do estado da T3, num commit próprio (emenda 1.4): a configuração comum do detekt** (`config/detekt/detekt.yml`).
  - **Regras:** a `TooGenericExceptionCaught` em `'^$'` e as isenções de pasta de teste que se repetiam.
  - **Arquivos por módulo:** o `app` e o `core-domain` usam a comum e o próprio arquivo por cima; o `core-data`, o `core-detection`, o `core-nfc` e o `decoy-app` usam só a comum.
  - **`core-domain`:** repõe as listas padrão, porque `**/src/test*/**` casaria com o `src/testFixtures`. Nenhuma outra regra mudou (sondas no plano de testes).
  - **O único código que caiu:** o `catch (expected: RuntimeException)` do `PackageManagerAppInventory`, com `@Suppress` pontual por decisão do usuário.
  - **Prova:** a mutação no `core-data` foi recusada pelo detekt.
- **Entrou:**
  - `ui/ExpectedFailure.kt` (o predicado movido sem mudança) e o `HomeViewModel` usando-o;
  - `ScanResultUiState` e `ScanResultViewModel`: só leitura, "Tentar de novo" e o cache de ícones do ViewModel;
  - as emendas 1.5 do contrato e 1.3 do aceite;
  - a documentação do batch.
- **Testes:**
  - `ScanResultViewModelTest`: 11 (8 do contrato e 3 pedidos pelo usuário), no Robolectric por causa do `LruCache`;
  - `HomeViewModelTest`: 17, sem mudança.

  Nenhum teste só no CI.
- **Mutações:** as 9 caíram, com controle antes e resultados novos exigidos (plano de testes).
- **Review:** dois achados de aviso, só de documentação, corrigidos: o `@Suppress` novo no README do `core-detection` e esta conferência.
- **Build:** `./gradlew build --rerun-tasks` verde, com ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, o lint de cada variante e o `koverVerify` (97,39% no `core-domain`). `validate-spec.sh` válido.
- **Tamanho real do estado da T3:** 343 linhas adicionadas e 16 removidas (111 de código e 232 de testes, sem Markdown nem artefatos do SDD), contra ~399 (130 + 269): 14% abaixo.
  - **O código (-19):** o `ScanResultViewModel` ficou menor que o previsto, com a leitura numa função só.
  - **Os testes (-37):**
    - o teste ficou mais curto que o fator ×1,63, mesmo com 3 casos a mais;
    - a T3 não tem varredura nem relógio, e os falsos são mais simples que os da T2.
- **À parte, a configuração do detekt:**
  - 94 linhas adicionadas e 63 removidas em `.yml` e `.kts`;
  - mais 7 linhas de Kotlin no `PackageManagerAppInventory` (o `@Suppress` e o KDoc).

  Fora da estimativa do batch.
- **Divergências do contrato:** só as das emendas 1.4 e 1.5, nenhuma de comportamento.

## Conferência do BATCH-04 — 2026-12-15

- **Antes do código, num commit próprio: a emenda 1.6 do contrato e a 1.4 do aceite.** Pedidos do usuário:
  - o 6º caso, a linha sem ícone mostrando o quadrado neutro, com o `testTag` `app-icon-placeholder` no `AppIconPlaceholder`;
  - os nove rótulos exatos;
  - o texto do selo de cada nível no nó unido;
  - o verde com sinais.
- **Entrou, um commit por tarefa:**
  - `RiskLevelBadge` (cor, ícone sem descrição e texto curto) e o `iconRes()` do `RiskLevelIndicator` como `internal`;
  - `Signal.labelRes()` em `ui/components`, com "pode" só em S2, S3, S5 e S8;
  - a frase dos motivos: os rótulos na ordem de S1 a S9, juntados por `scan_result_reasons_join` e `scan_result_reasons_join_last`, sem `ListFormatter`;
  - `ScanResultRow` (`internal`, sem estado) e `AppIconPlaceholder`;
  - os textos no `strings.xml`, cada um no commit da tarefa que o usa (3 selos, 9 rótulos e 2 junções);
  - a documentação do batch.
- **Testes:** `ScanResultContentTest` com 6 (5 do contrato e 1 da emenda 1.6). Nenhum teste só no CI.
- **Mutações:** as 13 caíram, com controle antes e resultados novos exigidos (plano de testes).
- **Review:** nenhum achado de erro nem de aviso.
  - Conferido: os arquivos do contrato, nenhum `@Suppress` novo, nenhuma mudança de build nem de schema, e nenhum S1 a S9, HCE, APDU nem "score" no `strings.xml`.
  - Uma sugestão, sem mudança: um alerta sem sinais (o `RiskResult` não proíbe, mas o motor não gera) fica sem frase, e nenhum teste o cobre.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação. Inclui ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, o lint de cada variante e o `koverVerify`. `validate-spec.sh` com as 62 especificações válidas.
- **Tamanho real:** 396 linhas adicionadas e 1 removida (186 de Kotlin, 22 do `strings.xml` e 188 de testes, sem Markdown nem artefatos do SDD), contra ~305 (177 + 128): 30% acima, e abaixo de 500.
  - **O código (+31, 208 contra 177):** os KDocs do selo, dos rótulos, do quadrado e da linha; a constante do `testTag`; as quebras de linha do ktlint nos modificadores.
  - **Os testes (+60, 188 contra 128):**
    - o 6º caso, da emenda 1.6;
    - o caso dos nove sinais, com a frase de três linhas escrita à mão;
    - a conferência do nó unido de cada nível;
    - as funções auxiliares (`show`, `app` e `assertRowNode`), que o BATCH-05 reaproveita.
- **Divergências do contrato:** só as da emenda 1.6, nenhuma de comportamento.

## Conferência do BATCH-05 — 2026-12-15

- **Antes do código, num commit próprio: a emenda 1.7 do contrato e a 1.5 do aceite.** Pedidos do usuário:
  - o 8º caso, o toque numa linha pelo conteúdo;
  - a ordem dos alertas, do cabeçalho e dos verdes abertos;
  - o fechar de novo e o papel de botão do cabeçalho;
  - a restauração por um `SaveableStateRegistry` no teste, porque o `StateRestorationTester` pede o `ui-test-manifest`;
  - a chave pela posição deixada para o teste de nova emissão do BATCH-06.
- **Entrou, um commit por tarefa:**
  - `ScanResultContent` sem estado: carregando com o progresso descrito, vazio, erro com "Tentar de novo" e o conteúdo num `LazyColumn`, com os alertas na ordem do domínio ou "Nada suspeito encontrado."; chave pelo pacote e `contentType`;
  - a lista recolhida dos verdes: o cabeçalho "N apps sem nada suspeito" como botão, com "recolhida" ou "aberta"; os verdes só abaixo dele e só com a lista aberta; o estado num `rememberSaveable` fora da lista; sem verdes, nenhum cabeçalho;
  - os textos no `strings.xml`, cada um no commit da tarefa que o usa (o erro, "Tentar de novo", "recolhida" e "aberta");
  - a documentação do batch.
- **Só verdes:** "Nada suspeito encontrado." e os verdes a um toque, no cabeçalho recolhido (D7 e D8).
- **Testes:** `ScanResultContentTest` com 14 (6 do BATCH-04 e 8 novos: 7 do contrato e 1 da emenda 1.7). Nenhum teste só no CI.
- **Mutações:** 11 de 12 caíram, com controle antes e resultados novos exigidos. A M5, a chave pela posição, sobreviveu como previsto, e fica com o `key-keeps-the-same-row-on-new-emission-AC-016` do BATCH-06 (plano de testes).
- **Review:** nenhum achado de erro nem de aviso.
  - Conferido: os arquivos do contrato, nenhum `@Suppress` novo, nenhuma mudança de build nem de schema, e nenhum S1 a S9, HCE, APDU nem "score" no `strings.xml`.
  - Uma sugestão, sem mudança: o cabeçalho dos verdes só tem o texto, sem um sinal visual de que abre e fecha. O leitor de tela recebe o botão e o estado; quem enxerga, só o texto. O contrato não pede ícone, e não há `material-icons`.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação. Inclui ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, o lint de cada variante e o `koverVerify`. `validate-spec.sh` com as 62 especificações válidas.
- **Tamanho real:** 364 linhas adicionadas e 7 removidas (163 de Kotlin, 8 do `strings.xml` e 193 de testes, sem Markdown nem artefatos do SDD), contra ~320 (141 + 179): 14% acima, e abaixo de 500.
  - **O código (+30, 171 contra 141):** o KDoc do conteúdo e do cabeçalho; as chaves nos ramos do `when`, que o ktlint pede; os argumentos em linhas próprias, pelo limite de linha do detekt.
  - **Os testes (+14, 193 contra 179):** o 8º caso, da emenda 1.7, e o registro de estado da restauração (~25 linhas) no lugar do `StateRestorationTester`. As 7 linhas removidas são a montagem da tela do BATCH-04, que virou a função comum `setContent`.
- **Divergências do contrato:** só as da emenda 1.7, nenhuma de comportamento.

## Conferência do BATCH-06 — 2026-12-15

- **Antes do código, num commit próprio: a emenda 1.8 do contrato e a 1.6 do aceite.**
  - **A seta em vetor do cabeçalho dos verdes** (a nota do review do BATCH-05): `ic_expand_more` e `ic_expand_less`, decorativa. O desenho vai numa chave de semântica que só os testes leem. Tem o cenário `greens-header-arrow-follows-the-state-AC-012`.
  - **O carregador que devolve `null`:** o 6º caso do BATCH-04 passa a ter um carregador com um ícone para um pacote e `null` para o outro.
  - **A chave pela posição:** conferida pelo lugar da mesma linha na tela.
  - **O `ScanResultContent` sem o `listState`:** com o carregador, seriam seis parâmetros, e o detekt recusa (`LongParameterList`, sem `@Suppress`). A lista virou `LazyListScope.resultItems`.
  - **Os rótulos das iscas** ficam escritos à mão no instrumentado.
- **Entrou, um commit por tarefa:**
  - o `AppIcon` na linha: o ícone pedido por `produceState` só quando a linha é composta, com o quadrado neutro enquanto carrega e com `null`;
  - a `ScanResultScreen` com estado (`hiltViewModel()` e `collectAsStateWithLifecycle`), com o "Tentar de novo" e o cache do ViewModel; saíram o item provisório e "App de teste";
  - a T3 no `TapGuardNavHost` pelo `scanResultScreen`: "Ver apps" leva a ela, e o toque numa linha abre a T4 com o pacote; o pacote provisório ficou só para a T9;
  - a seta em vetor no cabeçalho dos verdes;
  - os botões da T2 sem deslocamento: o lugar de "Verificando seu aparelho…" fica sempre ocupado (texto invisível e fora da semântica sem varredura).
- **Testes:**
  - **Robolectric:** 129 testes unitários do `app` passando; o `ScanResultContentTest` com 19.
  - **Instrumentado:** o `HomeScreenTest` com a T3 e as iscas, verde no emulador da API 37 junto com os outros 10. No CI, roda no job "Ponta a ponta".
  - **Um caso antigo da navegação ajustado:** a T2 ficou 40 dp mais alta (plano de testes).
- **Mutações:** 11 de 11 pegas, com controle antes e resultados novos exigidos. Entre elas, a chave pela posição, que tinha sobrevivido no BATCH-05. A M11 (a pintura da seta fixa, com a chave seguindo o estado) sobreviveu na primeira rodada. Caiu na segunda, depois que o caso da seta passou a comparar as imagens do nó por `captureToImage` com `@GraphicsMode(NATIVE)` (pedido do usuário antes do push).
- **C-10 (2026-12-15, emulador da API 37):** conferida, com a depuração sem fio do A54 desligada e o adb sem nenhum aparelho antes.
  - O release foi assinado com a chave de debug local no scratchpad e passou no `apksigner verify`; o pacote ficou sem `DEBUGGABLE`.
  - Na T3, "Banco Tap Guard Teste" tem "Perfil de golpe" e "Instalado fora da loja, pode usar NFC e instalado há poucos dias", **sem "nome parecido com o de um banco"**.
  - Nenhuma mudança no `build.gradle.kts`, no `ci.yml` nem no `ponta-a-ponta.sh`. Os pacotes foram desinstalados, o APK assinado apagado e o emulador desligado.
  - Registro no runbook e na linha C-10 do plano da SPEC-022.
- **Rodada no A54 (2026-12-15, antes do push, a pedido do usuário; só o app de debug, sem isca, sem nomes de apps):** registro no runbook › "T3 no aparelho (SPEC-031)".
  - 113 apps: 0 vermelhos, 13 amarelos e 100 verdes.
  - Do toque em "Ver apps" ao último quadro da T3: ~790 ms nas três rodadas, com a animação.
  - Rolagem até o fim com os verdes abertos e o cache frio: 1.226 quadros, 2,28% lentos, percentil 90 de 17 ms.
  - Ícones: nenhum quadrado neutro 1,5 s depois de cada arrasto, nos cinco pontos medidos.
  - O app foi desinstalado, com `adb disconnect` no fim.
- **Review:**
  - **Um achado, corrigido:** o KDoc da `MainActivity` falava só do `hiltViewModel()` da T2.
  - **Conferido:** os dois `hiltViewModel()` só nos padrões dos parâmetros do `NavHost` (AC-020); nenhum `@Suppress` novo; nenhuma permissão nova; nenhuma biblioteca nova; nenhum resto de `scan_result_provisional_app` nem do `listState`. O ícone e o quadrado têm o mesmo tamanho, então a linha não pula quando o ícone chega.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação. Inclui ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, o lint de cada variante e o `koverVerify`. `validate-spec.sh` com as 62 especificações válidas.
- **Tamanho real:** 451 linhas adicionadas e 100 removidas (148 de Kotlin, 20 dos dois vetores, 1 removida do `strings.xml` e 283 de testes, sem Markdown nem artefatos do SDD), contra ~356 (81 + 275): 27% acima, e abaixo de 500. Eram 431 antes das 20 linhas da comparação das imagens da seta, pedida antes do push.
  - **O código (+87, 168 contra 81):**
    - a seta da emenda 1.8 (o cabeçalho numa `Row` com o `Icon` e a chave, ~25 linhas, e os 20 dos dois vetores), que a estimativa não tinha;
    - a lista em `LazyListScope.resultItems`, que reindentou ~30 linhas, contadas como removidas e adicionadas;
    - os KDocs do `AppIcon`, da tela com estado e do aviso da T2.
  - **Os testes (+8, 283 contra 275):** 263 até a conferência e 20 da comparação das imagens da seta.
- **Divergências do contrato:** só as da emenda 1.8, nenhuma de comportamento.

## Fecho da SPEC-031 — 2026-12-15

- **Seis batches:** a T3 lista os apps da última varredura, a mesma da T2, com os alertas por score, o selo do nível e os motivos em português, e os verdes numa lista recolhida. Os ícones são lidos só para as linhas à vista. O toque abre a T4 com o pacote, e a C-10 foi conferida.
- **Tamanho real da spec:** 2.349 linhas adicionadas (431, 364, 343, 396, 364 e 451, sem Markdown nem artefatos do SDD; a configuração comum do detekt do BATCH-03 fica à parte):
  - contra ~1.570 da primeira estimativa (quatro batches): 50% acima;
  - contra ~2.058 da reestimativa da emenda 1.2 (seis batches): 14% acima.
  - O excesso veio dos cenários pedidos depois das estimativas (as emendas 1.4 a 1.8), dos KDocs e das quebras de linha do ktlint e do detekt.

