# Plan: SPEC-020 — App isca básico (variantes `nfcOnly` e `hce`)

> Planejado em 2026-12-01 · [Issue #15](https://github.com/Valossa515/tap-guard/issues/15) · §11 da especificação · Etapa 2.
> A #15 foi movida com `gh` de “Pronta” para **“Em andamento”** no [Project 2](https://github.com/users/Valossa515/projects/2) antes deste plano; status conferido por nova consulta.
> FT-020 v1.1, `interface: command`, **`feature.estimate-lines: 725`** (emenda 1.1; era 580), **dois batches** (~403 + ~321). Dependência: SPEC-001 (#2), fechada. Desbloqueia a SPEC-021 (#16) e a SPEC-022 (#17).
> Entrega deste planejamento: plano, feature spec e critérios de aceite. Nenhum código, teste, ADR ou documento do produto foi alterado; essas mudanças são tarefas da implementação.

## Resumo e fontes

O `decoy-app` passa a gerar duas variantes de build, `nfcOnly` e `hce`, que **existem só para disparar sinais de propósito, sem fazer nada de verdade**: uma tela com o texto fixo “App de teste do Tap Guard”, a permissão `NFC` e, na `hce`, um serviço de HCE que nunca responde. Nada de internet, nada guardado, nada registrado em log. O CI publica as duas como artefato, ao lado do `app-debug`. Os APKs não vão para loja nenhuma.

Fontes: [#15](https://github.com/Valossa515/tap-guard/issues/15); §5, §8 e §11 de `docs/especificacao.md`; ADR-009, ADR-011, ADR-012, ADR-016 e ADR-018 em `.agent/decisions.md`; o [comentário da SPEC-013 na #17](https://github.com/Valossa515/tap-guard/issues/17#issuecomment-7028460487) (o que a SPEC-022 confere em aparelho) e o [da SPEC-018](https://github.com/Valossa515/tap-guard/issues/17#issuecomment-7279405399) (desempenho em aparelho, sem relação direta com a isca). O plano segue `.agent/SKILLS.md`, `agents/planner.md` e as skills de lacunas, anti-invenção, padrões, segurança, observabilidade e testes Android.

## Análise de lacunas

| Ponto | Situação na especificação | Tratamento |
| --- | --- | --- |
| applicationId por variante | Não definido; ADR-011 fixa `…tapguard.decoy` | **Perguntado. Decisão do usuário:** sufixo por variante (`…decoy.nfconly`, `…decoy.hce`); namespace segue `…decoy`. Emenda no ADR-011 |
| Nome de exibição | Só o texto da tela é fixo | **Perguntado. Decisão:** “Teste Tap Guard NFC” e “Teste Tap Guard HCE”; a tela mostra o texto fixo e, embaixo, o nome da variante |
| Resposta do `processCommandApdu` | “Não responde a nenhum comando” | **Perguntado. Decisão:** devolve `null` sempre e nunca chama `sendResponseApdu` |
| Serviço de HCE desligado no manifesto (caso 1 da #17) | Não coberto pelas variantes da §11 | **Perguntado. Decisão:** fica para a SPEC-021, junto com `full` e `lookalike`. [Comentário deixado na #16](https://github.com/Valossa515/tap-guard/issues/16#issuecomment-7314928390) |
| AIDs e categoria do serviço | Não definidos | Sem bloqueio: proposta abaixo com motivo (AID proprietário `F0…`, categoria `other`). Fica em `assumptions` |
| Ícone | Não definido | Sem bloqueio: proposta abaixo, em `assumptions` |
| `uses-feature` de NFC | Não definido para a isca | Sem bloqueio: `required="false"`, como o `app` (§8), para não depender de hardware NFC no emulador da SPEC-022; em `assumptions` |
| Nome dos artefatos do CI | “Como já faz com o `app-debug`” | Sem bloqueio: um artefato por variante, mesmo padrão do ADR-012 |

**Nenhuma lacuna bloqueante restante.** O que não vem da especificação nem das respostas do usuário está marcado como proposta, para o architect fixar no contrato.

## Objetivo: sinais e score esperados de cada variante

A isca é um alvo reproduzível: cada variante tem um conjunto de sinais conhecido de antemão. Valores pelo `WeightedRiskScorer` da SPEC-017 (pesos da §5: S1 30, S2 15, S3 20, S6 10), com a isca instalada por `adb install` e sem marcar como confiável:

| Variante | Sinais | Score | Nível | Por quê |
| --- | --- | ---: | --- | --- |
| `nfcOnly`, até 7 dias depois de instalar | S1, S2, S6 | 55 | **Amarelo** | Soma 55 < 60. A regra 4 permitiria vermelho (S1 com S2), mas o score não chega lá |
| `nfcOnly`, depois de 7 dias | S1, S2 | 45 | **Amarelo** | |
| `hce`, até 7 dias depois de instalar | S1, S2, S3, S6 | 75 | **Vermelho** | Regra 4 cumprida (S1 com S2 e S3) |
| `hce`, depois de 7 dias | S1, S2, S3 | 65 | **Vermelho** | É o primeiro exemplo da §5 (“APK de fora da loja com NFC e HCE: 65, vermelho”) |

- **S1:** `adb install` deixa como instalador `null` ou `com.android.shell`, conforme a versão do Android; os dois geram S1 (§5, ADR-017). Qual dos dois aparece é conferido na SPEC-022.
- **S2:** `android.permission.NFC` no manifesto das duas variantes (ADR-018).
- **S3:** só na `hce`: serviço com a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE` e `android:permission="android.permission.BIND_NFC_SERVICE"`, que é o critério do inventário (ADR-018). A `nfcOnly` não declara serviço nenhum.
- **S6:** aparece sozinho nos 7 dias seguintes à instalação (ou reinstalação). Não muda o nível de nenhuma variante. Por isso a SPEC-022 deve conferir que os sinais **contêm** S1, S2 e S3 (ou S1 e S2), e não que são exatamente esses.
- **Nunca:** S4, S5, S8 (a única permissão é `NFC`), S7 (categoria `other`, ver abaixo: a isca não entra na lista de pagamento e não pode virar o app padrão) e S9 (o rótulo “Teste Tap Guard NFC/HCE” não tem separador e o esqueleto `testetapguardnfc` não fica perto de nenhum nome de `KnownBanks`; a SPEC-022 confirma pelo coletor real, já que o `decoy-app` não depende de nada).
- As duas instaladas juntas: dois apps na varredura; o nível do aparelho é o pior, vermelho.
- O prefixo `io.github.valossa515.tapguard` não tira a isca do inventário: o próprio app é excluído por comparação exata do `packageName` (ADR-016).
- Marcada como confiável, qualquer variante fica verde (regra 2); a SPEC-022 não deve marcar.

## Variantes no Gradle

- **Product flavors** numa dimensão (nome proposto: `sinais`), com os nomes da §11: `nfcOnly` e `hce`. A SPEC-021 acrescenta `full`, `lookalike` e a variante do HCE desligado na mesma dimensão.
- **applicationId:** `defaultConfig` continua com `io.github.valossa515.tapguard.decoy` (ADR-011); cada flavor tem `applicationIdSuffix`: `.nfconly` e `.hce`. Resultado: `io.github.valossa515.tapguard.decoy.nfconly` e `io.github.valossa515.tapguard.decoy.hce`, que podem ficar instalados juntos. Namespace (pacote do `R` e das classes) continua `io.github.valossa515.tapguard.decoy`.
- **Nome:** `app_name` por flavor em `strings.xml` (pt-BR): “Teste Tap Guard NFC” e “Teste Tap Guard HCE”.
- **Tela:** uma `Activity` lançadora, exportada (obrigatório com filtro de intent desde a API 31), que mostra “App de teste do Tap Guard” e, embaixo, o `app_name` da variante. Proposta para o architect: `android.app.Activity` do framework, sem AndroidX nem Compose, porque o `decoy-app` não depende de nada (§7) e uma dependência AndroidX traria componentes e permissões ao manifesto mesclado (como o `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` e o `ProfileInstallReceiver` no `app`). Com targetSdk 36 a tela é desenhada de borda a borda: o texto precisa de margem para não ficar sob a barra de status.
- **Ícone (proposta):** ícone adaptativo (minSdk 26 dispensa PNG), com um desenho neutro de “teste” (por exemplo, um frasco de laboratório) igual nas duas e o fundo por flavor: amarelo na `nfcOnly` e vermelho na `hce`, a cor do nível esperado, para quem testa achar a variante certa no launcher. Não pode lembrar banco, carteira nem o ícone do Tap Guard.
- **Fontes por flavor:** `src/nfcOnly/res`, `src/hce/res`, `src/hce/AndroidManifest.xml` (só o serviço), `src/hce/res/xml/` (meta-data). Onde fica a classe do serviço (`src/hce/kotlin` ou `src/main/kotlin` declarada só no manifesto da `hce`) é escolha do architect; ver o risco do detekt abaixo.
- **Release:** nada muda. Sem `signingConfig` de release; o `./gradlew build` continua gerando o APK de release sem assinatura, que não é publicado.

**Fora desta spec:** `full` e `lookalike` (SPEC-021); a variante com o serviço desligado no manifesto (SPEC-021, decisão acima); a instalação e a detecção em aparelho (SPEC-022); qualquer variante para S7.

## Serviço de HCE (só na `hce`)

| Item | Valor |
| --- | --- |
| Classe | Subclasse de `HostApduService` (nome proposto: `DecoyApduService`) |
| Manifesto | `android:exported="true"`, `android:permission="android.permission.BIND_NFC_SERVICE"`, filtro com a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE` e `<meta-data android:name="android.nfc.cardemulation.host_apdu_service" android:resource="@xml/…"/>` |
| Meta-data | `<host-apdu-service>` com `android:description` (texto pt-BR em recurso) e um `<aid-group android:category="other">` com um só AID |
| AID | `F05441504755415244484345` (12 bytes): `F0` seguido de `TAPGUARDHCE` em ASCII |
| `processCommandApdu` | Devolve `null` para qualquer entrada; não lê o comando nem os extras |
| `onDeactivated` | Corpo vazio |
| Estado | Nenhum campo, nenhum arquivo, nenhuma preferência, nenhum log; nunca chama `sendResponseApdu` |

Por que é exportado e com meta-data, se o ADR-018 não exige isso para o S3: o sistema NFC só registra o serviço se ele for exportado, exigir `BIND_NFC_SERVICE`, tiver meta-data válido e o pacote tiver a permissão `NFC` (`RegisteredServicesCache`, ADR-018). Assim a isca é um serviço de HCE de verdade, como o de um golpe, e a SPEC-022 testa contra o caso real, não contra o falso positivo aceito.

**Por que esse AID e essa categoria:**
- AID começando por `F` é da categoria “proprietário, não registrado” da ISO/IEC 7816-5. Os AIDs de bandeiras de pagamento começam por `A0` seguido do RID registrado (`A000000003…`, `A000000004…` e assim por diante); um AID `F…` não colide com nenhum deles.
- Não declara o PPSE (`2PAY.SYS.DDF01`, `325041592E5359532E4444463031`) nem o PSE (`1PAY.SYS.DDF01`). Uma maquininha começa sempre pelo PPSE e depois seleciona AIDs de bandeira; o Android só entrega ao serviço comandos que selecionam um AID dele. Logo, **um terminal de pagamento nunca conversa com a isca**.
- Categoria `other`, não `payment`: o serviço não aparece em “Pagamentos por aproximação” e não pode ser escolhido como app de pagamento padrão (sem S7, sem confusão para o usuário do aparelho de teste).
- O texto `TAPGUARDHCE` aparece em qualquer registro de comunicação NFC, deixando claro de onde vem. A SPEC-021 pode seguir o mesmo esquema (`F0` + `TAPGUARD` + nome da variante).
- Tamanho válido para o Android: 5 a 16 bytes, número par de dígitos hexadecimais.

**Por que `null`:** a §11 diz “não responde a nenhum comando”. Pela documentação do `HostApduService`, `null` significa “sem resposta agora”; como o serviço nunca chama `sendResponseApdu`, o leitor fica sem resposta e desiste por tempo esgotado. Nenhum byte sai, nem um código de status.

**Como garantir que não devolve dados nem guarda nada:**
1. Por construção: classe sem campos, método que não lê os parâmetros, sem `Log`, sem `Context` de arquivos ou preferências. A revisão confere (o projeto não usa reflexão em teste para isso).
2. Teste (Robolectric, fonte de teste da `hce`): para uma lista de comandos escrita à mão — SELECT do PPSE, SELECT do próprio AID, SELECT de um AID de bandeira (`A0000000031010`), GET PROCESSING OPTIONS, READ RECORD, um vetor vazio e um vetor de 261 bytes — o retorno é `null`, com `extras` nulo e não nulo, e o vetor de entrada não é alterado.
3. Mesmo teste, depois de todas as chamadas: `ShadowLog.getLogs()` vazio (o `ShadowLog` é limpo antes); `context.fileList()`, `context.databaseList()` e as pastas `shared_prefs` e `cache` sem nada. Se a classe chamasse `sendResponseApdu` sem estar ligada ao sistema, o `HostApduService` do framework registraria um erro no log; o architect confere se o Robolectric 4.18 roda esse caminho real, e, se rodar, o teste de log também pega essa chamada.
4. `onDeactivated` com os dois motivos (`DEACTIVATION_LINK_LOSS`, `DEACTIVATION_DESELECTED`) não lança, não registra log e não grava nada.

## Segurança

- **Sem `INTERNET`:** o `MergedManifestTest` do `decoy-app`, que roda em cada variante, compara as permissões pedidas com o conjunto exato `{android.permission.NFC}`, e um caso separado diz pelo nome que `android.permission.INTERNET` não está lá. O passo “Nenhum manifesto declara INTERNET” do CI já varre todos os `AndroidManifest.xml`, inclusive o de `src/hce/`.
- **Componentes:** o mesmo teste exige que os exportados sejam exatamente a `Activity` (nas duas) e o serviço (só na `hce`), sem receptor nem provedor. Como o módulo não tem dependência de produção, nada é mesclado de fora.
- **Nada guardado:** sem banco, sem DataStore, sem arquivos, sem `SharedPreferences`; teste acima. Backup do Android não muda (não há o que copiar).
- **Sem log de APDU:** teste com `ShadowLog`, acima. A isca não usa `android.util.Log` em lugar nenhum.
- **Nada de AID de bandeira real** nem de PPSE; teste do meta-data (abaixo).
- **Identificação:** nome “Teste Tap Guard …”, tela “App de teste do Tap Guard”, ícone que não lembra banco, descrição do serviço em pt-BR dizendo que é teste. O README do módulo diz que a isca não deve ir para aparelho de quem não é da equipe.
- **Nenhum malware real, nenhum dado de cartão:** a isca não lê cartão (sem modo leitor, sem `IsoDep`).

## Testes

**Robolectric (JUnit 4), no `decoy-app`, por variante.** Dependências só de teste: `robolectric` e `androidx-test-core` do catálogo, com `unitTests.isIncludeAndroidResources = true`, como no `app`. `@Config(sdk = [36])` (targetSdk), sem matriz: a isca não tem ramo por versão (`conventions.md`). O `./gradlew build` roda os testes de unidade só em `nfcOnlyDebug` e `hceDebug` (padrão do AGP 9; corrigido na revisão do architect, o plano dizia “quatro variantes”).

| Onde | Testes |
| --- | --- |
| `src/test` (as duas variantes) | Permissões = `{NFC}` exatamente; `INTERNET` ausente; `NFC` declarada; a `Activity` é lançadora e exportada; rótulo contém “Tap Guard” e não está vazio; `uses-feature` de NFC não obrigatório (se o Robolectric expuser `reqFeatures`; senão, o architect escolhe outra forma de conferir) |
| `src/test` (as duas variantes) | Tela: a `Activity` sobe e mostra “App de teste do Tap Guard” e o nome da variante |
| `src/testNfcOnly` | applicationId termina em `.nfconly`; nenhum serviço declarado; a consulta do ADR-018 (`queryIntentServices` com a ação de HCE e `MATCH_DISABLED_COMPONENTS`) não acha nada do pacote; exportados = só a `Activity` |
| `src/testHce` | applicationId termina em `.hce`; a consulta do ADR-018 acha exatamente o serviço, com `permission == BIND_NFC_SERVICE`, exportado; exportados = `Activity` + serviço; o meta-data lido do `ServiceInfo` tem uma `aid-group` de categoria `other` com exatamente o AID `F05441504755415244484345`; todo AID começa por `F`, tem de 5 a 16 bytes, e nenhum é o PPSE ou o PSE |
| `src/testHce` | Serviço: os casos de `null`, entrada intacta, sem log e sem arquivos acima |

Os valores esperados (AID, applicationIds, textos) ficam escritos à mão no teste, nunca lidos dos recursos de produção, para que trocar um valor quebre o teste (mesma regra das listas da SPEC-015).

**Fica para a SPEC-022 (aparelho e emulador):**
- `adb install` das duas variantes (o critério “Instala por `adb install`” da #15 só se prova de verdade num aparelho ou emulador; aqui o Robolectric prova o manifesto e o CI prova que os APKs existem);
- qual instalador o Android grava (`null` ou `com.android.shell`) e o S1;
- o `ScanDevice` real achando a `hce` vermelha com S1, S2 e S3 e a `nfcOnly` amarela;
- os casos 2 e 3 do comentário da #17 com a `hce` (`pm disable` do serviço e `pm disable-user` do app), e o caso 1 com a variante da SPEC-021;
- o serviço registrado pelo sistema NFC num aparelho com NFC; opcional: um leitor que seleciona o AID da isca recebe só tempo esgotado.

## Distribuição

- Nenhuma loja: sem assinatura de release, sem tarefa de publicação; o README do módulo diz isso.
- CI, no job “Build e testes”, depois de “Publica o APK de debug” e com o mesmo `if`: **dois passos** `actions/upload-artifact` (mesmo SHA `cf430e030ddbb5b0abf93d22962f4752f3646cd9 # v7.0.2`), cada um com `if-no-files-found: error`:
  - artefato `decoy-nfcOnly-debug`: `decoy-app/build/outputs/apk/nfcOnly/debug/decoy-app-nfcOnly-debug.apk`;
  - artefato `decoy-hce-debug`: `decoy-app/build/outputs/apk/hce/debug/decoy-app-hce-debug.apk`.
- Dois passos, não um com dois caminhos: com vários caminhos, o `if-no-files-found: error` só falha se **nenhum** arquivo existir, e um APK faltando passaria.
- Nenhuma chamada nova ao Gradle: o `assemble` dentro do `./gradlew build` já gera os APKs de debug de todos os flavors.
- Cada execução do CI assina com uma chave de debug nova: para trocar um APK da isca por outro de outra execução, `adb uninstall` antes (o runbook explica).

## Escopo

| Ação | Arquivos (propostos; o architect fixa) |
| --- | --- |
| Alterar | `decoy-app/build.gradle.kts` (flavors, sufixos, `testOptions`, dependências de teste, fontes do detekt se preciso) |
| Alterar | `decoy-app/src/main/AndroidManifest.xml` (rótulo, ícone, permissão `NFC`, `uses-feature`, `Activity`) |
| Criar | `Activity` da tela; `strings.xml` em `main`, `nfcOnly` e `hce`; ícone adaptativo e cores por flavor |
| Criar (BATCH-02) | `src/hce/AndroidManifest.xml`, `src/hce/res/xml/` do meta-data, classe do serviço |
| Criar | `MergedManifestTest` do `decoy-app`, testes por flavor, teste da tela, teste do serviço |
| Remover | `DecoyAppSmokeTest.kt` (substituído) |
| Alterar | `.github/workflows/ci.yml` (dois passos de artefato) |
| Documentação | `decoy-app/README.md` (variantes, ids, sinais esperados, instalação, “não vai para a loja”; corrigir compileSdk 36 → 37), `.agent/decisions.md` (ADR-024 novo; emendas no ADR-011, ADR-012 e status do ADR-009), §11 de `docs/especificacao.md` (nomes, ids, AID e categoria, resposta `null`, variante do HCE desligado movida para a SPEC-021), `.agent/SKILLS.md` (application id, permissões e teste de manifesto da isca, CI), `.agent/project-reference.md`, `.agent/context.md`, `.agent/runbook.md` (o `TODO` de instalação da isca), `.agent/conventions.md` (estrutura) |

Sem mudança no `app`, nos `core-*`, no banco, nas permissões do `app`. O `PROVISIONAL_PACKAGE_NAME` do `app` (`…tapguard.decoy`) é um texto provisório da T4, não uma consulta; fica como está até a T4 receber dados reais.

## Estimativa e batches

| Parte | BATCH-01 | BATCH-02 | Total |
| --- | ---: | ---: | ---: |
| Código e recursos (Kotlin, XML, Gradle, CI) | 120 | 80 | 200 |
| Testes | 125 | 180 | 305 |
| Margem de testes (~25%) | 31 | 45 | 76 |
| **Total** | **~280** | **~300** | **580** |

Estimativa do planejamento; a revisão do architect a recalculou pelos arquivos do contrato (~376 + ~321 = 700; seção “Revisão do architect”). Sem os artefatos do SDD e sem a documentação em Markdown. Acima de 500, então **dois batches**, pela regra do planner “um adaptador da plataforma e a lógica, separados”: cada um compila, passa nos testes e pode ser revisado sozinho.

- **BATCH-01 — base e `nfcOnly`** (`Refs #15`): dimensão de flavors só com `nfcOnly`, sufixo, tela, nome, ícone, permissão `NFC`, `uses-feature`, dependências de teste, `MergedManifestTest`, testes da `nfcOnly` e da tela, artefato `decoy-nfcOnly-debug`, README parcial.
- **BATCH-02 — `hce`** (`Closes #15`): flavor `hce`, manifesto e meta-data do serviço, a classe, testes do manifesto e do serviço, artefato `decoy-hce-debug`, ADR-024 e emendas, §11 e documentos de contexto.

Branch proposta: `spec-020-app-isca`; PRs com “SPEC-020 BATCH-01” e “SPEC-020 BATCH-02” no título. Nenhuma branch ou PR foi criado neste planejamento.

## Tarefas

1. [ ] Architect: revisar os artefatos, fixar nomes (dimensão, classes, recursos), onde fica a classe do serviço, a forma de conferir `uses-feature` e o comportamento do Robolectric com `sendResponseApdu`; gravar o contrato.
2. [ ] BATCH-01: flavors com `nfcOnly`, tela, nome, ícone, manifesto, testes e artefato do CI.
3. [ ] BATCH-02: flavor `hce`, serviço, meta-data, testes e artefato do CI.
4. [ ] Documentação: ADR-024 e emendas, §11, README e documentos de contexto (no BATCH-02, salvo o README parcial do BATCH-01).
5. [ ] `./gradlew build` verde nos dois PRs; validar specs e contrato com `.agent/scripts/validate-spec.sh`.

## Riscos e pontos a conferir no contrato

- **detekt e flavors:** a tarefa `detekt` sem tipo lê por padrão só `src/main` e `src/test`; código em `src/hce/kotlin` ou `src/testHce/kotlin` ficaria sem análise no `./gradlew build`. Ou as fontes entram com `source.from(...)` (como o `testFixtures` do `core-domain`), ou a classe do serviço fica em `src/main` e só o manifesto da `hce` a declara. O ktlint-gradle 14 cria tarefas por conjunto de fontes Android, mas também precisa ser conferido.
- **Meta-data no Robolectric:** ler o XML do `host-apdu-service` pelo `ServiceInfo` (com `GET_META_DATA`) no Robolectric 4.18 precisa ser confirmado; se não funcionar, o teste lê o recurso XML direto.
- **Consulta de HCE no Robolectric:** para o próprio manifesto, o Robolectric deve resolver o filtro de intent do serviço (diferente do caso do `installPackage` da SPEC-013); conferir.
- **`sendResponseApdu` e log:** ver item 3 da seção do serviço.
- **Emulador sem NFC:** se o `uses-feature` com `required="false"` não bastar para instalar num emulador sem NFC, a SPEC-022 descobre; a SPEC-020 não afirma isso.

## Aceite

Critérios completos em `.agent/specs/acceptance/spec-020-app-isca.acceptance.toon`; feature em `.agent/specs/features/spec-020-app-isca.spec.toon`.

- [ ] Duas variantes `nfcOnly` e `hce`, com applicationIds `…decoy.nfconly` e `…decoy.hce`, nomes “Teste Tap Guard NFC” e “Teste Tap Guard HCE”, ícone e tela que identificam a isca.
- [ ] Permissões pedidas = `{NFC}` exatamente, nas duas; sem `INTERNET`; exportados = `Activity` (+ serviço na `hce`).
- [ ] `nfcOnly` sem serviço; `hce` com um serviço que o inventário do ADR-018 acha.
- [ ] Meta-data com só o AID proprietário `F05441504755415244484345`, categoria `other`, sem PPSE nem AID de bandeira.
- [ ] `processCommandApdu` devolve `null` para qualquer entrada, sem log e sem gravar nada (teste).
- [ ] CI publica `decoy-nfcOnly-debug` e `decoy-hce-debug`, falhando se faltar um APK.
- [ ] Sinais e níveis esperados de cada variante documentados no README e no ADR-024; verificação em aparelho deixada para a SPEC-022 e a variante do HCE desligado para a SPEC-021.
- [ ] ktlint, detekt e testes passam; documentação do módulo atualizada.

## Revisão do architect — 2026-12-01

Detalhes em `.agent/plans/spec-020-app-isca-architecture.md` e no contrato `.agent/specs/contracts/spec-020-app-isca.contract.toon`. **Nenhuma decisão de comportamento mudou**; o fluxo seguiu para o BATCH-01.

- **detekt:** provado no projeto descartável que uma violação em `src/hce/kotlin`, `src/nfcOnly/kotlin`, `src/testHce/kotlin` ou `src/testNfcOnly/kotlin` **passava** no build. Correção: `detekt { source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") }) }`; com ela, a violação derruba o build nas quatro pastas.
- **ktlint:** já cobre as pastas das variantes (uma tarefa por pasta); violação derruba o build sem configuração.
- **lint:** o `lint` do `check` só analisava a variante padrão (`hceDebug`); um `NewApi` em `src/nfcOnly` passava. Correção: o `check` depende do lint de cada flavor em debug, gerado de `android.productFlavors`.
- **Nomes:** dimensão `signals` (identificadores em inglês); `DecoyActivity`, `DecoyApduService` (em `src/hce/kotlin`), `MergedManifestTest`, `DecoyActivityTest`, `NfcOnlyManifestTest`, `HceManifestTest`, `DecoyApduServiceTest`.
- **Testes:** respostas do Robolectric conferidas no clone (sufixo no `packageName`, `reqFeatures` com `flags = 0`, consulta do ADR-018 e meta-data legíveis); `sendResponseApdu` só aparece no `ShadowLog` depois de rodar o looper principal, então o teste do BATCH-02 roda o looper antes de exigir log vazio.
- **CI:** nenhum teste pegaria a remoção do passo de artefato (mutação pedida). Entra o passo “APK de cada variante da isca publicado” em “Regras do projeto”, que exige um passo de artefato por variante declarada no `build.gradle.kts`.
- **Estimativa pelos arquivos do contrato:** BATCH-01 ~376, BATCH-02 ~321, total 697 → `estimate-lines: 700`. Os dois batches continuam abaixo de 500.

## Conferência do planejamento — 2026-12-01

- #15 movida para “Em andamento” no Project 2 com `gh project item-edit`; consulta posterior devolveu “Em andamento”.
- Quatro perguntas ao usuário (applicationId, nomes, resposta do serviço, variante do HCE desligado); as respostas estão na análise de lacunas.
- Comentário deixado na #16 com a pendência da variante do HCE desligado: <https://github.com/Valossa515/tap-guard/issues/16#issuecomment-7314928390>.
- `.agent/scripts/validate-spec.sh .agent/specs`: feature e aceite da SPEC-020 válidos (46 arquivos, sem erro). Colunas das tabelas TOON conferidas; **13 regras cobertas por 18 critérios**; `feature-ref: FT-020` e estimativa 580 coerentes entre os artefatos.
- Nenhum código, teste, ADR ou documento do produto alterado. Build e testes não executados nesta etapa. Os três artefatos estão no working tree, sem commit (branch atual `chore/limpa-overrides-sdd-1.9.1`).

## Execução do BATCH-01 — 2026-12-01

- Branch `spec-020-app-isca` (do `main` em 334ba0e), sem push. Commits: artefatos do planejamento; tarefas 1 a 3 do builder (build, tela e manifesto, CI); emenda 1.1 do contrato e o `detekt.yml`; testes (tarefa 4); documentação (tarefa 5).
- 13 testes novos passam; `./gradlew build` completo verde. Dez mutações pegas (detalhes em `spec-020-app-isca-tests.md`).
- Documentação: README do módulo, ADR-024 (novo), emendas no ADR-011 e no ADR-012, status do ADR-009, §11, `SKILLS.md`, `project-reference.md`, `context.md`, `conventions.md`, `runbook.md`.

## Execução do BATCH-02 — 2026-12-01

- Branch `spec-020-app-isca-batch-02` (do `main` em 2650f30, depois do merge do BATCH-01), sem push. Commits: tarefas 1 a 4 do builder (variante `hce` com sufixo, nome e cor; `DecoyApduService` e a declaração no manifesto; meta-data com o AID; artefato `decoy-hce-debug` no CI); testes (tarefa 5); documentação (tarefa 6).
- 10 testes novos passam (18 em `hceDebug`); `./gradlew build` completo verde. Treze mutações pegas (detalhes em `spec-020-app-isca-tests.md`).
- As respostas do Robolectric foram as do projeto descartável; nenhuma emenda no contrato.
- Documentação: README do módulo (serviço, AID, testes, artefato e comandos da `hce`), ADR-024 (serviço, AID, categoria, `null`, alternativas e conferência), status do ADR-009, §11, `SKILLS.md`, `project-reference.md`, `runbook.md`.
