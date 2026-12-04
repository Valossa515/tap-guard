# Architecture: SPEC-021 — Variantes completas do app isca (`full`, `lookalike` e `hceDisabled`)

> Entrada: `.agent/plans/spec-021-variantes-isca.md` (aprovado pelo usuário em 2026-12-02), `.agent/specs/features/spec-021-variantes-isca.spec.toon` e `.agent/specs/acceptance/spec-021-variantes-isca.acceptance.toon`, as duas na emenda 1.1 desta revisão.
> Contrato: `.agent/specs/contracts/spec-021-variantes-isca.contract.toon` (v1.0; emendas 1.1 a 1.5) · revisão do architect em 2026-12-02.

**Resultado da revisão: aprovada sem mudança de comportamento.** Ficam as quatro decisões do planejamento, as cinco decisões do usuário para o architect e os três batches.

O que muda:
- **forma do Gradle:** `directories.add` no lugar de `srcDir`, que o AGP 9 marca como obsoleto;
- **dois cenários de teste:**
  - o serviço da `hce` ligado, como controle da `hceDisabled`;
  - a classe do serviço presente e subclasse de `HostApduService` na `hceDisabled`, para que tirar a pasta compartilhada seja pego por uma asserção;
- **documentação por batch:** cada batch atualiza os documentos que ele deixaria desatualizados;
- **Play Protect** no plano, na lista da SPEC-022 e no runbook;
- **estimativa:** 1030 → 1110, com cada batch abaixo de 500.

Pela instrução do usuário, o fluxo segue para o BATCH-01.

## Decisões do usuário fixadas no contrato (2026-12-02)

| Ponto | Decisão |
| --- | --- |
| Serviço de HCE em três variantes | Pasta compartilhada, como proposto (`src/hceService`, mais `src/testHceService` para o ajudante de teste) |
| Serviço de acessibilidade da `full` | `android:exported="true"` com `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"` |
| Banco fictício no `app` | Objeto por build type: `TestBanks` em `src/debug` (com o banco) e em `src/release` (vazio); nada de multibinding |
| Prova de que o release não tem o banco | Só o passo do CI no dex, com os dois controles positivos (nome e pacote no debug; `Nubank` no release); sem teste em `src/testRelease` |
| Prova por reflexão | Vale para o `DecoyAccessibilityService` (BATCH-02) e também para o `DecoyApduService` (BATCH-01): sem campos e só os métodos esperados |
| Play Protect | Entra no plano, na lista da SPEC-022 e no runbook (como proceder no aparelho de teste) |

## Summary

As três variantes entram na dimensão `signals`, cada uma com `applicationIdSuffix`.

**Serviço de HCE compartilhado:**
- a classe `DecoyApduService` e o recurso do meta-data passam de `src/hce` para `src/hceService`;
- `src/hceService` é somada às fontes das variantes que declaram o serviço com `android.sourceSets.named(flavor) { kotlin.directories.add(...); res.directories.add(...) }`;
- o ajudante que lê o meta-data nos testes vai para `src/testHceService`, somada aos conjuntos de teste dessas variantes;
- cada variante declara o seu `<service>` no próprio manifesto.

**Permissões:** a regra "permissões exatamente `{NFC}`" sai de `src/test` (todas as variantes) e vai para o teste de cada variante, porque a `full` (BATCH-02) pede mais três.

**`app` (BATCH-03):**
- o S9 recebe `KnownBanks.apps + TestBanks.apps`;
- o detekt passa a ler todas as pastas `src/*/kotlin`, com a isenção de teste do ADR-024;
- o `check` roda também o lint de release;
- um passo do CI procura o banco fictício nos dex dos dois APKs.

## Pattern Analysis

| Padrão existente | Exemplos | Seguido em |
| --- | --- | --- |
| Uma pasta por variante e uma pasta de teste por variante, com valores escritos à mão | `src/nfcOnly`, `src/hce`, `src/testNfcOnly`, `src/testHce` (SPEC-020) | `src/hceDisabled`, `src/testHceDisabled`; BATCH-02 e BATCH-03 com `full` e `lookalike` |
| Pasta somada às fontes de um conjunto que o padrão não lê | `core-domain/build.gradle.kts` (`detekt.source.from("src/testFixtures/kotlin")`); `decoy-app` (`detekt.source.setFrom(fileTree(...))`) | `android.sourceSets.named(flavor) { kotlin.directories.add("src/hceService/kotlin") }` |
| Código de teste compartilhado entre conjuntos | `core-domain/src/testFixtures` (`anInstalledApp`, `aRiskResult`) usado por três módulos | `src/testHceService/kotlin/.../AidGroup.kt`, usado por `testHce` e `testHceDisabled` (e `testFull` no BATCH-02) |
| Consulta do ADR-018 sobre o próprio manifesto, com controle positivo na variante vizinha | `NfcOnlyManifestTest` e `HceManifestTest` | `HceDisabledManifestTest` (com e sem `MATCH_DISABLED_COMPONENTS`) e o controle novo no `HceManifestTest` |
| Um passo de artefato por variante, cobrado pelo passo "APK de cada variante da isca publicado" | `decoy-nfcOnly-debug`, `decoy-hce-debug` | `decoy-hceDisabled-debug`, `decoy-full-debug`, `decoy-lookalike-debug` |
| Arquivo por build type do AGP | Nenhum no projeto | **Padrão novo no BATCH-03** (`app/src/debug`, `app/src/release`), decidido pelo usuário; o ADR-024 já trata o equivalente para flavors (detekt e lint nas pastas) |

## Provas no projeto descartável

Clone local do `main` (843e9b2) no scratchpad da sessão. As provas do planejamento estão no plano; estas são da revisão (JDK 21, Windows):

| Pergunta | Resposta | Uso |
| --- | --- | --- |
| `srcDir` em conjunto de teste (`sourceSets.named("testHceDisabled")`) | Funciona: um teste em `src/testHceDisabled` usou uma função de `src/testHceService` e passou | `src/testHceService` |
| `srcDir` no AGP 9.3.3 | Compila, mas o Kotlin DSL avisa: "'fun srcDir(srcDir: Any): Any' is deprecated. Use `directories` mutable set instead." | **Mudança:** `kotlin.directories.add(...)` e `res.directories.add(...)` |
| `directories.add` | Sem aviso; testes de `hce`, `hceDisabled` e `full` rodam, e o lint de `full`, `hce` e `hceDisabled` passa, assim como o ktlint e o detekt | contrato |
| Classe do serviço nos APKs (`grep -a` nos dex) | `hceDisabled`, `hce` e `full`: 1; `nfcOnly` e `lookalike`: 0 | o APK sem HCE continua sem a classe (ADR-024) |
| Consulta do ADR-018 na `hceDisabled` (APIs 26 a 36, no planejamento) | Com `MATCH_DISABLED_COMPONENTS`: o serviço, com `enabled=false`, exportado e `BIND_NFC_SERVICE`; sem o flag: nada | `HceDisabledManifestTest` |

## Revisão dos nomes

| Nome | Veredito | Motivo |
| --- | --- | --- |
| Flavors `full`, `lookalike`, `hceDisabled` e sufixos `.full`, `.lookalike`, `.hcedisabled` | Mantidos | Nomes da §11 e da #16; sufixo em minúsculas, como `.nfconly` |
| Pasta `src/hceService` | Mantida | Diz o que tem (o serviço de HCE) e não é nome de variante, então o AGP não cria conjunto de fontes com esse nome |
| Pasta `src/testHceService` | Nova | Mesma lógica; casa com `**/src/test*/**` do `decoy-app/detekt.yml` |
| `AidGroup.kt` (emenda 1.1; era `HceServiceMetaData.kt`), com `internal data class AidGroup` e `internal fun aidGroups(context, serviceClassName)` | Novo | Tira do `HceManifestTest` o leitor de meta-data, sem mudança de comportamento; `internal` porque cada conjunto de teste é uma compilação |
| `HceDisabledManifestTest` | Novo | Segue `NfcOnlyManifestTest` e `HceManifestTest` |
| `DecoyAccessibilityService`, `decoy_accessibility_service.xml`, `decoy_accessibility_description` (BATCH-02) | Fixados | Prefixo `Decoy` do módulo; o XML segue `decoy_apdu_service` |
| `FullManifestTest`, `DecoyAccessibilityServiceTest`, `LookalikeManifestTest` (BATCH-02 e BATCH-03) | Fixados | Mesmo padrão |
| `TestBanks` (`internal object`, `val apps: Set<KnownBankApp>`), no pacote `di` do `app` (BATCH-03) | Fixado | Diz que são bancos de teste; fica ao lado do `DetectionModule`, único consumidor |
| `TestBanksTest` (`app/src/testDebug`) e `FictitiousBankNameTest` (`app/src/test`) (BATCH-03) | Fixados | O primeiro testa a lista de debug e o grafo; o segundo vale nos dois builds |
| Passo do CI "Banco de teste só no APK de debug" (BATCH-03) | Fixado | Diz o que exige |
| Artefatos `decoy-hceDisabled-debug`, `decoy-full-debug`, `decoy-lookalike-debug` | Fixados | Formato da SPEC-020, e o que a verificação do CI espera (`decoy-<flavor>-debug`) |

## Layer Decisions

| Parte | Decisão | Justificativa |
| --- | --- | --- |
| Build (`decoy-app`) | `create("hceDisabled")` com `.hcedisabled` (BATCH-01), `create("full")` (BATCH-02), `create("lookalike")` (BATCH-03). Um laço `listOf("hce", "hceDisabled")` (a `full` entra no BATCH-02) soma `src/hceService/kotlin` e `src/hceService/res` ao conjunto da variante, e `src/testHceService/kotlin` ao `test<Variante>` | Provado no clone; `directories.add` evita a API obsoleta |
| Serviço de HCE | Classe e meta-data em `src/hceService`; a descrição do serviço (`decoy_service_description`) passa de `src/hce/res/values/strings.xml` para `src/hceService/res/values/strings.xml`; cada manifesto declara o `<service>` (`hceDisabled` com `android:enabled="false"`) | Um conjunto de fontes só tem um manifesto; a declaração é o que difere entre as variantes |
| Testes de permissão | O caso "exatamente `{NFC}`" sai do `MergedManifestTest` e vai para `NfcOnlyManifestTest`, `HceManifestTest` e `HceDisabledManifestTest`; o `MergedManifestTest` passa a exigir só que `NFC` esteja pedida | A `full` pede mais três permissões; o conjunto exato de cada variante fica escrito à mão no teste dela |
| Reflexão | `DecoyApduServiceTest` exige `declaredFields` vazio e `declaredMethods` com os nomes `{processCommandApdu, onDeactivated}`; no BATCH-02, o `DecoyAccessibilityServiceTest` exige o mesmo com `{onAccessibilityEvent, onInterrupt}` | Decisão do usuário; no clone, as duas classes não têm campos |
| `hceDisabled` nos testes | Os nomes de classe ficam como literais (`"io.github.valossa515.tapguard.decoy.DecoyApduService"`), não `DecoyApduService::class`; um cenário carrega a classe pelo nome e exige uma subclasse de `HostApduService` | Sem a classe, a mutação "tirar a pasta compartilhada" seria pega pela compilação e não por uma asserção (seção Mutation Check do tester) |
| `hce` nos testes | Cenário novo: a consulta do ADR-018 **sem** `MATCH_DISABLED_COMPONENTS` acha o serviço da `hce` | Controle da `hceDisabled`: sem ele, `android:enabled="false"` posto na `hce` passaria |
| CI (BATCH-01) | Passo "Publica o APK da isca hceDisabled" (`decoy-hceDisabled-debug`, mesmo SHA do v7.0.2, `if-no-files-found: error`) depois do passo da `hce` | Padrão do ADR-024; a verificação existente cobra o passo |
| `full` (BATCH-02) | Permissões `SYSTEM_ALERT_WINDOW`, `READ_SMS`, `RECEIVE_SMS`; `uses-feature android.hardware.telephony required=false`; o `<service>` de HCE; o `DecoyAccessibilityService` exportado, com `BIND_ACCESSIBILITY_SERVICE`, filtro e meta-data, e sem `android:label` próprio; XML só com `android:description` e `android:canRetrieveWindowContent="false"` | Plano aprovado e decisões do usuário |
| `app` (BATCH-03) | `TestBanks` em `src/debug` e `src/release`; `BankLookalikeCollector(KnownBanks.apps + TestBanks.apps)`; o S1 sem mudança; `detekt { source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") }) }`; `app/detekt.yml` com a isenção `**/src/test*/**` nas nove regras, sem perder os `ignoreAnnotated` atuais; `check` depende de `lintRelease` | Plano aprovado e provas do clone |
| CI (BATCH-03) | Passo "Banco de teste só no APK de debug" depois do build: `unzip -p <apk> 'classes*.dex' \| grep -a -c`; o release sem `Tap Guard Teste` e sem `tapguard.testbank`, e com `Nubank`; o debug com os dois | Decisão do usuário: prova só pelo CI, com dois controles positivos |

## Documentação por batch

O plano deixava os ADRs, a §11 e os documentos de contexto para o BATCH-03. A revisão muda isso: **cada batch atualiza o que ele mesmo deixaria desatualizado.** O motivo é que, depois do BATCH-01, o `SKILLS.md` diria que o `MergedManifestTest` exige "exatamente `{NFC}`" e que o serviço fica em `src/hce/kotlin`, e as duas coisas já seriam falsas.

| Batch | Documentos |
| --- | --- |
| BATCH-01 | `decoy-app/README.md` (a `hceDisabled`, a pasta compartilhada, as permissões por variante, o Play Protect), ADR-024 (emenda da SPEC-021 com a pasta compartilhada, a `hceDisabled` e a reflexão do `DecoyApduService`), §11 (nome, id e nível da `hceDisabled`), `SKILLS.md` (sufixos, o parágrafo dos testes de manifesto da isca, CI), `runbook.md` (instalar a `hceDisabled`; Play Protect), `project-reference.md` e `context.md` onde listam os sufixos |
| BATCH-02 | O mesmo conjunto, para a `full` (acessibilidade ligada e desligada, permissões só declaradas) |
| BATCH-03 | O mesmo conjunto, para a `lookalike`; ADR-020 (banco fictício só no debug) e ADR-023 (S9 do `DetectionModule`), `SKILLS.md` (detekt e lint do `app`, passo do dex) |

## Play Protect (pedido do usuário)

- **O que se sabe:**
  - o Play Protect pode avisar na instalação, desativar ou remover um app que julgue nocivo, e a `full` tem o perfil que ele procura (acessibilidade, SMS, HCE, sobreposição);
  - a "proteção reforçada contra fraudes" do Play Protect, em piloto no Brasil desde junho de 2024, barra instalações vindas de navegador, mensageiro e gerenciador de arquivos quando o app pede `RECEIVE_SMS`, `READ_SMS`, acesso a notificações ou acessibilidade ([Google Security Blog, fev/2024](https://security.googleblog.com/2024/02/piloting-new-ways-to-protect-Android-users-from-financial-fraud.html); [TI Inside, 26/06/2024](https://tiinside.com.br/en/26/06/2024/Google-launches-pilot-of-new-Play-Protect-against-fraud-in-Brazil/); [Tecnoblog](https://tecnoblog.net/noticias/android-ganha-protecao-contra-sideloading-no-brasil-para-evitar-golpes/)).
- **O que não foi conferido:** as fontes não dizem se `adb install` está fora desse bloqueio. As outras variantes podem receber o aviso comum, sem o bloqueio.
- **No runbook (BATCH-01), para o aparelho de teste:**
  - nunca instalar a isca num aparelho pessoal;
  - no aviso do Play Protect durante a instalação, escolher "Instalar mesmo assim" e não enviar o app para análise;
  - se ele desativar ou remover a isca, desligar no aparelho de teste a opção "Verificar apps com o Play Protect" (Play Store › Play Protect › configurações) e, se preciso, a opção de desenvolvedor "Verificar apps por USB", e reinstalar;
  - ligar as duas de novo no fim;
  - os nomes dos menus mudam conforme a versão do Android e da Play Store.
- **Na lista da SPEC-022:** conferir se o Play Protect avisa, bloqueia, desativa ou remove cada variante instalada por `adb`, e registrar o que for preciso fazer.

## Dependencies

- **Reusing:** robolectric, androidx-test-core e junit4 do catálogo; o SHA do `actions/upload-artifact` v7.0.2; o padrão de testes da SPEC-020; no BATCH-03, `KnownBanks`, `KnownBankApp`, `BankLookalikeCollector`, `anInstalledApp` (fixtures do `core-domain`) e o Hilt de teste já no `app`.
- **New:** nenhuma.

## Database Changes

Nenhuma.

## Test Strategy Rationale

- Robolectric (JUnit 4), `@Config(sdk = [36])`, valores escritos à mão, nomes de teste entre crases, como na SPEC-020. Sem matriz de APIs: no planejamento, ela deixou incompleto o cache de ICU do Robolectric no Windows, e a isca não tem ramo por versão.
- **Testes que o BATCH-01 muda ou cria:**
  - `MergedManifestTest`: "exatamente `{NFC}`" vira "`NFC` pedida";
  - `NfcOnlyManifestTest` e `HceManifestTest`: ganham "exatamente `{NFC}`";
  - `HceManifestTest`: ganha o controle "ligado" e passa a usar o ajudante;
  - `DecoyApduServiceTest`: ganha a reflexão;
  - `HceDisabledManifestTest`: novo, com sete cenários.
- **O `DecoyApduServiceTest` não roda na `hceDisabled`:** é a mesma classe, testada na `hce`.
- **O que o BATCH-01 não consegue pegar:** a mutação "voltar o 'exatamente `{NFC}`' para `src/test`" sobrevive nele, porque todas as variantes do BATCH-01 pedem só `NFC`; ela só derruba algo quando a `full` existir (BATCH-02). Fica registrada no plano de testes e é rodada de novo no BATCH-02. No BATCH-01, o que se confere é o caminho inverso: uma permissão a mais em qualquer variante ainda é pega pelo teste da variante.

## Estimativa contra os arquivos do contrato

Contagem por arquivo, calibrada pelo BATCH-02 da SPEC-020 (84 linhas de código e 243 de testes para a `hce`). Linhas apagadas não entram.

| Arquivo | BATCH-01 | BATCH-02 | BATCH-03 |
| --- | ---: | ---: | ---: |
| `decoy-app/build.gradle.kts` | 16 | 5 | 4 |
| `DecoyApduService.kt` (movido; KDoc) | 4 | — | — |
| Strings da `hce` e da pasta compartilhada | 6 | — | — |
| Manifesto da variante | 24 | 50 | — |
| Strings e cores da variante | 8 | 12 | 8 |
| `DecoyAccessibilityService.kt` e XML | — | 40 | — |
| `app`: `TestBanks` (debug e release), `DetectionModule` | — | — | 36 |
| `app/build.gradle.kts` e `app/detekt.yml` | — | — | 36 |
| `ci.yml` (artefato; no BATCH-03, mais o passo do dex) | 8 | 8 | 43 |
| **Código e recursos** | **66** | **115** | **127** |
| `MergedManifestTest` (mudança) | 8 | — | — |
| `NfcOnlyManifestTest` / `HceManifestTest` (casos novos) | 15 / 30 | — | — |
| `AidGroup.kt` (tirado do `HceManifestTest`) | 55 | — | — |
| `DecoyApduServiceTest` (reflexão) | 15 | — | — |
| `HceDisabledManifestTest` | 105 | — | — |
| `FullManifestTest`, `DecoyAccessibilityServiceTest`, `DecoyActivityTest` | — | 120 + 130 + 22 | — |
| `LookalikeManifestTest`, `TestBanksTest`, `FictitiousBankNameTest` | — | — | 55 + 60 + 25 |
| **Testes** | **228** | **272** | **140** |
| Margem de testes (~25%) | 57 | 68 | 35 |
| **Total** | **~351** | **~455** | **~302** |

Total da feature: 1108, que entra na emenda 1.1 da feature como **`estimate-lines: 1110`** (era 1030). Os três batches ficam abaixo de 500 e a divisão não muda.

O BATCH-01 sobe de ~290 para ~351, por três motivos:
- a reflexão do `DecoyApduService`;
- o controle "ligado" no `HceManifestTest`;
- o cenário da classe na `hceDisabled`.

## Trade-offs & Alternatives Considered

- **`srcDir`** (o que o plano propôs): rejeitado, por ser obsoleto no AGP 9.3.3. `directories.add` faz o mesmo sem aviso.
- **Classe do serviço por referência (`DecoyApduService::class`) no `HceDisabledManifestTest`:** rejeitada. Tirar a pasta compartilhada pararia na compilação dos testes, e a seção Mutation Check do tester só conta uma falha de asserção.
- **Repetir o leitor de meta-data em cada pasta de teste** (cerca de 45 linhas por variante): rejeitado, porque o padrão `testFixtures` do `core-domain` já existe para código de teste comum.
- **Manter "exatamente `{NFC}`" em `src/test` com uma exceção para a `full`:** rejeitado. O teste comum passaria a conhecer as variantes; o conjunto de cada uma fica no teste dela.
- **Documentação só no BATCH-03:** rejeitada. Deixaria o `SKILLS.md` errado entre os merges dos batches.

## Emenda 1.1 — nome do ajudante de teste (BATCH-01)

O ktlint ("o arquivo de uma só classe leva o nome dela") e o detekt (`MatchingDeclarationName`) recusaram `HceServiceMetaData.kt`, cujo único tipo é `AidGroup`. O arquivo passa a se chamar `AidGroup.kt`, com o mesmo conteúdo (`AidGroup` e `aidGroups`). É só o nome: nada muda no comportamento nem na estimativa.

## Emenda 1.2 — documentação fora do contrato (revisão do BATCH-01)

A revisão achou duas mudanças de documentação que o contrato não listava. Ambas foram incorporadas ao contrato, em vez de desfeitas:

- `.agent/glossary.md`: a lista de variantes do app isca ganhou `hceDisabled`; sem isso, ela ficaria desatualizada;
- no runbook, a entrada de solução de problemas do cache do ICU do Robolectric no Windows, vista no planejamento desta spec.

É só documentação: nada muda no comportamento nem na estimativa.

## Emenda 1.3 — detalhe do BATCH-02 (`full`)

O contrato deixava os arquivos da `full` para serem detalhados quando o batch começasse. Releitos o plano, este documento, a spec, o aceite e o ADR-024, nada muda no comportamento nem na estimativa (~455).

- **Tarefas, um commit cada:**
  1. flavor `full` (`.full`, "Teste Tap Guard Completo", fundo vermelho);
  2. `uses-feature android.hardware.telephony` com `required="false"`;
  3. `SYSTEM_ALERT_WINDOW`, `READ_SMS` e `RECEIVE_SMS`, só declaradas;
  4. serviço de HCE pela pasta compartilhada (`full` entra no laço);
  5. `DecoyAccessibilityService`, com o XML e a descrição;
  6. artefato `decoy-full-debug` no CI.

  O `uses-feature` vem antes das permissões de SMS porque, sem ele, o `lintFullDebug` falha (`PermissionImpliesUnsupportedChromeOsHardware`, visto no clone). Assim cada commit passa no lint. A falta do passo de artefato até a tarefa 6 só aparece no job "Regras do projeto", como nos batches anteriores; o CI roda na ponta do PR.
- **Serviço de acessibilidade:** `android:description` próprio, sem `android:label` (o sistema mostra o nome do app). O clone tinha um `android:label`, que fica de fora por decisão do plano.
- **Testes:**
  - `FullManifestTest` (8 cenários), com os nomes de classe como literais, como na `hceDisabled`;
  - `DecoyAccessibilityServiceTest` (6 cenários), com eventos construídos com `AccessibilityEvent(int)`;
  - o caso da tela sem pedido de permissão nem atividade iniciada fica no `DecoyActivityTest` de `src/test` e roda nas quatro variantes.

## Emenda 1.4 — detalhe do BATCH-03 (`lookalike` e `app`)

O contrato deixava os arquivos da `lookalike` e do `app` para serem detalhados quando o batch começasse. Releitos o plano, este documento, a spec, o aceite, o ADR-020, o ADR-023 e o ADR-024, nada muda no comportamento nem na estimativa (~302).

- **Tarefas, um commit cada, na ordem do plano:**
  1. flavor `lookalike` (`.lookalike`, "Banco Tap Guard Teste", fundo vermelho), fora do laço da pasta compartilhada do HCE;
  2. `TestBanks` em `app/src/debug` (o banco fictício) e em `app/src/release` (vazio);
  3. o S9 do `DetectionModule` com `KnownBanks.apps + TestBanks.apps`; o S1 continua só com `KnownBanks.apps`;
  4. detekt do `app` lendo `src/*/kotlin` (`fileTree`), `app/detekt.yml` com a isenção `**/src/test*/**` nas nove regras, e o `check` dependendo do `lintRelease`;
  5. artefato `decoy-lookalike-debug` e o passo "Banco de teste só no APK de debug" no CI.

  O `TestBanks` entra antes do `DetectionModule` para que cada commit compile. A tarefa 4 vem antes dos testes, porque o `TestBanksTest` em `src/testDebug`, com nomes entre crases, só passa no detekt com a isenção.
- **Passo do dex:** fica depois do passo do schema do Room e antes dos passos de APK. Assim, um banco fictício no release barra a publicação dos artefatos. O passo exige que os dois APKs existam, para que um caminho errado não passe como "release sem o banco".
- **Cenário novo no `TestBanksTest`:** o S1 do grafo continua marcando o pacote fictício instalado por um app de clonagem conhecido. O AC-014 já dizia "S1 sem o pacote fictício", mas a test-strategy só tinha o S9. Sem o cenário, a mutação "pôr o `TestBanks` também no S1" não seria pega por asserção (seção Mutation Check do tester).
- **Testes:**
  - `LookalikeManifestTest` (6 cenários), no estilo do `NfcOnlyManifestTest`;
  - `TestBanksTest` (4 cenários), no estilo do `DetectionModuleTest`, com os coletores tirados do grafo;
  - `FictitiousBankNameTest` (1 cenário), JUnit 4 sem Robolectric.

  O rótulo "Banco Tap Guard Teste" e o pacote `…decoy.lookalike` ficam escritos à mão no `LookalikeManifestTest` e no `TestBanksTest`, com um comentário em cada um apontando para o outro.
- **Documentação:** entra o `conventions.md`, que a BR-014 lista e o contrato não tinha. Ele ganha as pastas `src/debug`, `src/release` e `src/testDebug` do `app`.

## Emenda 1.5 — lint de cada variante no `check` e texto do AC-019 (review do BATCH-03)

O review do BATCH-03 deixou duas sugestões, aplicadas por decisão do usuário. Nada muda no comportamento do `app` nem da isca.

- **Sugestão 1: passo "Lint de cada variante no check"** no job "Build e testes", depois do passo do schema do Room e antes do passo do dex.
  - Lê as variantes dos `create("...")` de `productFlavors` do `decoy-app`, com o mesmo `awk` do passo do artefato.
  - Roda `./gradlew :app:check :decoy-app:check --dry-run`.
  - Falha se faltar no grafo o `:app:lintDebug`, o `:app:lintRelease` ou o `:decoy-app:lint<Variante>Debug` de alguma variante.

  Antes, a mutação 6 do BATCH-03 (`lintRelease` fora do `check`) não era pega por nada, e o lint por variante do `decoy-app` (ADR-024) também ficava só com a revisão. O `--dry-run` não executa tarefas: só monta o grafo, que é o que se quer provar.
- **Sugestão 2: AC-019** (aceite 1.2): os testes que usam API do Android são Robolectric com `@Config(sdk = [36])`; os de código sem API do Android, como o `FictitiousBankNameTest`, são JUnit 4 sem Robolectric, como o `conventions.md` já diz.
- **Conferido localmente**, com o passo extraído do `ci.yml` e rodado no Git Bash:
  - controle: sai 0, com as sete tarefas;
  - a mutação 6: sai 1 ("O check nao roda :app:lintRelease");
  - a `lookalike` fora do laço do lint do `decoy-app`: sai 1 ("… :decoy-app:lintLookalikeDebug").
- **Tamanho:** o passo soma 30 linhas ao `ci.yml`, então o BATCH-03 sobe de 343 para 373 linhas adicionadas. Continua abaixo de 500.

## Risks

- **`res.directories.add`:** a pasta compartilhada e a pasta da variante não podem definir o mesmo recurso, porque o AGP recusa recurso duplicado entre conjuntos de mesma prioridade. A descrição do serviço fica só na pasta compartilhada, e o `app_name` só em cada variante.
- **ktlint:** analisa a pasta compartilhada uma vez por variante que a usa (conferido): a mesma violação aparece duas ou três vezes no relatório.
- **Cache do ktlint-gradle** com arquivos apagados (ADR-024): na conferência por mutação, roda-se `clean` entre os casos que tocam o ktlint. Os casos do BATCH-01 rodam só os testes.
- **Mutações que só a compilação pega** (tirar `src/hceService/res` da `hceDisabled` deixa o manifesto apontando para `@xml/decoy_apdu_service`, que não existe): ficam registradas como pegas pelo build, separadas das pegas por asserção.
