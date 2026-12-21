# Plan: SPEC-032 — Detalhe do app (T4)

> **Status: aprovada pelo usuário em 2026-12-16, com dois ajustes registrados antes do código** (emenda 1.1 do contrato e 1.3 do aceite): a conferência de "ainda instalado" no `ON_RESUME` e nunca no `ON_START`, com um teste de pausar e retomar sem parar; e a mensagem "Não foi possível abrir essa tela neste celular." quando a tela do sistema não existe. BATCH-01 na branch `spec-032-detalhe-do-app-batch-01`; BATCH-02 na `spec-032-detalhe-do-app-batch-02`; BATCH-03 na `spec-032-detalhe-do-app-batch-03`; BATCH-04 na `spec-032-detalhe-do-app-batch-04`. **Divisão do BATCH-04 em BATCH-04 e BATCH-05 aprovada pelo usuário em 2026-12-21** (emenda 1.4 do contrato, 1.3 da spec e 1.4 do aceite), com a estimativa da SPEC-032 em ~1.850.
> [Issue #20](https://github.com/Valossa515/tap-guard/issues/20) · RF-106 e RF-107 · linha T4 e "estados obrigatórios" da §10 · Etapa 3, terceira spec. Depende da SPEC-031 (#19), fechada.
> A #20 foi movida com `gh project item-edit` de "Backlog" para **"Em andamento"** no [Project 2](https://github.com/users/Valossa515/projects/2) antes deste plano. Uma nova consulta devolveu "Em andamento". Branch `spec-032-detalhe-do-app` criada a partir da `main` atualizada (`118e9ec`).
> FT-032 **v1.2** (decisões do usuário e revisão do architect, 2026-12-16), `interface: ui`, **`feature.estimate-lines: 1600`** (era 1.300), **quatro batches** (~375, ~408, ~380 e ~430).
> Decisões técnicas: `spec-032-detalhe-do-app-architecture.md`. Contrato: `.agent/specs/contracts/spec-032-detalhe-do-app.contract.toon` (v1.0). ADR-028 (proposta).

## Decisões do usuário (2026-12-16, revisão do plano)

1. **Frases (D1):** o conteúdo das nove foi aprovado, com dois ajustes:
   - cada uma vira **duas frases curtas**: primeiro o que o app pode fazer (ou o fato), depois por que isso importa num golpe. O "pode", o "costuma" e o "que o Tap Guard conhece" ficam onde estavam;
   - o **S7** passa a "É o app escolhido para pagar por aproximação neste celular, mas não é uma carteira conhecida. Alguns apps de golpe pedem para ocupar esse lugar."

   As nove versões novas estão na tabela da D1.
2. **Desinstalar (D2): opção A**, `ACTION_DELETE` com `REQUEST_DELETE_PACKAGES`, com o `MergedManifestTest` exigindo a permissão. O architect registra num ADR, com as fontes e a ressalva da página da Play lida pela metade.
3. **App verde (Q1):** "Nada suspeito encontrado." no lugar das frases dos sinais.
4. **Botões (Q2):** "Desinstalar" e "Ver nas configurações".
5. **Pacote (Q3):** o "Pacote: …" sai da tela.
6. **Conferência à mão (Q4):** o desinstalar é conferido só no emulador; nada é desinstalado do A54.

## Revisão do architect (2026-12-16; detalhe no documento de arquitetura)

1. **"Verificar agora" na T4:**
   - O `NavHost` grava um pedido no `savedStateHandle` da entrada da T2 e volta com `popBackStack<HomeRoute>(inclusive = false)`: nada fica preso, e a T2 não é empilhada de novo.
   - A T2 lê o pedido na composição e o atende uma vez pelo `onScanNowClick` do `HomeViewModel`, que já está vivo na pilha (sem `init` de novo). Se a varredura da abertura ainda roda, a trava do toque duplo ignora o pedido: **uma varredura só**.
   - O `homeScreen` passa a receber um `HomeScanRequest`.
   - Recusados: a T4 com o `ScanDevice`; o `SavedStateHandle` do ViewModel (não é garantido o mesmo da entrada); o ViewModel da T2 pego dentro da T4.
2. **"Ainda instalado":**
   - É conferido por `getApplicationEnabledSetting`, que lança `IllegalArgumentException` para um pacote ausente: a documentação do Android diz isso, e o Robolectric 4.18 faz o mesmo. O `getPackageInfo(String, Int)` está obsoleto desde a API 33 e pediria `@Suppress`.
   - O gatilho é o `LifecycleEventEffect(ON_RESUME)` na tela com estado; o primeiro vem na abertura.
   - No ViewModel, "desinstalado" tem prioridade, e "ainda não conferido" mostra o conteúdo, sem piscar o `Loading`.
   - Testado no `AppDetailViewModelTest` com um falso que conta as chamadas.
   - **Desinstalado com a T4 aberta, sem sair dela:** só aparece na próxima volta ao primeiro plano. Um receptor de pacote removido foi recusado.
3. **Confiável:**
   - `AppDetailActions.onTrustClick: ((String) -> Unit)? = null`.
   - O botão "Marcar como confiável" já existe no `AppDetailContent`, mas só aparece com a ação preenchida. A `AppDetailScreen` da SPEC-032 passa nulo, então na tela não aparece.
   - Os dois casos são testados. A SPEC-033 **só passa a ação**.
4. **Estimativa:**
   - **~1.600** pelos arquivos do contrato, contra ~1.300 do plano: o ViewModel tem 13 casos, e entraram o teste do módulo e o efeito do pedido na T2.
   - Os quatro batches ficam com ~375, ~408, ~380 e ~430.
   - **Corte de reserva:** a conferência de "instalado" vai ao BATCH-03 se o BATCH-02 passar de 470.
5. **Também decidido:**
   - o pacote entra no ViewModel por **injeção assistida** (`hiltViewModel(creationCallback)`, conferido no `hilt-lifecycle-viewmodel-compose` 1.4.0), padrão novo registrado no ADR-028 e no SKILLS;
   - a busca pelo pacote fica no ViewModel (não é regra; o `core-domain` não muda);
   - a T4 não tem cache de ícone;
   - o lançamento dos intents tem um `catch (expected: ActivityNotFoundException)` estreito.

## Resumo

A T4 deixa de ser vazia. Ela mostra um app da última varredura, aberto pelo pacote (a rota `AppDetailRoute(packageName)` já existe e a T3 já navega para ela):
- o ícone, o nome e o selo do nível (`AppIcon`, `RiskLevelBadge`), que já vêm prontos da varredura;
- cada sinal encontrado explicado numa frase própria, em linguagem simples (RF-106);
- as ações (RF-107): **desinstalar** e **ver nas configurações**, que só abrem telas do sistema. **Marcar como confiável** fica para a SPEC-033 (D3).

É o **primeiro marco demonstrável** da #20: a isca aparece vermelha, com a explicação de cada sinal, num teste instrumentado do job "Ponta a ponta" (D5).

## O que é reaproveitado

| Já existe | De onde | Uso na T4 |
| --- | --- | --- |
| `ScanResultRepository.observeLatestResult()` | SPEC-031, ADR-027 | A fonte dos dados: a mesma varredura da T2 e da T3, filtrada pelo pacote (D4) |
| `Throwable.isExpectedFailure()` | `ui/ExpectedFailure.kt` | O erro da leitura, com o mesmo predicado da T2 e da T3 |
| `Signal.labelRes()` | `ui/components/SignalLabel.kt` | As frases ficam no mesmo arquivo, como `Signal.explanationRes()` (D1) |
| `RiskLevelBadge` e `RiskLevel.toUi()` | SPEC-031, SPEC-030 | O selo do nível (cor, ícone e texto) |
| `AppIcon`, `AppIconPlaceholder`, `AppIconLoader` | SPEC-031 BATCH-02 e BATCH-06 | O ícone, com o espaço neutro para um pacote sem ícone |
| Tela sem estado no Robolectric sem Hilt, a com estado só como padrão do parâmetro do `NavHost`, o `hiltViewModel()` coberto só pelo instrumentado | ADR-025, SKILLS › "Hilt only in the instrumented test" | `AppDetailContent` sem estado e um terceiro parâmetro `appDetailScreen` no `TapGuardNavHost` |
| Leitura que assina de novo depois da falha (`readAttempts` + `flatMapLatest` + `.catch`) | `ScanResultViewModel` | "Tentar de novo" da T4 |
| `HomeScreenTest` instrumentado com `openHomeAfterAppOpenScan()` e os rótulos das iscas escritos à mão | SPEC-031 BATCH-06 | O teste do marco (D5) continua o caminho T2 → T3 → T4 |
| Textos "Carregando", "Tentar de novo", "Verificar agora", "Nada suspeito encontrado.", "Detalhe do app" | SPEC-030 e SPEC-031 | Os estados e as ações da T4 |

## Decisões (D1 e D2 decididas pelo usuário em 2026-12-16; D3 a D5 em revisão do architect)

### D1 — As nove frases dos sinais (RF-106), aprovadas

Duas frases curtas por sinal (decisão 1 do usuário): **primeiro o que o app pode fazer** (ou o fato), **depois por que isso importa num golpe**. O mesmo cuidado do "pode" da T3: os sinais de declaração ou de permissão (S2, S3, S5 e S8) dizem o que o app **pode** fazer, nunca que faz; os outros dizem um fato (S1, S6, S9) ou um estado do aparelho (S4, S7). Nenhuma frase diz que o app é um golpe: diz que um golpe **usa** aquele recurso.

| Sinal | Rótulo curto da T3 (já existe) | Texto da T4 (novo, aprovado) |
| --- | --- | --- |
| S1 | instalado fora da loja | **"Foi instalado fora de uma loja de apps confiável. Apps de golpe costumam chegar assim, por um link ou arquivo enviado por mensagem."** |
| S2 | pode usar NFC | **"Pode usar o NFC, a aproximação do celular. Apps de golpe usam isso para ler o cartão encostado no aparelho."** |
| S3 | pode se passar por cartão | **"Pode fazer o celular funcionar como um cartão na maquininha. Golpes usam isso para pagar com o cartão de outra pessoa."** |
| S4 | tem acessibilidade ligada | **"Tem a acessibilidade ligada, então pode ver o que aparece na tela e tocar por você. Apps de golpe usam isso para ler senhas e controlar o celular."** |
| S5 | pode aparecer por cima de outros apps | **"Pode aparecer por cima de outros apps. Golpes usam isso para cobrir o app do banco com uma tela falsa que pede a sua senha."** |
| S6 | instalado há poucos dias | **"Foi instalado nos últimos 7 dias. No golpe por aproximação, o app costuma ser usado logo depois de instalado, a pedido de alguém que se passa pelo banco."** |
| S7 | é o app de pagamento por aproximação | **"É o app escolhido para pagar por aproximação neste celular, mas não é uma carteira conhecida. Alguns apps de golpe pedem para ocupar esse lugar."** (texto do usuário) |
| S8 | pode ler ou receber SMS | **"Pode ler ou receber SMS. Golpes usam isso para pegar os códigos de confirmação que o banco manda por mensagem."** |
| S9 | nome parecido com o de um banco | **"Tem o nome parecido com o de um banco, mas não é um dos apps oficiais que o Tap Guard conhece. Apps de golpe se disfarçam assim."** |

O S2 é o exemplo do usuário, palavra por palavra. Cada texto é **um recurso só** com as duas frases (uma linha na tela), para a ordem das frases nunca se separar.

Por que cada uma não afirma mais do que o app sabe:
- **S1:** "loja confiável" é a lista `TrustedStores`; o app não sabe de onde o arquivo veio, por isso "costumam" (ADR-026: o NGate "was never available on the official Google Play store").
- **S2 e S3:** são declarações no manifesto. O app não sabe se o recurso é usado; "pode" e "um golpe usa" (e não "este app usa"). O S3 vale também para o serviço desligado (ADR-018), e "pode" continua certo.
- **S4:** o serviço está ligado, mas o que ele vê depende do que declara (a isca `full` não lê a tela); por isso "pode ver". A fonte do "golpe usa" é o RatOn (ADR-026).
- **S5 e S8:** a permissão é pedida, não necessariamente concedida; "pode".
- **S6:** a fonte é o ADR-026 (instalação guiada por telefone e uso logo em seguida). "Costuma" porque um app legítimo novo também tem S6 (limitação aceita no ADR-026).
- **S7:** "alguns apps de golpe pedem para ocupar esse lugar" é a variante do NGate com HandyPay ("only to be made the default payment app", ESET, ADR-026). Não diz que este app pede.
- **S9:** o app só conhece os pacotes de `KnownBanks`; um app oficial novo de um banco pode faltar na lista. Por isso "que o Tap Guard conhece", e não "é falso".

Regras de texto: português do Brasil, em `strings.xml`, sem "S1" a "S9", "score", "HCE" nem "APDU". "NFC" fica, como na T3 (é o nome das configurações do Android). As frases ficam em `SignalLabel.kt`, em `Signal.explanationRes()` ao lado de `Signal.labelRes()`, com um `when` exaustivo: um sinal novo sem frase não compila.

Na tela, cada sinal aparece numa linha própria, na ordem de S1 a S9 (a mesma dos motivos da T3), abaixo de "O que encontramos neste app:".

### D2 — Desinstalar: **A, `ACTION_DELETE` com `REQUEST_DELETE_PACKAGES`** (decisão 2 do usuário)

O `MergedManifestTest` passa a exigir a permissão. O architect registra num ADR, com as fontes (abaixo) e a ressalva da página da Play lida pela metade. A comparação que levou à escolha:

| | **A. `Intent.ACTION_DELETE` + `REQUEST_DELETE_PACKAGES`** | **B. `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`, sem permissão** |
| --- | --- | --- |
| O que o usuário vê | O diálogo do sistema "Desinstalar este app?" com OK e Cancelar: **um toque** até a confirmação | A tela de informações do app no sistema; ele precisa achar "Desinstalar" e confirmar: **dois toques**, e o botão muda de lugar conforme o fabricante |
| As duas ações do RF-107 | Continuam distintas: "Desinstalar" abre o diálogo, "Ver nas configurações" abre as informações | Viram a mesma tela. Ou os dois botões fazem a mesma coisa, ou o RF-107 muda para uma ação só ("Ver nas configurações para desinstalar") |
| Permissão nova | `android.permission.REQUEST_DELETE_PACKAGES`, nível **normal**: concedida na instalação, sem pedido na tela. Desde o targetSdk 28, sem ela o `UninstallerActivity` do sistema recusa em silêncio (só uma linha no log, nenhum diálogo), por isso o `MergedManifestTest` passa a exigi-la | Nenhuma |
| Regras da Play Store | **Não está** na lista de permissões restritas nem no formulário de declaração (a página "Permissions and APIs that Access Sensitive Information" lista SMS, registro de chamadas, localização, `QUERY_ALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES`, armazenamento, sensores e acessibilidade). Aparece na lista pública de permissões do app na Play. A regra da Play que proíbe impedir a desinstalação é da acessibilidade, não se aplica aqui | Nada |
| Regra do projeto | "Nunca desinstalar sozinho, só abrir a tela do sistema": cumprida, quem confirma é o usuário no diálogo do sistema | Cumprida |
| Custo | A permissão no manifesto do `app` (nunca no `core-detection`), o `MergedManifestTest`, o SKILLS › Permissions, a §8 da especificação e o ADR | Menor; mas a §4 (RF-107) e a linha T4 mudam |
| Onde mais serve | A F4 (emergência) tem o passo "desinstalar o app suspeito" e pode reaproveitar o mesmo atalho | A F4 também pode usar, com os mesmos dois toques |

`ACTION_UNINSTALL_PACKAGE` fica fora: está obsoleta desde a API 29. Nas APIs 26 e 27 o sistema não confere a permissão, e o diálogo abre igual.

**Recomendação: A.** O usuário da T4 está com um app de "Perfil de golpe" na frente e, muitas vezes, sob pressão de quem ligou se passando pelo banco: um toque até a confirmação do sistema é o caminho mais curto e mais claro, e as duas ações do RF-107 continuam com sentidos diferentes. A permissão é normal, não pede nada ao usuário, não é restrita na Play e não dá ao app nenhum poder de desinstalar sozinho: ela só deixa o app **pedir** o diálogo. O custo é uma decisão registrada e a lista do `MergedManifestTest`, como manda o SKILLS para toda permissão nova.

**Fontes para o ADR:**
- [Play Console Help — Permissions and APIs that Access Sensitive Information](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en), lida em 2026-12-16: a `REQUEST_DELETE_PACKAGES` não aparece no trecho lido (~40 mil de 68 mil caracteres), e o resumo do restante também não a cita. **Ressalva:** a página foi lida pela metade; a conferência definitiva é o formulário do Play Console na publicação.
- [CommonsWare — REQUEST_DELETE_PACKAGES, For Realz Now](https://commonsware.com/blog/2018/03/09/request-delete-packages-for-realz.html): desde o targetSdk 28, sem a permissão o `UninstallerActivity` recusa e o diálogo não aparece.
- [Qiita — ACTION_DELETE e UninstallerActivity](https://qiita.com/yasakan/items/7093037ec73ca1c3f2ad) e o [manifesto do PackageInstaller no AOSP](https://android.googlesource.com/platform/packages/apps/PackageInstaller/+/47cf267/AndroidManifest.xml): o `ACTION_DELETE` passa pela mesma atividade.

### D3 — Marcar como confiável até a SPEC-033

- **Na tela da SPEC-032 o botão não aparece.** Um botão desativado sem explicação confunde, e um que não faz nada engana. (Revisão do architect: o botão já existe no `AppDetailContent` e só aparece com a ação; a SPEC-033 só passa a ação.)
- **A tela já nasce pronta para ele:** o `AppDetailContent` recebe as ações num objeto (como o `HomeNavigation` da T2), com `onTrustClick` anulável. Nulo, o botão não aparece; a SPEC-033 passa a ação (e o "Desfazer" do RF-108, se couber) sem refazer a tela, só com um caso de teste novo.
- **Consequência:** o item "Atende RF-107" da #20 fica com duas das três ações; a terceira é entregue pela SPEC-033 (#21), que já depende desta. O plano e o PR dizem isso.

### D4 — De onde vêm os dados, e o que acontece fora do caminho feliz

- **Fonte:** `observeLatestResult()`, o app com o pacote da rota, procurado nos alertas e nos verdes. A busca pelo pacote não é regra de nível; o architect decide se fica no domínio (uma função pura no `ScanResult`, testada no JUnit 5) ou no ViewModel. A T4 não varre, como a T3, e se atualiza sozinha quando uma varredura grava.
- **Estados:**

| Estado | Quando | Na tela |
| --- | --- | --- |
| `Loading` | antes da primeira leitura | progresso com "Carregando" |
| `Content` | o pacote está na última varredura e ainda está instalado | ícone, nome, selo, as frases (D1, com a exceção da Q1 para os verdes) e as ações |
| `NotInLastScan` | nenhuma varredura, ou o pacote não está nela (link antigo da T9 ou de notificação, app instalado depois) | "Este app não aparece na última verificação." e o botão "Verificar agora" |
| `Uninstalled` | o pacote não está mais instalado (conferido a cada volta à tela) | "Este app não está mais instalado." e o botão "Verificar agora" |
| `Error` | a leitura falhou com uma falha conhecida | "Não conseguimos mostrar este app agora. Tente de novo." e "Tentar de novo" |

- **Volta do sistema depois de desinstalar:** o diálogo do sistema não devolve resultado confiável, e a varredura não roda sozinha. Por isso a T4 confere **se o pacote ainda está instalado a cada vez que volta ao primeiro plano**, por uma leitura pequena do `PackageManager` no `app` (como o `PackageManagerAppIconLoader`: só o `NameNotFoundException` vira "não instalado", fora da thread principal). Desinstalado tem prioridade sobre a varredura antiga.
- **Nova verificação: a T4 oferece, mas não varre.** "Verificar agora" volta para a T2 (tirando a T3 e a T4 da pilha) e começa a varredura lá, pelo mesmo `onScanNowClick` do `HomeViewModel`: um caminho só de varredura, com o mesmo bloqueio do toque duplo, o mesmo indicador e o mesmo erro. Voltar para a T3 foi recusado: ela ainda listaria o app desinstalado até uma nova varredura. Como a T2 recebe o pedido é decisão do architect.

### D5 — Como provar o marco "a isca aparece vermelha com a explicação"

- **Teste instrumentado novo no `HomeScreenTest`** (job "Ponta a ponta", APIs 26, 31 e 34, e o roteiro do aparelho), pelo caminho real: T1 → espera a varredura da abertura → "Ver apps" → toque na isca → T4 com o grafo real do Hilt.
- **Isca escolhida:** a `nfcOnly` quando está no argumento `decoys` (o perfil mínimo do NGate, vermelho só com S1, S2 e S6); senão a `hce`; senão a primeira esperada. O CI instala as cinco, então lá é sempre a `nfcOnly`.
- **O que confere:** o nome da isca, o selo "Perfil de golpe", **a frase exata de cada sinal esperado** da `DecoyVariant` e **nenhuma frase de sinal proibido**. As frases ficam escritas à mão no teste, como os rótulos da T3: mudar uma frase em `strings.xml` derruba o teste.
- **O teste da T3 que abria a T4** (`seeAppsListsDecoysAsScamProfileAndOpensDetail`) troca a conferência "Pacote: …" pelo nome da isca na T4, porque o texto provisório sai.
- **Os intents das ações** não são conferidos no instrumentado: pediriam o `espresso-intents` ou o UiAutomator, bibliotecas novas. Ficam no Robolectric (a ação e o `package:` do intent iniciado) e numa conferência à mão no emulador, registrada no runbook: o diálogo de desinstalar e a tela de informações abrindo para a isca, e a T4 mostrando "Este app não está mais instalado." na volta.

## Perguntas ao usuário (respondidas em 2026-12-16)

- **Q1 — App verde:** "Nada suspeito encontrado." no lugar das frases dos sinais, como a T3 já não mostra motivos nos verdes. O app de banco da loja oficial (S2 e S3, verde) não lê "Apps de golpe usam isso…". A SPEC-033 pode rever isso para o app confiável.
- **Q2 — Botões:** "Desinstalar" e "Ver nas configurações".
- **Q3 — Pacote:** o "Pacote: …" sai da tela (RNF-07).
- **Q4 — Conferência à mão:** o desinstalar é conferido só no emulador, com a `nfcOnly`; nada é desinstalado do A54.

## Escopo

| Módulo | Muda |
| --- | --- |
| `core-domain` | No máximo uma busca pelo pacote no `ScanResult`, se o architect a puser no domínio (com teste JUnit 5). **Sem dependência nova** |
| `core-data` | Nada: a porta `observeLatestResult` já serve |
| `core-detection` | Nada |
| `app` | `Signal.explanationRes()` e as nove frases; a leitura de "instalado" e a ligação no Hilt; os intents de desinstalar e de informações do app; o estado e o ViewModel da T4; o `AppDetailContent` sem estado e a `AppDetailScreen` com estado; o `appDetailScreen` no `TapGuardNavHost`; o pedido de varredura vindo da T4 para a T2; os textos; a permissão e o `MergedManifestTest`; os testes |
| Sem mudança | Coletores, motor, `DefaultScanDevice`, schema, `decoy-app`, build, catálogo, CI |

**Limites desta fase:**
- nenhuma permissão nova além da `REQUEST_DELETE_PACKAGES` (D2); nunca `INTERNET`; nenhum dado de cartão;
- nenhuma regra de nível ou de score fora do `core-domain`: a T4 mostra o nível e os sinais que vêm prontos;
- nenhuma biblioteca nova e nenhum `@Suppress` novo;
- visual mínimo, só com os componentes que existem: a SPEC-034 (#107) redesenha a T2, a T3 e a T4.

## Batches

**Base da estimativa:** os tamanhos reais da SPEC-031, como pedido.
- **Código:** ×1,48 sobre a estimativa crua por arquivo; o `strings.xml` sem fator.
- **Testes:** ×1,57 nos testes de ViewModel e de adaptador do Android. O ViewModel da T4 não varre, e o da T3 ficou 14% abaixo da estimativa (BATCH-03), então o ×1,57 aqui tem folga.
- **Compose:** ×1,3 (a SPEC-031 deu ~25 linhas por caso de tela, com as funções auxiliares).
- Sem testes de banco: a T4 não muda o `core-data`.

| Arquivo ou grupo | Crua | Fator | Linhas |
| --- | --- | --- | --- |
| `Signal.explanationRes()` | 12 | ×1,48 | 18 |
| Leitura de "instalado" (porta, implementação no `PackageManager`, módulo do Hilt) | 35 | ×1,48 | 52 |
| Intents das ações e a permissão | 30 | ×1,48 | 44 |
| `AppDetailUiState` e `AppDetailViewModel` | 75 | ×1,48 | 111 |
| `AppDetailContent` (estados, cabeçalho, frases, ações) | 120 | ×1,48 | 178 |
| `AppDetailScreen`, `appDetailScreen` no `NavHost`, pedido de varredura para a T2 | 55 | ×1,48 | 81 |
| `strings.xml` (9 frases e ~10 textos; sai o "Pacote: %1$s") | 26 | — | 26 |
| **Código** | | | **~510** |
| Teste das frases (nove distintas, uma por sinal, diferentes dos rótulos) | 20 | ×1,57 | 30 |
| Teste da leitura de "instalado" (instalado, ausente, fora da thread principal, outra exceção sobe) | 50 | ×1,57 | 79 |
| Teste dos intents e do manifesto | 50 | ×1,57 | 79 |
| `AppDetailViewModelTest` (~9 casos) | 125 | ×1,57 | 196 |
| `AppDetailContentTest` (~13 casos, com as nove frases exatas) | 210 | ×1,3 | 273 |
| `TapGuardNavHostTest`, pedido de varredura na T2 | 55 | ×1,3 | 72 |
| `HomeScreenTest` instrumentado (o marco e o ajuste do teste da T3) | 45 | ×1,3 | 59 |
| **Testes** | | | **~790** |
| **Total** | | | **~1.300** |

| Batch | Escopo | Código | Testes | Total | PR |
| --- | --- | --- | --- | --- | --- |
| BATCH-01 | **Frases e plataforma:** `Signal.explanationRes()` e as nove frases; a leitura de "instalado" com o `@Binds`; os intents de desinstalar e de informações do app; a permissão e o `MergedManifestTest`; os testes de cada um; o ADR; o plano de testes | 18 + 9 + 52 + 44 = 123 | 79 + 79 + 30 (frases distintas e não vazias) = 188 | **~310** | Refs #20 |
| BATCH-02 | **Estado da T4:** `AppDetailUiState` e `AppDetailViewModel` (leitura filtrada, os cinco estados, "Tentar de novo", a conferência de "instalado" na volta, erro e cancelamento); `AppDetailViewModelTest` | 111 | 196 | **~305** | Refs #20 |
| BATCH-03 | **Conteúdo da T4:** `AppDetailContent` com os estados, o cabeçalho e as frases na ordem de S1 a S9; os textos dos estados; `AppDetailContentTest` com os estados, as nove frases exatas, o verde (Q1) e o nó do cabeçalho | 130 + 17 = 147 | 210 | **~360** | Refs #20 |
| BATCH-04 | **Ações, ligação e fecho:** os botões no conteúdo (sem o de confiável), a `AppDetailScreen` com estado, o `appDetailScreen` no `NavHost`, "Verificar agora" levando à varredura da T2; `AppDetailContentTest` +3 (ações e confiável ausente), `TapGuardNavHostTest`, o teste da T2, o instrumentado; a conferência à mão no emulador; a documentação; a SPEC-032 concluída | 48 + 81 = 129 | 63 + 72 + 59 = 194 | **~325** | fecha a #20 |

> **Revisão do architect (2026-12-16):** com os arquivos do contrato, os batches ficam em ~375, ~408, ~380 e ~430 (~1.600), com o mesmo escopo; a tabela acima fica como a estimativa do plano.

Cada batch compila e passa no `./gradlew build` sozinho; o ViewModel e o conteúdo ficam sem uso até o BATCH-04, como na SPEC-031. A leitura de "instalado" vem antes do ViewModel, porque o grafo do Hilt não compila sem o `@Binds` (a mesma ordem dos ícones na SPEC-031).

**Nos PRs do BATCH-01 ao BATCH-04, só "Refs #20":** nenhum Closes, Fixes ou Resolves seguido do número, nem em tabela. Só o BATCH-05 fecha a #20 (divisão aprovada em 2026-12-21).

## Tarefas

1. [x] BATCH-01 — frases e plataforma: `Signal.explanationRes()` e as nove frases aprovadas; a leitura de "instalado" e o `@Binds`; os intents; a permissão (D2); os testes; conferência por mutação; ADR; plano de testes.
2. [x] BATCH-02 — estado da T4: `AppDetailUiState`, `AppDetailViewModel` e o teste; conferência por mutação.
3. [x] BATCH-03 — conteúdo da T4: `AppDetailContent` com os estados e as frases; os textos; o teste; conferência por mutação.
4. [x] BATCH-04 — ações e efeitos: os botões no conteúdo, o `ScreenResumedEffect`, o `HomeScanRequest`, o `ScanRequestEffect` e o parâmetro da `HomeScreen`; os testes deles; conferência por mutação. Refs #20.
5. [ ] BATCH-05 — ligação e fecho: a tela com estado, o `NavHost` com o pedido de varredura, a saída do "Pacote"; o teste dos dois botões, o da navegação e o instrumentado do marco; a conferência à mão no emulador; a documentação; `./gradlew build` e a validação do SDD. Fecha a #20.

## Conferência do BATCH-01 (2026-12-16)

- **Entregue:** `Signal.explanationRes()` e as nove explicações aprovadas; `InstalledPackageChecker`, `PackageManagerInstalledPackageChecker` e o `InstalledPackageModule`; `SystemScreens.kt` com os dois intents e o aviso "Não foi possível abrir essa tela neste celular." (emenda 1.1); a `REQUEST_DELETE_PACKAGES` no manifesto; os testes de cada um, com o `MergedManifestTest`.
- **Testes:** 10 casos novos e 1 alterado, todos verdes. 15 mutações, todas pegas (plano de testes).
- **Tamanho real:** 421 linhas adicionadas e 3 removidas (151 de código, com 23 de XML, e 270 de testes, sem Markdown nem artefatos do SDD), contra ~375 da revisão do architect: 12% acima, e abaixo de 500. Contra a tabela do plano (~310), código ×1,23 (151 contra 123) e testes ×1,44 (270 contra 188):
  - o aviso da tela ausente (emenda 1.1): o `Toast`, o texto e o caso do teste;
  - os KDocs de cada classe, com o motivo da API (o `getPackageInfo` obsoleto, o `ACTION_UNINSTALL_PACKAGE` obsoleto e a permissão);
  - o `CountingDispatcher` repetido no teste do verificador, porque o do `core-detection` é privado ao teste dele.
- **Para os próximos batches:** o BATCH-02 tem ~408 na revisão do architect. Se passar de 470, a reserva vai para o BATCH-03, como a revisão já prevê.
- **Review:** dois achados baixos, corrigidos: o KDoc do `startSystemScreen` não dizia que ele precisa do contexto da atividade, e o caso da tela ausente tinha um nome diferente do cenário do contrato.
- **Build:** o primeiro `./gradlew build` falhou no ktlint e depois no detekt, por uma linha que um junta (até 140 colunas) e o outro recusa (acima de 120). Os intents passaram por um auxiliar privado, a M7, a M8 e a M9 rodaram de novo (pegas), e o build ficou verde: ktlint, detekt, o lint de cada variante, o `koverVerify` do `core-domain` e os 140 testes de unidade do `app`.

## Conferência do BATCH-02 (2026-12-17)

- **Entregue:** `AppDetailUiState`, com os cinco estados, e o `AppDetailViewModel`:
  - o pacote por injeção assistida;
  - a última varredura filtrada pelo pacote nos alertas e nos verdes;
  - a conferência de "instalado" a cada `onScreenResumed()`;
  - a prioridade `Loading`, `Error`, `Uninstalled` e a varredura, com "ainda não conferido" mostrando o conteúdo;
  - "Tentar de novo" e o cancelamento.

  O `AppDetailViewModelTest` tem 14 casos.
- **Emenda 1.2 do contrato, antes dos testes:**
  - o bloco `mutations` não tinha as mutações do BATCH-02, e entraram da M17 à M31;
  - a M29 (desinstalado também sobre o erro) sobreviveria aos 13 cenários, então entrou o cenário `error-stays-over-uninstalled` (a tabela de prioridade da arquitetura).
- **Testes:** 14 casos, todos verdes. 15 mutações, todas pegas (plano de testes). A M22 só foi pega na segunda rodada, depois de um ajuste no teste: na primeira, ela parava na compilação.
- **Tamanho real:** 408 linhas adicionadas e nenhuma removida (117 de código e 291 de testes, sem Markdown nem artefatos do SDD), contra ~408 da revisão do architect: igual, e abaixo de 470. **O corte de reserva não foi usado:** a conferência de "instalado" fica no BATCH-02. Contra a tabela do plano (~305), código ×1,05 (117 contra 111) e testes ×1,48 (291 contra 196), pelos 14 casos no lugar dos ~9 do plano.
- **Review:** um achado baixo, corrigido: os casos com os nomes dos cenários do contrato.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação: ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, `lintVitalAnalyzeRelease`, o lint de cada variante da isca e o `koverVerify` do `core-domain` (97,5% de linhas). Os 154 testes de unidade do `app` passaram (140 e os 14 novos). `validate-spec.sh` com as 65 especificações válidas.
- **Para o BATCH-03:** continua com ~380 na revisão do architect.

## Conferência do BATCH-03 (2026-12-21)

- **Entregue:** o `AppDetailContent` sem estado, numa coluna que rola:
  - `Loading` com o progresso descrito "Carregando";
  - `NotInLastScan` e `Uninstalled` com a mensagem de cada um e "Verificar agora";
  - `Error` com a mensagem e "Tentar de novo";
  - no `Content`, o cabeçalho (ícone ou espaço neutro, o nome como título e o selo) e, nos alertas, "O que encontramos neste app:" com a explicação de cada sinal na ordem de S1 a S9, sem cortar; no verde, só "Nada suspeito encontrado." (Q1).

  Também o `AppDetailActions` (o `onTrustClick` anulável) e os quatro textos dos estados. O `AppDetailContentTest` tem 9 casos.
- **Emenda 1.3 do contrato, antes do código:**
  - o bloco `mutations` não tinha as mutações do BATCH-03 nem as do BATCH-04 além da M16: entraram a M32 à M47 e a M48 à M64;
  - a M64 (a `AppDetailScreen` passando um `onTrustClick` não nulo) sobreviveria a todos os cenários, então entrou o cenário instrumentado `decoy-detail-has-uninstall-and-settings-and-no-trust-button` (BATCH-04);
  - **a saída do texto "Pacote: …" passou ao BATCH-04:** o `TapGuardNavHostTest` (dois casos) e o `HomeScreenTest` instrumentado ainda o conferem e só mudam no BATCH-04. Tirá-lo agora quebraria o build deste batch e o job "Ponta a ponta".
- **Testes:** 9 casos, todos verdes. 16 mutações, todas pegas (plano de testes). O caso das nove frases roda com `@GraphicsMode(NATIVE)`, porque só nele o Robolectric mede o texto.
- **Tamanho real:** 460 linhas adicionadas e 8 removidas (168 de código, com 8 de XML, e 292 de testes, sem Markdown nem artefatos do SDD), contra ~380 da revisão do architect: **21% acima**, e abaixo de 500. Código ×1,11 (168 contra 152) e testes ×1,28 (292 contra 228):
  - as nove frases e os nove rótulos curtos escritos à mão no teste (~35 linhas);
  - a conferência de corte pelo `TextLayoutResult` e da rolagem até a última frase (emenda 1.3);
  - o `AppDetailActions` inteiro aqui, que a estimativa contava no BATCH-04;
  - os KDocs do `AppIcon` e do `RiskLevelBadge` (achado do review).
- **Review:** dois achados baixos, corrigidos: o comentário dos rótulos curtos no `strings.xml` dizia que a T4 os reaproveita, e os KDocs do `AppIcon` e do `RiskLevelBadge` falavam só da T3.
- **Build:** `./gradlew build --rerun-tasks` verde, sem aviso de compilação: ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, `lintVitalAnalyzeRelease`, o lint de cada variante da isca e o `koverVerify` do `core-domain` (97,5% de linhas). Os 163 testes de unidade do `app` passaram (154 e os 9 novos). `validate-spec.sh` com as 65 especificações válidas.
- **Para o BATCH-04:** ~430 na revisão do architect, menos o `AppDetailActions` (já entregue), mais a saída do "Pacote" e o cenário instrumentado novo da emenda 1.3.

## Conferência do BATCH-04 (2026-12-21)

- **Entregue:**
  - no `AppDetailContent`, só no conteúdo, "Desinstalar" (`Button`) e "Ver nas configurações" (`OutlinedButton`) com o pacote do app, e "Marcar como confiável" (`TextButton`) só com a ação;
  - os três textos;
  - o `ScreenResumedEffect` no `ON_RESUME`;
  - o `HomeScanRequest` e o `ScanRequestEffect`, com o parâmetro `scanRequest` da `HomeScreen` (padrão `None`).

  Nada disso é ligado ao `NavHost` ainda: a ligação é do BATCH-05.
- **Emenda 1.4, antes do código:** a divisão aprovada, a estimativa de ~1.850, o `AppDetailScreenTest` do BATCH-05 com `com.example.fake` e as mutações M65 e M66.
- **Testes:** 9 casos novos (4 no `AppDetailContentTest`, 2 no `AppDetailResumeEffectTest` e 3 no `ScanRequestEffectTest`), todos verdes de primeira. 10 mutações (M16 e M48 a M56), todas pegas (plano de testes).
- **Tamanho real:** 307 linhas adicionadas e 6 removidas (88 de código, com 6 de XML, e 219 de testes, sem Markdown nem artefatos do SDD), contra ~283 da divisão: **8% acima**, e abaixo de 500. Código ×0,98 (88 contra ~90) e testes ×1,13 (219 contra ~193):
  - o `AppDetailResumeEffectTest` (77 contra ~45) tem um `LifecycleOwner` próprio e o KDoc do motivo;
  - o `ScanRequestEffectTest` (72 contra ~50) registra a ordem de "varreu" e "atendido" e força a recomposição;
  - os 4 casos das ações (~67) ficaram abaixo dos ~98 estimados.
- **Review:** um achado baixo, corrigido: o KDoc da `HomeScreen` dizia que o `hiltViewModel()` dela é o único do app (antigo, mas no parágrafo que este batch mudou).
- **Build:** o primeiro `./gradlew build --rerun-tasks` parou no detekt, com uma linha de 128 colunas no mesmo KDoc, que o detekt da conferência do commit não tinha acusado. O parágrafo foi refeito. O segundo build ficou verde, sem aviso de compilação: ktlint, o detekt nos seis módulos, `lintDebug`, `lintRelease`, `lintVitalAnalyzeRelease`, o lint de cada variante da isca e o `koverVerify` do `core-domain` (97,5% de linhas). Os 172 testes de unidade do `app` passaram (163 e os 9 novos). `validate-spec.sh` com as 65 especificações válidas.
- **Para o BATCH-05:** continua com ~270.

## Preparação do BATCH-04 (anotada em 2026-12-21, pedido do usuário)

### Teste novo: a ligação dos dois botões com o sistema

- **Ajuste do usuário (2026-12-21):** o teste abre a T4 de um pacote falso, `com.example.fake`, diferente do pacote do Tap Guard. Assim a mutação dos `Intent` com o pacote do próprio app no lugar do pacote da rota passa a ser pega, e as duas mutações (botões trocados, M65; pacote do próprio app, M66) entram no contrato (emenda 1.4). O teste é do BATCH-05.
- **O quê:** um teste no Robolectric da `AppDetailScreen` com estado, com o ViewModel criado no teste (a porta e o verificador falsos, como no `AppDetailViewModelTest`) e passado pelo parâmetro `viewModel`, sem Hilt. Ele toca em "Desinstalar" e em "Ver nas configurações" e confere, com `shadowOf(activity).nextStartedActivity`, a ação de cada `Intent` (`ACTION_DELETE` e `ACTION_APPLICATION_DETAILS_SETTINGS`) e o pacote do app (`package:<pacote>`).
- **Mutações:**
  - **botões trocados:** "Desinstalar" com o `appInfoIntent` e "Ver nas configurações" com o `uninstallIntent`;
  - **pacote errado:** o pacote do próprio Tap Guard (`context.packageName`) no lugar do pacote do app. O parâmetro `packageName` da rota não serve como mutação, porque tem o mesmo valor do pacote do app, e o teste não teria como pegá-la.
- **Contrato:** uma emenda 1.4, antes do código do BATCH-04, para:
  - tirar a ligação dos intents da linha `excluded` da `AppDetailScreen` com estado (o `hiltViewModel` com `creationCallback` continua só no instrumentado);
  - incluir o arquivo de teste e os cenários;
  - incluir as duas mutações (M65 e M66).
- **A conferência à mão no emulador (AC-016) continua:** o diálogo do sistema, a tela de informações e o "Este app não está mais instalado." na volta.

### Reestimativa do BATCH-04: ~552, acima de 500

| Item | Linhas |
| --- | --- |
| Revisão do architect (código 174 e testes 258) | ~430 |
| `AppDetailActions`, já entregue no BATCH-03 | −15 |
| Saída do "Pacote" (o texto, a `AppDetailScreen` antiga e os dois casos do `TapGuardNavHostTest`; a linha do instrumentado já estava contada) | +5 |
| Cenário instrumentado novo da emenda 1.3 (sem botão de confiável), 10 × 1,3 | +13 |
| `AppDetailResumeEffectTest` (emenda 1.1), que a tabela do architect não contava, 35 × 1,3 | +45 |
| Teste novo dos dois botões, 55 × 1,3 | +72 |
| **Total** | **~552** |

Com os testes de Compose ×1,28 acima da estimativa, como no BATCH-03, o total chegaria a ~620.

### Divisão (aprovada pelo usuário em 2026-12-21; emenda 1.4)

| Batch | Escopo | Código | Testes | Total | PR |
| --- | --- | --- | --- | --- | --- |
| BATCH-04 | **Ações e efeitos**, sem uso no app até o BATCH-05: os botões no `AppDetailContent` (com o de confiável só com a ação) e os três textos; o `ScreenResumedEffect`; o `HomeScanRequest`, o `ScanRequestEffect` e o parâmetro `scanRequest` da `HomeScreen` (padrão `None`); `AppDetailContentTest` +4, `AppDetailResumeEffectTest` e `ScanRequestEffectTest`; mutações M16, M48 a M56 | ~90 | ~193 | **~283** | Refs #20 |
| BATCH-05 | **Ligação e fecho:** a `AppDetailScreen` com estado; o `appDetailScreen` e o pedido de varredura no `TapGuardNavHost`; a saída do "Pacote"; o teste dos dois botões (emenda 1.4); o `TapGuardNavHostTest`; o instrumentado com o cenário novo; a conferência à mão no emulador; a documentação; a SPEC-032 concluída; mutações M57 a M66 | ~70 | ~200 | **~270** | fecha a #20 |

- **Cada batch passa no build sozinho:** no BATCH-04 a `HomeScreen` ganha o parâmetro com padrão `None`, e os botões e o efeito da T4 ficam sem uso até o BATCH-05, como o conteúdo neste batch.
- **Registrado na emenda 1.4:** a spec ganha o quinto batch (`feature.estimate-lines` passa a ~1.850: os reais 421, 408 e 460 e os ~283 e ~270 estimados, ~1.842 arredondado), a regra "só o último batch fecha a #20" passa ao BATCH-05, e o aceite AC-018 foi ajustado.

## Documentação

- **ADR novo** (`decisions.md`, escrito pelo architect): a T4 sobre a porta da T3, a conferência de "instalado", o desinstalar (D2) e a ligação do confiável para a SPEC-033. O ADR-025 passa a citar três `hiltViewModel()`.
- **SKILLS.md:** a permissão em "Permissions", o terceiro parâmetro do `NavHost` e o que os testes da T4 confirmam.
- **Especificação:** a §8 (a permissão), a §10 (a T4 e os estados) e a §11 (bloco "Detalhe do app (SPEC-032)" e o marco).
- **Outros:** `architecture.md`, `project-reference.md`, `context.md`, `glossary.md`, README do `app`, runbook (a conferência à mão).

## Banco

Nenhuma mudança: sem coluna, sem índice, `1.json` igual.

## Riscos e pontos em aberto

- **Silêncio do desinstalar sem a permissão**: se a permissão sair do manifesto, o toque não faz nada e o log é a única pista. O `MergedManifestTest` passa a exigi-la.
- **Página da Play lida em parte:** a página de permissões foi lida até ~40 mil de 68 mil caracteres; a parte restante, resumida, também não cita a `REQUEST_DELETE_PACKAGES`. A conferência definitiva é o formulário do Play Console na publicação (decisão pendente da §13: "Play Store já na 1.0").
- **Tela do sistema ausente:** um aparelho sem a atividade de desinstalar ou de informações do app lançaria `ActivityNotFoundException`. TODO do architect: captura estreita ou não.
- **App que impede a desinstalação:** um app de golpe com acessibilidade pode fechar a tela do sistema. A T4 não resolve; a F4 (emergência) trata.
- **Frase longa:** a isca `full` tem cinco frases. O texto não é cortado; a tela rola.
- **Verde com sinais** depende da Q1.

## Critérios de aceite (resumo; detalhe em `spec-032-detalhe-do-app.acceptance.toon`)

- [ ] Nove frases distintas, em `Signal.explanationRes()`, com "pode" só em S2, S3, S5 e S8, e a linguagem conferida (AC-001, AC-002)
- [ ] Leitura de "instalado" e intents das ações, com a permissão conferida no manifesto (AC-003, AC-004)
- [ ] ViewModel: a mesma varredura filtrada pelo pacote, os cinco estados, o desinstalado na volta, erro, "Tentar de novo" e cancelamento (AC-005 a AC-008)
- [ ] Tela: estados, cabeçalho com ícone, nome e selo, frases na ordem de S1 a S9, verde (Q1), ações e confiável ausente (AC-009 a AC-012)
- [ ] Navegação sem Hilt e "Verificar agora" levando à varredura da T2 (AC-013, AC-014)
- [ ] Marco instrumentado: a isca vermelha com as frases (AC-015); conferência à mão no emulador (AC-016)
- [ ] Limites da fase, qualidade e documentação (AC-017, AC-018)
