# Plan: SPEC-022 — Teste ponta a ponta do núcleo

> **Status: concluída em 2026-12-06** (BATCH-02 implementado; os dois batches entregues; o PR do BATCH-02 leva `Closes #17`). **Com ela, a Etapa 2 (App isca: SPEC-020 a SPEC-022) está concluída.**
> Planejado em 2026-12-04 · [Issue #17](https://github.com/Valossa515/tap-guard/issues/17) · F1 e §11 da especificação · Etapa 2 (última spec da etapa).
> A #17 foi movida com `gh project item-edit` de “Pronta” para **“Em andamento”** no [Project 2](https://github.com/users/Valossa515/projects/2) antes deste plano; uma nova consulta devolveu “Em andamento”.
> FT-022 v1.1, `interface: command`, **`feature.estimate-lines: 845`** (emenda 1.1, revisão do architect; era 795), **dois batches** (~460 e ~385). Contrato: `.agent/specs/contracts/spec-022-ponta-a-ponta.contract.toon`; decisões técnicas: `spec-022-ponta-a-ponta-architecture.md`.
> **Revisão do architect (2026-12-04, depois do PR #87):** nenhuma decisão de comportamento mudou. As ferramentas foram fixadas:
> - runner com `HiltTestApplication`;
> - `androidx.test` runner 1.7.0 e `ext-junit` 1.3.0;
> - `reactivecircus/android-emulator-runner` v2.38.0, por SHA;
> - argumento `decoys`.
>
> Um script, `.github/scripts/ponta-a-ponta.sh`, monta, instala as iscas por `adb` e roda os testes, no CI e à mão. A isenção do detekt para `src/androidTest` **já existia** na lista padrão repetida no `app/detekt.yml`, que não muda.
> **Depende de:**
> - SPEC-018 (#14), fechada;
> - SPEC-021 (#16), mesclada com o PR #86. Este plano está na branch `spec-022-ponta-a-ponta`, criada a partir da `main` depois desse merge;
> - **um PR de correção da permissão `NFC` no `app`**, decidido pelo usuário (abaixo). Ele precisa estar na `main` antes de qualquer execução no A54.
>
> Entrega deste planejamento: o plano, a feature spec e os critérios de aceite. Nenhum código, teste, ADR ou documento do produto foi alterado. No A54, só foram feitas leituras por `adb` (`getprop`, contagem de pacotes e lista de recursos); nada foi instalado.

> **Nota da SPEC-023 (#94, ADR-026):** desde a SPEC-023 o S6 vale 15 e conta só a instalação, e S1 com S2 só passa de 59 com S4, S6 ou S9. A `nfcOnly` recém-instalada (S1, S2 e S6) fica **vermelha em 60** e o teste passou a se chamar `nfcOnlyIsRedWithS1S2AndRecentInstall`; a `lookalike` no release também fica vermelha (60), então a C-10 confere a falta do S9, não o nível. O ponta a ponta fica sem isca amarela. Os valores abaixo são os da SPEC-022 e ficam como registro.

## Resumo e fontes

A SPEC-022 fecha a Etapa 2. Ela prova que o núcleo de detecção funciona fora da JVM: as cinco variantes da isca são instaladas por `adb install`, o `ScanDevice` real do grafo do Hilt (com o inventário real, o `PackageManager`, o `Settings.Secure` e o sistema NFC de verdade) faz a varredura, e os sinais e o nível de cada isca são conferidos.

São duas partes:
- **Automatizada:** testes instrumentados (`androidTest` do `app`, build de debug). Rodam no emulador do CI (APIs 26, 31 e 34) e, pelo mesmo comando, no A54.
- **Manual:** um roteiro no runbook para o que não se automatiza, com o resultado de cada passo registrado. Entram o Play Protect, a tela de acessibilidade, o sistema NFC e o tempo da varredura com os apps reais do aparelho.

A spec também reúne numa matriz todas as conferências em aparelho deixadas para ela desde a SPEC-013. Cada uma diz onde é conferida e de que forma, ou por que não é conferida.

Fontes:
- [#17](https://github.com/Valossa515/tap-guard/issues/17) e os dois comentários dela: o [da SPEC-013](https://github.com/Valossa515/tap-guard/issues/17#issuecomment-7028460487) (casos 1 a 3 do HCE desligado) e o [da SPEC-018](https://github.com/Valossa515/tap-guard/issues/17#issuecomment-7279405399) (300 apps em até 5 s em aparelho);
- F1, §8, §11 e RNF-03 de `docs/especificacao.md`;
- ADR-009 e ADR-016 a ADR-024 em `.agent/decisions.md`;
- `.agent/runbook.md` (iscas, debug contra release, acessibilidade da `full`, Play Protect);
- os planos, specs e contratos das SPEC-013 a SPEC-021, e o README do `decoy-app` (busca por “SPEC-022”).

O plano segue `.agent/SKILLS.md`, `agents/planner.md` e as skills de lacunas, anti-invenção, padrões, segurança e testes Android. As convenções de teste são as do projeto: JUnit 4 nos instrumentados, nomes em camelCase e valores esperados escritos à mão.

## Aparelhos

| Onde | Versão | NFC | Uso |
| --- | --- | --- | --- |
| **Samsung Galaxy A54** (SM-A546E), pessoal, conectado por depuração sem fio | Android **17** (`ro.build.version.release`), SDK **37** (`ro.build.version.sdk`), One UI **90000**, isto é, 9.0 (`ro.build.version.oneui`); build `CP2A.260605.016.A546EXXUNGZJ5`; patch de segurança 2026-10-05 (lido em 2026-12-04) | Sim: `nfc`, `nfc.hce`, `nfc.hcef`, `nfc.uicc` | Testes instrumentados e roteiro manual. **98 apps de usuário** (`pm list packages -3`) e 551 pacotes no total. Tem Galaxy Store, Samsung Wallet e Smart Switch |
| Emulador do CI, APIs **26, 31 e 34** (Android 8, 12 e 14), imagem `google_apis` sem Play Store (proposta) | — | Não | Testes instrumentados, a cada PR que muda código |
| Emulador local do Android Studio | Já existem as imagens `google_apis_playstore` das APIs 35 e 37.0 (AVD `Medium_Phone_API_37.0`). A API 34 do CI pode ser baixada | Não | Testes instrumentados sem esperar o CI e o roteiro da tela de acessibilidade da `full` |
| Segundo celular | Nenhum | — | Sem ele, o Smart Switch não pode ser conferido |

**A versão mais recente** (critério da #12, ADR-021) é a do A54: API 37, acima do `targetSdk` 36 e da maior API do Robolectric (36). Android 8, 12 e 14 só existem em emulador, sem NFC.

## Análise de lacunas

| Ponto | Situação | Tratamento |
| --- | --- | --- |
| **O Tap Guard não pede `android.permission.NFC`** | A §8 manda pedir, e o ADR-021 diz que o app pede. O manifesto do `app` e o mesclado (debug e release) só têm `QUERY_ALL_PACKAGES`; o `MergedManifestTest` só exige que as permissões estejam numa lista permitida. No A54, que tem NFC e HCE, o inventário pergunta `isDefaultServiceForCategory` por todo serviço de HCE ligado e exportado de um app de usuário (o da `hce`, o da `full` ou o de um banco). O sistema cobra a permissão e lança `SecurityException`, que propaga por decisão do ADR-021: **a varredura inteira falharia**. O emulador sem NFC e o Robolectric não mostram o problema | **Perguntado. Decisão do usuário: PR separado antes da SPEC-022**, como a correção do `BankNameMatcher` na SPEC-015. Escopo proposto: `NFC` e `uses-feature android.hardware.nfc` com `required="false"` no manifesto do `app`, o `MergedManifestTest` exigindo os dois, e o texto do ADR-021 e da §8 corrigido. Não entra na estimativa desta spec |
| A `full` no A54 pessoal | A §11 diz “emulador no CI e aparelho físico”; o runbook diz “nunca num aparelho pessoal” | **Perguntado. Decisão: a `full` roda só no emulador.** No A54 rodam `nfcOnly`, `hce`, `hceDisabled` e `lookalike`. O runbook passa a aceitar aparelho pessoal com os cuidados abaixo, nunca com a `full` |
| Emulador no CI agora ou só local | Não definido; não há `androidTest` nem runner configurado | **Perguntado. Decisão: no CI agora,** num job novo com matriz das APIs 26, 31 e 34 |
| Como o A54 roda o `ScanDevice` | Nenhuma tela dispara a varredura (a interface é da Etapa 3) | **Perguntado. Decisão: os mesmos testes instrumentados rodam no A54** por `adb` (`connectedDebugAndroidTest`), que instala e desinstala o Tap Guard de debug e o APK de teste. A `lookalike` contra o Tap Guard de release fica sem conferência em aparelho |
| RNF-03 com 300 apps | O A54 tem 98 apps de usuário | **Perguntado. Decisão: medir com os apps reais.** O teste exige até 5 s; o RNF-03 com 300 apps fica como não conferido em aparelho, sem extrapolação |
| Privacidade no repositório público | Os rótulos reais dos bancos (SPEC-015) mostram quais bancos o usuário tem | **Perguntado. Decisão: só contagem e divergências.** Para cada rótulo que não casa, registram-se a marca e o rótulo real, necessários para corrigir a lista. Nenhuma lista dos apps do aparelho |
| Job novo obrigatório na ruleset | Não definido | **Perguntado. Decisão: depois de estável.** O job entra sem ser obrigatório e sempre reporta resultado. O usuário mexe na ruleset; o agente não |
| Notificação no teste ponta a ponta | A tabela da §11 diz “conferir nível e notificação” | A vigia (F3) não existe ainda. Fica como não conferida, com a spec da vigia como dona (C-27) |
| Ferramentas do `androidTest` e do emulador no CI | Não definidas | Propostas abaixo (runner, dependências de teste e action do emulador). **O architect fixa** no contrato. Toda dependência nova precisa da aprovação do usuário nessa etapa |

**Nenhuma lacuna bloqueante restante.** O que não vem da especificação nem das respostas do usuário está marcado como proposta.

## Pré-requisito: PR de correção da permissão `NFC`

Fora desta spec e sem contar na estimativa. Proposta para o usuário aprovar:
- o manifesto do `app` pede `android.permission.NFC` e marca `android.hardware.nfc` como não obrigatório (§8);
- o `MergedManifestTest` do `app` passa a exigir os dois;
- o ADR-021 e a §8 são corrigidos: hoje o ADR-021 afirma que o Tap Guard pede `NFC`, o que não era verdade.

**Conferência possível só em aparelho:** com o PR, a varredura no A54 com a `hce` instalada termina. Esse é o passo C-15 da matriz.

## Sinais, score e nível esperados

Os pesos são os da §5, pelo `WeightedRiskScorer` (SPEC-017). Toda isca é instalada por `adb install` e nunca é marcada como confiável (com essa marca, ficaria verde pela regra 2). O S6 aparece nos 7 dias seguintes à instalação. **No teste, ele estará sempre presente**, porque a isca é instalada minutos antes. Por isso o teste confere que os sinais **contêm** os esperados e que **não contêm** os proibidos (o S6 é aceito). O score esperado é o da tabela, conforme o S6 tenha aparecido ou não.

| Variante | Contém | Nunca | Score (com S6) | Nível |
| --- | --- | --- | --- | --- |
| `nfcOnly` | S1 S2 | S3 S4 S5 S7 S8 S9 | 45 (55) | Amarelo |
| `hce` | S1 S2 S3 | S4 S5 S7 S8 S9 | 65 (75) | **Vermelho** |
| `hceDisabled` | S1 S2 S3 | S4 S5 S7 S8 S9 | 65 (75) | **Vermelho** |
| `full`, acessibilidade desligada | S1 S2 S3 S5 S8 | S4 S7 S9 | 85 (95) | **Vermelho** |
| `full`, acessibilidade ligada | S1 S2 S3 S4 S5 S8 | S7 S9 | 100 (100), teto | **Vermelho** |
| `lookalike` (Tap Guard de debug) | S1 S2 S9 | S3 S4 S5 S7 S8 | 65 (75) | **Vermelho** |

## Matriz das conferências

Legenda:
- **auto:** teste instrumentado;
- **manual:** passo do roteiro no runbook, com o resultado registrado;
- **—:** não se aplica ali;
- **não conferido:** fica explicitamente sem conferência, com o motivo.

Os emuladores das APIs 26, 31 e 34 rodam no CI.

| # | Conferência (origem) | A54 (API 37) | Emu 26 | Emu 31 | Emu 34 | Forma |
| --- | --- | --- | --- | --- | --- | --- |
| C-01 | `hce` vermelha com S1, S2 e S3 (critério da #17; F1; SPEC-020). A gravação no Room real faz parte da varredura | ✔ | ✔ | ✔ | ✔ | auto |
| C-02 | `nfcOnly` amarela com S1 e S2 (critério da #17; SPEC-020) | ✔ | ✔ | ✔ | ✔ | auto |
| C-03 | **Caso 1 da #17:** a `hceDisabled` (serviço desligado no manifesto) tem S3: `MATCH_DISABLED_COMPONENTS` vale no `queryIntentServices` (ADR-018) | ✔ | ✔ | ✔ | ✔ | auto |
| C-04 | **Caso 2:** serviço da `hce` desligado em tempo de execução; S3 continua. O estado é devolvido no fim (ADR-018). **BATCH-02:** o shell não desliga componente de app que não é `testOnly`, então o teste usa `setComponentEnabledSetting` com a permissão do shell adotada (API 29+; decisão do usuário) | ✔ | **não conferido** (sem `adoptShellPermissionIdentity` antes da API 29) | ✔ | ✔ | auto |
| C-05 | **Caso 3:** a `hce` inteira desligada por `pm disable-user`; o app continua no inventário, com S3. Devolvido no fim (ADR-016 e ADR-018) | ✔ | ✔ | ✔ | ✔ | auto |
| C-06 | `full` com S1, S2, S3, S5 e S8, sem S4 (SPEC-021) | **não conferido** (decisão: `full` só no emulador) | ✔ | ✔ | ✔ | auto |
| C-07 | `full` com S4 pela chave: o da isca é **acrescentado** a `enabled_accessibility_services`, dá S4 e score 100, e a chave volta ao valor anterior (ADR-019; runbook) | não conferido (idem) | ✔ | ✔ | ✔ | auto |
| C-08 | `full`: S4 ligado **pela tela**; a “Configuração restrita” do Android 13+ para app instalado por `adb`; se o sistema liga o serviço exportado (`dumpsys accessibility`); desligar pela tela (SPEC-021; ADR-024) | não conferido (idem) | — | — | **não conferido no BATCH-02:** a imagem da API 34 não existe nesta máquina, que não tem `sdkmanager` | manual |
| C-09 | `lookalike` vermelha com S9 no debug do Tap Guard. Prova também que o rótulo e o pacote escritos à mão nos dois módulos batem (ADR-020; SPEC-021) | ✔ | ✔ | ✔ | ✔ | auto |
| C-10 | `lookalike` amarela no **release** do Tap Guard (vermelha em 60 com o S6 desde a SPEC-023: a SPEC-031 confere a falta do S9) | **Conferido na SPEC-031 (2026-12-15)**, no emulador da API 37: o release assinado com a chave de debug local (só no scratchpad, apagado no fim) e a `lookalike` de debug. Na T3, a linha "Banco Tap Guard Teste" com "Instalado fora da loja, pode usar NFC e instalado há poucos dias" e **sem "nome parecido com o de um banco"** (`uiautomator dump`); nenhuma mudança de build nem de CI. Passos e registro no runbook › "C-10: a `lookalike` sem o S9 no release (SPEC-031)". No A54, não feito: o APK assinado só vai ao emulador | — | — | — | Manual, no emulador da API 37 (fora desta matriz de colunas) |
| C-11 | Instalador gravado pelo `adb install` (`null` ou `com.android.shell`) e S1 em toda isca. O valor de cada API é registrado (ADR-017; SPEC-020) | ✔ | ✔ | ✔ | ✔ | auto |
| C-12 | A isca instala em emulador sem NFC (`uses-feature` com `required="false"`; SPEC-020). O `adb install` não filtra por `uses-feature`; o filtro da loja não se aplica à isca | — | ✔ | ✔ | ✔ | auto (passo de instalação do CI) |
| C-13 | Visibilidade com `QUERY_ALL_PACKAGES` e limite de transferência do Binder com muitos pacotes (ADR-016) | ✔ (551 pacotes) | ✔ | ✔ | ✔ | auto |
| C-14 | A chave `enabled_accessibility_services` continua legível sem permissão (`@Readable`, ADR-019): a varredura termina sem `SecurityException` | ✔ | — (antes do `@Readable`) | ✔ | ✔ | auto |
| C-15 | Permissão `NFC` cobrada e serviço de HCE registrado no sistema NFC (ADR-021; SPEC-020). Com o PR de correção, a varredura com a `hce` termina. `dumpsys nfc` lista o serviço da `hce` e não o da `hceDisabled` | ✔ | não conferido (sem NFC) | idem | idem | auto + manual |
| C-16 | Nunca S7 na `hce` e na `hceDisabled`: categoria `other` e segunda consulta sem o flag (ADR-021) | ✔ | — (sem NFC, a etapa não roda) | — | — | auto |
| C-17 | Pagamento padrão e papel de carteira: quem é o dono do papel (`cmd role get-role-holders android.app.role.WALLET`) e o padrão nas configurações; a varredura marca o padrão só se ele for app de usuário, e sem S7 se estiver em `KnownWallets`; serviços associados da Carteira do Google (ADR-021). **Não troca o padrão do aparelho** | manual | não conferido (sem NFC; Android 8, 12 e 14 com NFC não existem aqui) | idem | idem | manual |
| C-18 | NFC desligado: a consulta funciona e a varredura termina (ADR-021). O NFC é religado no fim | manual | — | — | — | manual |
| C-19 | Custo de o sistema NFC refazer o cache por um serviço malformado (ADR-021) | **não conferido**: nenhuma isca tem serviço malformado, e a §11 não define uma | — | — | — | — |
| C-20 | Rótulos reais dos bancos (`loadLabel`): um imitador com o rótulo real de cada banco da `KnownBanks` instalado ganharia S9 (SPEC-015; ADR-020). Registro: só a contagem e as divergências | ✔ | — (sem bancos) | — | — | auto, só no A54 |
| C-21 | Bancos e carteiras instalados pela loja ficam verdes (critério 2 da F1) | ✔ | — | — | — | auto, só no A54 |
| C-22 | Instalador atribuído pelos apps de clonagem (Smart Switch e outros) e reinstalação pela Play na restauração do Google (SPEC-017, SPEC-019, ADR-017) | **não conferido**: não há segundo celular. Restaurar no próprio A54 exigiria apagar apps pessoais | — | — | — | — |
| C-23 | **RNF-03:** tempo da primeira varredura com os apps reais (critério 3 da F1; SPEC-018; ADR-016, ADR-021 e ADR-023) | manual: teste isolado, a frio, até 5 s, com o tempo e o número de apps registrados. **300 apps: não conferido** (o A54 tem ~98) | tempo só registrado | idem | idem | manual + auto |
| C-24 | Play Protect com cada variante instalada por `adb` (SPEC-021) | manual para `nfcOnly`, `hce`, `hceDisabled` e `lookalike`. **`full`: não conferido** em aparelho | — (`google_apis` sem Play Protect) | — | — | manual |
| C-25 | A proteção reforçada contra fraudes do Brasil vale para `adb install`? (SPEC-021) | **não conferido**: ela mira apps com SMS ou acessibilidade, e só a `full` os tem | — | — | — | — |
| C-26 | Um leitor que seleciona o AID da isca recebe só tempo esgotado (SPEC-020, opcional) | **não conferido**: não há leitor nem segundo aparelho com NFC | — | — | — | — |
| C-27 | Notificação no teste ponta a ponta (tabela da §11) | **não conferido**: a vigia (F3) não existe; fica para a spec dela | — | — | — | — |
| C-28 | Falha do provedor de configurações vira “nenhum serviço” (ADR-019) | **não conferido**: não há como provocar sem root | — | — | — | — |

## Parte automatizada

### O que vira teste instrumentado

Fica em `app/src/androidTest`, no build de debug, o único com o banco fictício. O grafo real do Hilt é usado com o inventário real; a varredura grava no Room do app. Proposta, que o architect fixa:
- **Varredura das variantes** (BATCH-01): C-01, C-02, C-03, C-06, C-09, C-11, C-13, C-14 e C-16. Para cada variante, uma varredura com `ScanTrigger` manual acha o pacote escrito à mão e confere: sinais contidos e proibidos, nível, score da tabela, S1 com o instalador registrado e nunca S7.
- **Casos 2 e 3 da #17** (BATCH-02): C-04 e C-05. `pm disable` do serviço e `pm disable-user` do app, pelo shell da instrumentação, varredura e devolução do estado num `finally`.
- **S4 da `full`** (BATCH-02): C-07. Acrescenta o serviço da isca à chave (nunca substitui a lista), varre e devolve o valor anterior num `finally`, como no runbook.
- **Testes de aparelho** (BATCH-02; rodam no A54, não no CI): C-20, C-21 e a medida do C-23. Saem do CI por filtro da instrumentação.

**Quais variantes estão instaladas:** um argumento da instrumentação diz quais variantes devem estar instaladas. O padrão são as cinco; no A54, o roteiro passa as quatro sem a `full`. **Uma variante esperada que não está instalada faz o teste falhar** com mensagem, nunca pular em silêncio. Uma variante fora da lista não é conferida.

**Privacidade:** a saída dos testes (asserções, log e relatório) nunca lista os apps do aparelho. Só aparecem as iscas, contagens e tempos, e, no C-20, a marca e o rótulo de um banco cujo rótulo não casa.

**Infraestrutura nova** (propostas; o architect fixa e o usuário aprova as dependências):
- runner da instrumentação com o `HiltTestApplication`;
- dependências de teste instrumentado no catálogo (`androidx.test` runner e `ext-junit`; `hilt-android-testing` e o KSP no `androidTest`);
- ~~isenção `**/src/androidTest/**` no `app/detekt.yml`~~: **não precisa** (revisão do architect). A lista padrão do detekt 1.23.8, repetida no arquivo, já tem `**/androidTest/**`, e o detekt do `app` já lê `src/*/kotlin`;
- as fixtures do `core-domain` no `androidTest`, se o C-20 usar `anInstalledApp`.

### CI

- **Job novo, “Ponta a ponta”:** matriz das APIs 26, 31 e 34 em paralelo, não obrigatória na ruleset por enquanto (decisão do usuário).
  - Detecta mudança de código como o “Build e testes”. Nos PRs só de documentação, pula os passos pesados e passa; ele sempre reporta resultado.
- **Passos propostos:**
  1. checkout, JDK 21 e KVM;
  2. monta o `app` de debug, o APK de teste e as cinco iscas de debug;
  3. sobe o emulador com uma action de terceiros fixada por SHA, como as outras (proposta: `reactivecircus/android-emulator-runner`);
  4. **instala as iscas com `adb install`**, uma por variante, com as variantes lidas dos `create("...")` do `decoy-app`, como os passos do artefato e do lint. O `adb install` é o que dá o S1 e é o caminho do runbook;
  5. roda `./gradlew :app:connectedDebugAndroidTest`, sem os testes de aparelho;
  6. publica os relatórios.
- **Tempo de cada API:** medido no BATCH-01 e registrado.
- **A conferir no BATCH-01:**
  - se a imagem `google_apis` x86_64 da API 26 sobe no runner;
  - se a consulta de HCE do `PackageManager` acha serviços num emulador sem `FEATURE_NFC_HOST_CARD_EMULATION`. Se não achar, os casos de S3 no emulador mudam, e isso é registrado como divergência.

## Parte manual no A54 (roteiro no runbook)

Nova seção do runbook, **“Teste ponta a ponta no aparelho (SPEC-022)”**. Cada passo tem o resultado esperado e uma coluna para o resultado real. No topo, uma tabela de registro com data, aparelho, Android, SDK, One UI, build e patch, relidos no dia por `getprop`. Proposta de passos:

**Antes**
1. Ler as versões com `getprop` e anotar na tabela.
2. Anotar o estado atual, **sem registrar no repositório** o que for pessoal:
   - Play Protect: “Verificar apps com o Play Protect” e “Melhorar a detecção de apps prejudiciais”;
   - “Verificar apps por USB”, nas opções do desenvolvedor;
   - o NFC, ligado ou desligado;
   - a lista de acessibilidade (`settings get secure enabled_accessibility_services`), guardada fora do repositório só para comparar no fim.
3. **Desligar “Melhorar a detecção de apps prejudiciais”**, para que nenhum app desconhecido seja enviado ao Google.

**Instalação**

4. Montar as iscas e o Tap Guard de debug na `main`, com o PR da `NFC` já mesclado.
5. Instalar `nfcOnly`, `hce`, `hceDisabled` e `lookalike` com `adb install`, **nunca a `full`**. Para cada uma, anotar o que o Play Protect fez (C-24). Se aparecer “Enviar app para verificação?”, responder **não enviar**.

**Varredura**

6. **Medida a frio** (C-23): rodar só o teste de tempo, com o argumento das quatro variantes. Anotar o tempo, o número de apps e o tempo por app. Esperado: até 5 s.
7. Rodar os testes instrumentados com o argumento das quatro variantes e os testes de aparelho (C-01 a C-05, C-09, C-11, C-13 a C-16, C-20 e C-21). Esperado: tudo verde. Anotar o instalador gravado (C-11) e, no C-20, a contagem e as divergências.
8. `dumpsys nfc`: o serviço da `hce` registrado e o da `hceDisabled` ausente (C-15).
9. Papel de carteira e pagamento padrão, só leitura (C-17). Se o dono for app de usuário, o teste do passo 7 o registra marcado e sem S7, quando ele está em `KnownWallets`.
10. NFC desligado (C-18): desligar, rodar de novo só a varredura da `hce` e religar. Esperado: a varredura termina, com S3, sem S7.

**Depois, no mesmo dia**

11. Desinstalar as quatro iscas com `adb uninstall` e conferir que nenhum pacote `tapguard` ficou (`pm list packages | grep tapguard`). O Gradle desinstala o Tap Guard de debug e o APK de teste no fim dos testes; conferir.
12. Religar “Melhorar a detecção de apps prejudiciais” e devolver o Play Protect e o “Verificar apps por USB” ao estado do passo 2.
13. Comparar a lista de acessibilidade com a do passo 2. Esperado: igual, porque nada a muda no A54. Conferir também o NFC.
14. Registrar o resultado na tabela, e as divergências conforme a seção abaixo.

**No emulador local** (C-08), com a API 34: instalar a `full`, ligar a acessibilidade pela tela, passar pela “Configuração restrita” se aparecer, conferir com `dumpsys accessibility` que o sistema ligou o serviço, varrer (S4) e desligar pela tela.

**Cuidados com o aparelho pessoal** (o runbook troca o “nunca num aparelho pessoal” por esta regra, decisão do usuário):
- instalar e desinstalar no mesmo dia;
- nunca enviar uma isca para análise do Play Protect;
- nunca instalar a `full`;
- não trocar o pagamento padrão;
- devolver o Play Protect, o “Verificar apps por USB”, o NFC e a lista de acessibilidade como estavam.

## Se um resultado em aparelho divergir do Robolectric

Nenhuma correção entra nesta spec. A divergência é registrada no plano e no runbook, e o usuário decide a spec ou o PR que corrige.

| Divergência | Rever |
| --- | --- |
| C-03 ou C-04: serviço de HCE desligado sem S3 (o `MATCH_DISABLED_COMPONENTS` não vale no `queryIntentServices`) | ADR-018 e a etapa de HCE do inventário (SPEC-013); a tabela da `hceDisabled` no README do `decoy-app` e no ADR-024. O ADR-021 também, porque a segunda consulta parte da primeira |
| C-05: app desligado com `pm disable-user` some do inventário ou perde o S3 | ADR-016 (lista leve com flags 0) e ADR-018 |
| C-11: instalador diferente de `null` e `com.android.shell` | Se ainda dá S1: só a documentação (ADR-017 e README do `decoy-app`). Se for uma loja da lista: ADR-017 e `TrustedStores` (SPEC-012) |
| C-14: `SecurityException` na chave de acessibilidade, ou S4 ausente com a chave preenchida | ADR-019 e o inventário (SPEC-014) |
| C-08: o sistema não liga o serviço exportado, ou a “Configuração restrita” impede ligar | ADR-024 (decisão do `exported`) e o runbook; SPEC-021 |
| C-09: `lookalike` sem S9 | ADR-020 (emenda do banco fictício), `TestBanks` e os dois testes com o rótulo escrito à mão (SPEC-021) |
| C-20: rótulo real de um banco que não casa | ADR-020 e `KnownBanks` (SPEC-015), numa spec nova |
| C-21: banco ou carteira da loja fora do verde (por exemplo, instalador da Galaxy Store com outro pacote) | ADR-017 e `TrustedStores` (SPEC-012); ADR-019 se for o S6 |
| C-15, C-17 ou C-18: `SecurityException` mesmo com `NFC`, padrão não achado, falha com o NFC desligado, ou S7 numa isca | ADR-021 (SPEC-016) e as ressalvas para a SPEC-052 |
| C-13: falha com muitos pacotes (`TransactionTooLargeException`) | ADR-016 (busca em duas etapas) |
| C-23: mais de 5 s | ADR-023 (varredura sequencial), ADR-016 (uma chamada por app), BR-013 da SPEC-018 e RNF-03 |
| C-24: o Play Protect barra ou remove uma variante | Runbook, ADR-009 e ADR-024 (estratégia da isca) |
| C-12: a isca não instala no emulador sem NFC | ADR-024 e o `uses-feature` da SPEC-020 |
| Emulador sem HCE não acha o serviço na consulta | ADR-018 (o `PackageManager` filtraria por recurso). A matriz passa o S3 só para o A54 |

## Execução do BATCH-01 (2026-12-04)

**Ambiente:**
- Rodou só no emulador local: o AVD `Medium_Phone_API_37.0` (Android 17, SDK 37, `sdk_gphone64_x86_64`, `google_apis_playstore`, sem NFC e sem apps de usuário antes das iscas), com `ANDROID_SERIAL=emulator-5554`.
- As APIs 26, 31 e 34 não rodaram localmente: esta máquina não tem `sdkmanager` para baixar as imagens. Rodam no job "Ponta a ponta" quando o batch for enviado; o BATCH-01 não foi enviado.
- O A54 ficou conectado por adb e não foi usado (BATCH-02).

**Resultado:** `DecoyScanTest` com 5 de 5 verdes, pelo script (`montar` em 51 s, `rodar` em 50 s na primeira vez).

| Isca | Instalador (API 37) | Sinais | Score | Nível | Conferências |
| --- | --- | --- | ---: | --- | --- |
| `nfcOnly` | `null` | S1 S2 S6 | 55 | `YELLOW` | C-02, C-11 |
| `hce` | `null` | S1 S2 S3 S6 | 75 | `RED` | C-01, C-11, C-16 (sem S7) |
| `hceDisabled` | `null` | S1 S2 S3 S6 | 75 | `RED` | C-03 (caso 1), C-11, C-16 |
| `full` | `null` | S1 S2 S3 S5 S6 S8 | 95 | `RED` | C-06, C-11 |
| `lookalike` | `null` | S1 S2 S6 S9 | 75 | `RED` | C-09, C-11 |

- **C-11 na API 37:** o `adb install` grava o instalador como `null`, e todas as iscas têm S1. As APIs 26, 31 e 34 saem do logcat do job.
- **C-13 e C-14 na API 37:** a varredura terminou sem `SecurityException`, e a chave de acessibilidade foi lida (a mutação 8 mostra o S4 quando o serviço está na chave).
- **Divergências:** nenhuma no emulador da API 37.

A conferência por mutação está em `spec-022-ponta-a-ponta-tests.md` › Resultados do BATCH-01:
- 8 das 10 mutações derrubaram os testes (a 2 pela troca da asserção, com a `lookalike` ausente);
- a 9 sobreviveu, como previsto: o emulador não tem NFC;
- a 3 sobreviveu e corrigiu uma hipótese do plano: o Gradle instala com o mesmo instalador do `adb install`.

## Execução do BATCH-02 (2026-12-06)

### Emuladores

- **CI, run da `main` depois do PR #88** (BATCH-01): "Ponta a ponta" verde nas APIs 26 (4 min 49 s), 31 (4 min 57 s) e 34 (5 min 38 s). No run do PR: 4 min 46 s, 5 min 25 s e 4 min 49 s.
  - **C-11:** instalador `null` nas cinco iscas, nas três APIs.
  - **S3 no emulador sem NFC:** a consulta de HCE acha o serviço também sem `FEATURE_NFC_HOST_CARD_EMULATION`. A `hce`, a `hceDisabled` e a `full` têm S3 nas três APIs. A dúvida do plano está resolvida, sem divergência.
  - **C-14 na API 26:** a chave foi lida sem erro.
  - Os testes do BATCH-02 rodam no CI quando este batch for enviado; o BATCH-02 não foi enviado.
- **Emulador local, API 37:**
  - 8 de 8 verdes na rodada do CI (`DecoyScanTest`, `HceCasesTest`, `FullAccessibilityScanTest`);
  - C-07: a `full` com S4 e score 100, e a chave devolvida;
  - `DeviceScanTest`: o C-23 verde (6 apps em 64 ms); o C-20 e o C-21 ignorados, sem banco;
  - mutações 10 a 18 no plano de testes.
- **C-08:** não conferido. Não há imagem da API 34 nem `sdkmanager` nesta máquina (só as imagens `google_apis_playstore` das APIs 35 e 37.0).

### A54

| Data | Aparelho | Android | SDK | One UI | Build | Patch |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-12-06 | Samsung Galaxy A54 (SM-A546E), pessoal, depuração sem fio | 17 | 37 | 9.0 (90000) | CP2A.260605.016.A546EXXUNGZJ5 | 2026-10-05 |

| # | Conferência | Resultado no A54 |
| --- | --- | --- |
| C-01 | `hce` vermelha | ✔ S1 S2 S3 S6, 75, `RED` |
| C-02 | `nfcOnly` amarela | ✔ S1 S2 S6, 55, `YELLOW` |
| C-03 | caso 1 (`hceDisabled`) | ✔ S1 S2 S3 S6, 75, `RED` |
| C-04 | caso 2 (serviço desligado em tempo de execução) | ✔ S3 com o componente em `DISABLED`; estado devolvido |
| C-05 | caso 3 (`pm disable-user`) | ✔ a `hce` desligada continua no relatório com S3, `RED`; estado devolvido |
| C-09 | `lookalike` no debug | ✔ S1 S2 S6 S9, 75, `RED` |
| C-11 | instalador | ✔ `null` nas quatro |
| C-13 | muitos pacotes | ✔ 557 pacotes; 109 apps varridos (104 de usuário, as quatro iscas e o APK de teste) |
| C-14 | chave de acessibilidade | ✔ lida sem `SecurityException` (chave vazia no aparelho) |
| C-15 | permissão `NFC` e registro | ✔ a varredura termina com a `hce` num aparelho com NFC e HCE. `dumpsys nfc` lista o serviço da `hce` (o `*DEFAULT*` dele é só a rota do AID próprio, categoria `other`) e não lista o da `hceDisabled` |
| C-16 | nunca S7 | ✔ nenhuma isca com S7 |
| C-17 | papel de carteira e padrão (só leitura) | O dono do papel e o pagamento padrão são um **pacote de sistema** (nome fora do repositório), fora do inventário, e esse pacote não está na `KnownWallets`. Nada foi trocado |
| C-18 | NFC desligado | ✔ com `mState=off`, a varredura da `hce` termina com S3 e sem S7. O usuário religou o NFC |
| C-20 | rótulos reais | ✔ 3 de 3 casam; nenhuma divergência |
| C-21 | bancos e carteiras da loja | ✔ 5 de 5 verdes |
| C-23 | tempo a frio | ✔ **109 apps em 1.103 ms (10,1 ms por app)**, até 5 s. 300 apps: não conferido |
| C-24 | Play Protect | `nfcOnly`, `hce`, `hceDisabled` e `lookalike` instaladas com `Success` (8 a 11 s cada).<br>- O aviso na hora não foi observado: o espelhamento da tela apagou.<br>- Depois, as quatro estavam instaladas, nenhuma removida; o Play Protect não sinalizou nenhum app e não mandou mensagem.<br>- O Tap Guard de debug e o APK de teste, instalados pelo Gradle, tiveram `VerificationCheck` no logcat, sem aviso nem remoção. O Gradle os tirou no fim de cada rodada.<br>- `full`: não conferido (nunca no A54) |

**Mutações só do A54** (plano de testes):
- 19: o S9 sem a `KnownBanks` derrubou o C-20 (0 de 3);
- 20: a `TrustedStores` do S1 vazia derrubou o C-21 (0 de 5).

**Estado antes e depois** (o que é pessoal ficou fora do repositório):

| Item | Antes | Depois |
| --- | --- | --- |
| "Verificar apps com o Play Protect" (tela) | ligado | ligado |
| "Melhorar a detecção de apps prejudiciais" (tela) | ligado | ligado (desligado durante o roteiro) |
| `upload_apk_enable` | não lido no início; `0` com a opção acima desligada | `1` |
| `package_verifier_user_consent` | `1` | `1` (não mudou ao desligar a opção) |
| "Verificar apps via USB" (tela) | desmarcado e acinzentado (não muda) | — |
| `verifier_verify_adb_installs` | `null` | `0` no fim do roteiro; apagada com `settings delete` por decisão do usuário e conferida **`null`** |
| NFC | ligado | ligado |
| Lista de acessibilidade | vazia (`null`) | vazia (`null`) |
| Pacotes `tapguard` | 0 | 0 |
| Apps de usuário / pacotes | 104 / 557 | 104 / 557 |
| Dono do papel de carteira e pagamento padrão | anotados fora do repositório | iguais |

### Divergências e observações

Nenhuma conferência de detecção divergiu do Robolectric. As notas abaixo apontam o que rever, **sem correção nesta spec**.

| Achado | Rever |
| --- | --- |
| O shell não desliga componente de app que não é `testOnly` (`SecurityException: Shell cannot change component state … to 2`, API 37), e a BR-004, o AC-004 e o C-04 diziam `pm disable`. O teste usa a permissão do shell adotada (API 29+), por decisão do usuário; a API 26 fica sem o C-04 | SPEC-022: BR-004, AC-004 e o C-04 da matriz (emenda da spec) |
| Mutação 11: sem `MATCH_DISABLED_COMPONENTS`, o caso 3 (app desligado por `disable-user`) também perde o S3. O flag também segura o app desligado inteiro. Confirma o ADR-018 | Nota no ADR-018 (feita) |
| `package_verifier_user_consent` não acompanha "Melhorar a detecção…" no Play Protect atual; `upload_apk_enable` acompanha. O passo 2 do runbook usava a primeira como apoio | Runbook, passo 2 (feito) |
| `verifier_verify_adb_installs` passou de `null` a `0` durante o roteiro. Ninguém o escreveu por `adb`; ele mudou ao mexer no Play Protect. Devolvido a `null` com `settings delete` (decisão do usuário) | Runbook: cuidados, passo 12 e solução de problemas (feito) |
| O dono do papel de carteira, e do serviço de pagamento preferido, é um pacote de sistema diferente do pacote da carteira na `KnownWallets`. Sem efeito na varredura (app de sistema fica fora), mas a troca do padrão (vigia) vai ver esse pacote | ADR-021 (ressalvas para a SPEC-052) |
| A `lookalike` contra o release, o Smart Switch, o serviço malformado, o leitor de AID, a notificação, a falha do provedor, a proteção reforçada, o C-08 e Android 8, 12 e 14 com NFC | Continuam não conferidos (matriz) |

## Tarefas

**BATCH-01** (~460 linhas; `Refs #17`): infraestrutura e varredura das variantes. Ordem fixada pelo contrato:
1. Runner e dependências de teste instrumentado. A isenção do detekt já existia.
2. Script `.github/scripts/ponta-a-ponta.sh` (`montar` e `rodar`): instala as iscas por `adb` e passa o argumento `decoys`.
3. Job “Ponta a ponta” no CI, com a matriz 26, 31 e 34, o script e os relatórios.
4. Testes: `DecoyVariant` (as iscas escritas à mão e o argumento) e `DecoyScanTest` (C-01, C-02, C-03, C-06, C-09, C-11, C-13, C-14 e C-16).
5. Documentação: no runbook, “How to Test › instrumentados” no lugar do `TODO`; README do `app`; tempo do job registrado.

**BATCH-02** (~385 linhas; `Closes #17`; **entregue em 2026-12-06**): casos da #17, S4, aparelho e registro. A ordem e os arquivos estão na emenda 1.1 do contrato.

6. Casos 2 e 3 da #17 (C-04 e C-05), com a devolução do estado.
7. S4 da `full` pela chave (C-07), com a devolução da chave.
8. Testes de aparelho (C-20, C-21 e a medida do C-23), filtrados para fora do CI.
9. Roteiro no runbook, com os cuidados; execução no A54 e no emulador local (C-08); resultado registrado.
10. Documentação:
    - matriz e resultados no plano;
    - notas de resultado nos ADR-016 a ADR-021 e ADR-024, e o status do ADR-009;
    - §11;
    - `SKILLS.md`, `context.md` e `project-reference.md`;
    - README do `decoy-app` e do `app`;
    - SPEC-022 e Etapa 2 marcadas como concluídas.

Cada tarefa é um commit. O `./gradlew build` e o job novo passam em cada batch.

## Tamanho

| Parte | BATCH-01 | BATCH-02 | Total |
| --- | ---: | ---: | ---: |
| Código, configuração e CI | 191 (catálogo ~4, `build.gradle.kts` ~10, runner ~22, script ~70, job do CI ~85) | 10 | 201 |
| Testes | 215 (`DecoyVariant` ~85, `DecoyScanTest` ~130) | 300 (casos 2 e 3 ~90, S4 ~80, aparelho ~130) | 515 |
| Margem (25% dos testes) | 54 | 75 | 129 |
| **Total** | **~460** | **~385** | **845** |

**Tamanho real do BATCH-02:** +479 e −52 linhas de código e testes (427 líquidas), acima dos ~385 estimados e abaixo de 500. A diferença vem do ajudante comum (`DecoyScan.kt`), dos controles de estado e do caso 2 pela permissão adotada.

**Revisão do architect (emenda 1.1 da spec):** era ~410 + ~385 = 795. O plano não previa o script nem a detecção de código repetida no job novo. A isenção do detekt (~5 linhas) não entra.

A estimativa usa os tamanhos dos vizinhos: `ScanDeviceEndToEndTest` 143, `DetectionModuleTest` 135, `FullManifestTest` 136 e `DecoyAccessibilityServiceTest` 157. Ficam fora o Markdown, os artefatos do SDD e o PR da `NFC`. Acima de 500, por isso dois batches.

## Riscos

- **Emulador no CI instável ou lento:** a API 26 é a mais antiga, e as imagens antigas sobem mais devagar. Mitigação: o job não é obrigatório até ficar estável; o tempo de cada API é registrado no BATCH-01.
- **Estado do aparelho deixado mudado:** todo `pm disable`, `pm disable-user` e mudança na chave de acessibilidade é devolvido num `finally`, e o roteiro confere o fim. No A54, a chave não é mexida.
- **S6 sempre presente:** por isso a regra é “contém” mais “nunca”, e o score aceita os dois valores da tabela.
- **Play Protect no A54:** ele pode barrar uma isca. O registro diz o que aconteceu, e a variante barrada fica como não conferida no aparelho.
- **Dados do usuário no Room do Tap Guard de debug:** a varredura no A54 grava os apps do aparelho no banco do app. O Gradle desinstala o app no fim, e o banco vai junto. Nada sai do aparelho (sem `INTERNET`).
- **Divergência que exige correção grande:** não se corrige aqui. O registro aponta o ADR e a spec.

## Fora do escopo

- A correção da permissão `NFC` (PR separado, antes).
- Qualquer correção que uma divergência pedir.
- A `full` em aparelho.
- A `lookalike` contra o Tap Guard de release em aparelho.
- A notificação (vigia, F3).
- A tela de varredura (Etapa 3).
- Variante da isca para o S7.
- Leitor de NFC.
- Restaurar ou migrar apps no A54.
- Mudar a ruleset.

## Critérios de aceite

- [x] `hce` vermelha com S1, S2 e S3, e `nfcOnly` amarela com S1 e S2, pelo `ScanDevice` real, nos emuladores 26, 31 e 34 do CI (run da `main` depois do PR #88) e no A54 (critérios da #17).
- [x] `hceDisabled` com S3, e os casos 2 e 3 da #17 com S3, com o estado devolvido. O caso 2 usa a permissão do shell adotada e fica sem conferência na API 26.
- [x] `full` com S1, S2, S3, S5 e S8 sem S4, e com S4 pela chave, devolvida no fim; só no emulador.
- [x] `lookalike` vermelha com S9 no debug.
- [x] Instalador registrado por API (`null` nas APIs 26, 31, 34 e 37 e no A54), com S1 em toda isca.
- [x] Variante esperada e ausente faz o teste falhar.
- [x] Job “Ponta a ponta” com a matriz 26, 31 e 34, que instala as iscas por `adb` e sempre reporta resultado.
- [x] No A54: bancos e carteiras da loja verdes (5 de 5); rótulos reais conferidos (3 de 3), com só contagem e divergências registradas; primeira varredura em 1,1 s com 109 apps.
- [x] Roteiro no runbook, com o resultado esperado e o real de cada passo e os cuidados com o aparelho pessoal; resultado do A54 registrado. O C-08, do emulador local da API 34, ficou não conferido por falta da imagem.
- [x] Matriz documentada, com os não conferidos e o motivo, e o mapa de divergências.
- [x] ktlint, detekt e os testes passam, inclusive em `src/androidTest`.
- [x] Documentação do módulo atualizada.
