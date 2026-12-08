# Architecture Decision Records

> Decisões já tomadas na especificação (`docs/especificacao.md`, 13/11/2026). Ainda não implementadas: status **(planned)**. Alternativas só aparecem quando a especificação as cita.

## ADR-001 — Tudo local, sem backend e sem `INTERNET`
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Context:** o produto pede confiança de um público leigo e lida com dados de cartão.
- **Decision:** o app não tem backend, não pede cadastro, não envia dados e não declara a permissão `INTERNET`. Sem login, telemetria ou anúncios.
- **Consequences:** a ausência de `INTERNET` no manifesto prova que nada sai do aparelho; um teste automatizado falha se ela aparecer. Listas de lojas, carteiras e bancos ficam embutidas no app. Uma lista de ameaças atualizável (evolução futura) exigirá rever o RNF-01.

## ADR-002 — Defesa por perfil estático e educação, não por interceptação
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Context:** o Android não permite a um app observar ou bloquear o uso de NFC por outro app, nem medir se uma leitura está sendo retransmitida.
- **Decision:** detectar por sinais estáticos do app instalado (S1–S9) e ensinar o usuário (F2, F4).
- **Alternatives citadas e excluídas do MVP:** alerta em tempo real pelo app em primeiro plano (exige acesso a uso de apps ou acessibilidade); análise de código de APK, assinaturas de malware ou serviços de reputação; bloqueio/desinstalação automática.
- **Consequences:** risco de falsos negativos (golpe sem HCE nem acessibilidade fica amarelo) e falsos positivos (apps legítimos por APK), mitigados pelas regras de ajuste e pela opção "confiável".

## ADR-003 — Score por soma de pesos com regras de ajuste
- **Date:** 2026-11-13
- **Status:** Aceita (implementada na SPEC-017; detalhes no ADR-022)
- **Context:** é preciso classificar apps de forma explicável e calibrável.
- **Decision:** soma dos pesos dos sinais presentes, limitada a 100, ajustada por quatro regras em ordem (sistema ignorado; confiável sempre verde; loja confiável limitada a 29 salvo S7/S9; vermelho exige S1 + sinal de NFC). Pesos em um único arquivo de configuração.
- **Consequences:** regras documentadas no repositório (RNF-09); cinco exemplos da especificação viram testes unitários. Detalhes em `backlog_rules.md`.

## ADR-004 — Monorepo Gradle de seis módulos com domínio puro
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Context:** a detecção deve virar SDK para bancos sem reescrita, e o score deve ser testável sem Android.
- **Decision:** módulos `core-domain` (Kotlin puro), `core-detection`, `core-nfc`, `core-data`, `app`, `decoy-app`. Nada de lógica de score fora do `core-domain`; nada de API do Android dentro dele; `core-domain` e `core-detection` não dependem do `app`.
- **Consequences:** coletores ficam atrás de interfaces (`AppInventory`, `SignalCollector`, `CardReader`); cobertura de 80% no domínio é viável com JUnit 5 puro.

## ADR-005 — Stack Kotlin + Compose + Hilt
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Decision:** Kotlin; Gradle Kotlin DSL com catálogo de versões; Jetpack Compose, Material 3, Navigation Compose; corrotinas e Flow; Hilt; um ViewModel por tela com estado como fluxo imutável.
- **Consequences:** versões do build e da toolchain fixadas no ADR-011; as das bibliotecas de produção (Compose, Hilt etc.) entram nas specs que as usam.

## ADR-006 — Room para histórico, DataStore para preferências
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Decision:** Room com as tabelas `scan_run`, `app_snapshot`, `user_decision`, `alert_event`; DataStore com `onboardingDone`, `monitoringEnabled`, `scanIntervalHours`, `lastDefaultPaymentComponent`. Retenção: 10 varreduras, 90 dias de alertas.
- **Consequences:** nenhum dado de cartão entra no banco nem nas preferências.

## ADR-007 — Vigia com WorkManager periódico
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Context:** RNF-04 proíbe serviço permanente em primeiro plano; receptor de instalação no manifesto não é confiável desde o Android 8.
- **Decision:** `PeriodicWorkRequest` (padrão 6 h; opções 1, 6, 12, 24) compara com a última varredura gravada. Receptor em tempo de execução só como complemento com o app aberto; varredura também ao abrir o app.
- **Consequences:** a notificação de um app novo chega no próximo ciclo, não na hora; fabricantes podem atrasar a vigia.

## ADR-008 — Dados de cartão só em memória e mascarados no `core-nfc`
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Context:** o teste do cartão não pode virar ferramenta de leitura de cartão nem vazar dados.
- **Decision:** modo leitor só com T6 visível; número mascarado no `core-nfc` (a interface recebe só os 4 últimos dígitos); nada em disco, log ou análise de falhas; tela marcada como segura; nada exportado.
- **Consequences:** teste automatizado procura o número completo sintético em banco, preferências e logs.

## ADR-009 — Testes com app isca próprio, nunca malware real
- **Date:** 2026-11-13
- **Status:** Aceita (implementada: variantes `nfcOnly` e `hce` na SPEC-020; `hceDisabled`, `full` e `lookalike` na SPEC-021, concluída em 2026-12-04; detalhes no ADR-024. teste ponta a ponta na SPEC-022, concluída em 2026-12-06: emuladores das APIs 26, 31, 34 e 37 e o A54 pessoal, com a Etapa 2 concluída)
- **Decision:** `decoy-app` inofensivo, sem `INTERNET`, com variantes `nfcOnly`, `hce`, `full`, `lookalike`, instalado por `adb install`.
- **Consequences:** a Etapa 2 entrega a isca antes da interface; testes ponta a ponta usam emulador no CI e aparelho físico.

## ADR-010 — Permissões mínimas
- **Date:** 2026-11-13
- **Status:** Aceita (planned)
- **Decision:** declarar apenas `QUERY_ALL_PACKAGES`, `NFC` e `POST_NOTIFICATIONS`; recurso NFC com `required=false`.
- **Consequences:** `QUERY_ALL_PACKAGES` exige declaração de app de segurança na Play Store; se recusada, distribuição pelo GitHub (o README deve explicar a contradição de instalar por APK).

## ADR-011 — Identificador do pacote e combinação de versões do build
- **Date:** 2026-11-16
- **Status:** Aceita (implementada na SPEC-001)
- **Context:** a SPEC-001 cria o monorepo Gradle e precisa do identificador do pacote (decisão em aberto na seção 13 da especificação) e de uma combinação de Kotlin, AGP, Gradle e JDK que compile, rode o lint do Android, o ktlint e o detekt.
- **Decision:**
  - Identificador base `io.github.valossa515.tapguard`. applicationId e namespace do `app` = `io.github.valossa515.tapguard`; do `decoy-app` = `io.github.valossa515.tapguard.decoy`. Namespaces das bibliotecas: `io.github.valossa515.tapguard.core.domain`, `.core.detection`, `.core.nfc`, `.core.data`.
  - Kotlin 2.4.21 + AGP 9.3.3 + Gradle 9.7.0 + JDK 21. minSdk 26, targetSdk 36, compileSdk 36. ktlint-gradle 14.2.0 com motor 1.8.0; detekt 1.23.8; JUnit 5.14.4 no `core-domain`, JUnit 4.13.2 nos módulos Android.
  - AGP 9.3.3 fica um patch fora da tabela de compatibilidade do Kotlin 2.4.20–2.4.21 (que vai até 9.3.1). 9.3.2 e 9.3.3 são correções da mesma linha; a 9.3.2 corrige um crash do lint no JDK 17. O teste de compatibilidade da combinação passou em compilação, D8, lint, ktlint e detekt.
  - Nos módulos Android, Kotlin embutido do AGP 9, sem o plugin `org.jetbrains.kotlin.android`.
  - JDK 21 em vez do 25 (fora do plano original): o detekt 1.23.8 roda no processo do Gradle e o compilador Kotlin embutido nele não reconhece o JVM 25 (`IllegalArgumentException: 25`). O JDK 21 é o toolchain de todos os módulos, o JDK do CI e o JDK do daemon do Gradle.
  - `gradle/gradle-daemon-jvm.properties` (`toolchainVersion=21`) escrito à mão (fora do plano original): o `./gradlew updateDaemonJvm` do Gradle 9.7.0 exige um repositório de download de JDK (plugin foojay), que o projeto não quer configurar. Verificado em 2026-11-16 com `JAVA_HOME` no JDK 25: o daemon roda no Temurin 21 e `./gradlew help` passa.
  - Cada módulo declara a própria configuração com o catálogo; sem `build-logic` nem plugins de convenção.
- **Alternatives:** JDK 25 (detekt falha); tirar o detekt da SPEC-001 e adiá-lo para a SPEC-002 (desnecessário com o JDK 21); gerar o arquivo do daemon com `updateDaemonJvm` + foojay (rejeitado: baixaria JDKs da internet durante o build).
- **Consequences:** quem contribui precisa de um JDK 21 instalado, mesmo usando outro JDK no dia a dia (documentado no `CONTRIBUTING.md`). Trocar o JDK ou subir o detekt exige rever este ADR. O identificador sai da lista de decisões pendentes.
- **Emenda SPEC-020 (2026-12-01):** `io.github.valossa515.tapguard.decoy` continua o applicationId base e o namespace do `decoy-app`, mas nenhum APK é instalado com ele: cada variante da isca acrescenta `applicationIdSuffix` (`.nfconly`, `.hce`), para ficarem instaladas juntas (ADR-024).

## ADR-012 — CI: cobertura do domínio, validação do wrapper e APK de debug
- **Date:** 2026-11-16
- **Status:** Aceita (implementada na SPEC-002)
- **Context:** a Etapa 0 pede um CI que compile, teste e publique o APK de debug. A SPEC-001 já deixou o `./gradlew build` (ktlint, detekt, lint e testes) no job "Build e testes", e a ruleset da `main` exige os checks "Regras do projeto" e "Build e testes". Faltavam a cobertura de 80% no domínio (RNF-08), a validação do `gradle-wrapper.jar` e o artefato. O `core-domain` ainda não tem código de produção.
- **Decision:**
  - Kover 0.9.11 só no `core-domain`, com regra de no mínimo 80% de cobertura de linhas, **ligada desde já**. Num projeto descartável (Gradle 9.7.0, Kotlin 2.4.21, JDK 21), o `koverVerify` passou sem erro com zero classes (0/0, "No sources") e com só uma interface; passou com uma classe 100% coberta; falhou com 20% e com uma `data class` sem teste. Numa cópia do repositório, `./gradlew build` passou com o Kover e falhou com uma classe sem teste. A regra passa corretamente sem código e começa a valer sozinha na primeira classe com código executável.
  - `gradle/actions/wrapper-validation` v6.4.1 no job "Build e testes", antes de qualquer execução do `gradlew`. A v6 tornou proprietário o componente de cache (`gradle-actions-caching`, Termos de Uso da Gradle); a `wrapper-validation` não o usa.
  - `actions/upload-artifact` v7.0.2 publica só o APK de debug do `app` (artefato `app-debug`), depois de um build verde, falhando se o arquivo não existir.
  - Actions novas referenciadas pelo SHA do commit da versão, com a versão em comentário: `gradle/actions` `8da46b539cd8fe6ab27ca75128919a18d757604c` (v6.4.1), `actions/upload-artifact` `cf430e030ddbb5b0abf93d22962f4752f3646cd9` (v7.0.2). SHAs conferidos na página de releases, na API do GitHub e no `git ls-remote`.
  - Passos novos dentro dos jobs existentes, que já são checks obrigatórios; sem job novo e sem mudança na ruleset.
- **Alternatives:** configurar o Kover agora e ligar os 80% só na SPEC-010 (rejeitada: dois PRs e risco de modelos entrarem sem teste); criar código de produção só para ter o que medir (rejeitada); Kover em todos os módulos (rejeitada: sem meta de cobertura neles e bug aberto `Kotlin/kotlinx-kover#815` com AGP 9); `gradle/actions` v5.0.2, só MIT (rejeitada: sem manutenção); validação do wrapper num job separado (rejeitada: rodaria em paralelo com o build, que já executaria o JAR, e não seria check obrigatório); publicar também o APK do `decoy-app` e o relatório de cobertura (adiado até haver uso).
- **Consequences:** enquanto o `core-domain` não tiver código, a regra passa sem medir; uma configuração quebrada também mostraria "No sources", por isso a verificação negativa (classe temporária sem teste derruba o build) faz parte da conferência da spec. A SPEC-010 já nasce sob a regra: os modelos (`data class`) precisam de testes. O Kover 0.9.11 tem problema conhecido com o configuration cache do Gradle, que o projeto não liga; ligar exige rever. `actions/checkout` e `actions/setup-java` continuam em `@v4` por tag.
- **Emenda SPEC-020 (2026-12-01):** o APK do `decoy-app` deixou de estar adiado: o CI publica um artefato por variante da isca (`decoy-<variante>-debug`) e confere que cada variante tem o seu passo (ADR-024).

## ADR-013 — compileSdk separado do targetSdk
- **Date:** 2026-11-17
- **Status:** Aceita (implementada na SPEC-003)
- **Context:** o ADR-011 fixou targetSdk e compileSdk em 36. Na SPEC-003, o Compose 1.12 (BOM 2026.09.00), o `navigation-compose` 2.10.2 e o `lifecycle-*-compose` 2.11.0 passaram a exigir compileSdk ≥ 37: com 36, o `:app:checkDebugAarMetadata` recusa 12 artefatos. O targetSdk segue a exigência da Play Store, que hoje é 36.
- **Decision:** **compileSdk 37**, **targetSdk 36**, minSdk 26, para todos os módulos Android (catálogo único). Plataforma `platforms;android-37.0`, conferida como estável no catálogo oficial do SDK (`repository2-3.xml`: canal stable, número sem codinome); as prévias `37.2-beta*` foram descartadas. Nesta máquina, o AGP a instalou no primeiro build (sem `sdkmanager`); no CI, o runner a baixa da mesma forma.
- **Alternatives:** manter compileSdk 36 e voltar Compose BOM, Navigation e Lifecycle para versões mais antigas (rejeitada: versões já conferidas e testadas; compileSdk não muda o comportamento em execução); subir também o targetSdk para 37 (rejeitada: o targetSdk segue a Play Store e muda o comportamento em execução).
- **Consequences:** compileSdk e targetSdk deixam de andar juntos. O compileSdk sobe quando uma biblioteca exigir; o targetSdk sobe quando a Play Store exigir, com teste das mudanças de comportamento. Quem contribui precisa da plataforma 37 no SDK. O ADR-011 continua válido em todo o resto.

## ADR-014 — Base de persistência: Room 2 por KSP, colunas da especificação, backup desligado e regra de schema
- **Date:** 2026-11-17
- **Status:** Aceita (implementada na SPEC-004)
- **Context:** a SPEC-004 cria o banco (seção 9), as preferências e o Hilt. É a primeira spec com KSP, Room e DataStore. O app guarda histórico de apps e decisões e não pode deixar nada sair do aparelho (RNF-01).
- **Decision:**
  - **Room 2.8.5** (`androidx.room`), não o Room 3 (`androidx.room3`). Room e Hilt **só por KSP** 2.3.14; o kapt é incompatível com o Kotlin embutido do AGP 9. Hilt 2.60.1, DataStore 1.3.0. Combinação verificada num projeto descartável com Kotlin 2.4.21, AGP 9.3.3, Gradle 9.7.0 e JDK 21.
  - **Colunas com os nomes da especificação** (camelCase), `id` `Long` autoincremento, datas em milissegundos, enums como texto, `level` `GREEN`/`YELLOW`/`RED`. Diverge da skill de banco (`snake_case`, UUID, `created_at`/`updated_at`). `app_snapshot` com chave `scanId` + `packageName` e FK para `scan_run` com exclusão em cascata.
  - **Backup desligado:** `allowBackup="false"`. A documentação de Auto Backup diz que, com targetSdk 31+, em aparelhos de alguns fabricantes isso não desliga a transferência direta entre aparelhos. Por isso entram também `dataExtractionRules` e `fullBackupContent`, excluindo os nove domínios. O `MergedManifestTest` confere a flag e os dois arquivos; um passo do CI confere a ligação no manifesto.
  - **Regra de schema:** até a primeira versão pública, o schema da versão 1 pode mudar, com o `1.json` commitado junto, sem `Migration`, porque não há banco instalado em aparelho de usuário. A partir da primeira versão pública, o schema de uma versão publicada fica congelado: mudança exige subir a versão, uma `Migration` e um teste de migração, e o CI deve barrar alteração em `N.json` já existente na `main` (passo da SPEC-073). O build regera o schema a cada compilação, então o teste de migração sozinho não detecta entidade alterada; desde já, o passo "Schema do Room commitado" do CI falha se o build regerar `core-data/schemas` com diferença do commitado.
  - Banco `tapguard.db`; DataStore `settings`.
- **Alternatives:** Room 3 (rejeitada pelo usuário; skill e convenções seguem o Room 2); kapt (incompatível com o AGP 9); colunas em `snake_case` (rejeitada: os nomes da especificação são o vocabulário do projeto); só `allowBackup="false"` (insuficiente no Android 12+); `MigrationTestHelper` clássico (falha no Robolectric); teste instrumentado da migração (exigiria emulador no CI).
- **Consequences:** a SPEC-018 pode ajustar a versão 1 (índices, colunas) enquanto não houver versão pública, sempre com o schema commitado. A SPEC-073 acrescenta a trava dos schemas publicados. Testes que gravam com DataStore real mais de uma vez são ignorados no Windows e verificados pelo CI.

## ADR-015 — Modelos do domínio: imutabilidade, cartão barrado pelo tipo, máscara no domínio
- **Date:** 2026-11-18
- **Status:** Aceita (implementada na SPEC-010)
- **Context:** a SPEC-010 cria os modelos e as interfaces da seção 7 no `core-domain`, que vai virar SDK para bancos. A issue pede modelos imutáveis; a seção 7 cita `NfcTagHandle` e `CardReadResult` sem definir a forma; o número completo do cartão nunca pode sair do `core-nfc` (RNF-02, ADR-008); a máscara de `app_snapshot.signals` tem ordem fixa (S1 no bit 0 até S9 no bit 8); a forma do `ScoringContext` estava em aberto desde o bootstrap.
- **Decision:**
  - **Imutabilidade, inclusive das coleções:** data classes só com `val`, verificado pelo detekt (`DataClassShouldBeImmutable` em `core-domain/detekt.yml`). Modelo com coleção tem construtor privado, `copy()` privado (`@ConsistentCopyVisibility`) e uma fábrica `companion operator fun invoke` com o mesmo nome, que copia para `Collections.unmodifiableSet/List`. A coleção exposta recusa alteração mesmo por cast. Verificado no Kotlin 2.4.21: de fora, a chamada resolve para a fábrica; dentro, para o construtor (bytecode); `copy()` de fora não compila; sem aviso do compilador.
  - **Exceção de alcance fechado ao `@Suppress`:** a fábrica do `InstalledApp` tem 8 parâmetros, e o detekt (`LongParameterList`, limite 6 em função) a recusa, embora isente o construtor da data class (`ignoreDataClasses`). `@Suppress("LongParameterList")` é permitido **apenas** em fábricas que espelham exatamente o construtor de uma data class. Fora disso, a regra de não usar `@Suppress` continua valendo.
  - **`NfcTagHandle` opaco:** interface sem membros. O `core-nfc` embrulha a `Tag` do Android na própria implementação e a desembrulha no `CardReader`. O domínio não conhece a `Tag` nem comandos ao cartão.
  - **Número do cartão barrado pelo tipo:** `CardReadResult.Success(applicationLabel, lastFourDigits: LastFourDigits, expiry: YearMonth)`, sem outro campo numérico. `LastFourDigits` é uma value class que só aceita quatro dígitos ASCII, com mensagem de erro que não repete o valor. O `toString()` do `Success` e do `LastFourDigits` não mostra nenhum valor (nem o nome da aplicação). Resultados: `Success`, `UnsupportedCard`, `ReadInterrupted`.
  - **Máscara no domínio:** `Signal.bit` explícito e as funções `toBitMask()`/`signalsFromBitMask()` no `core-domain`; máscara inválida lança `IllegalArgumentException`. O `core-data` só as chama (SPEC-018).
  - **`ScoringContext` = `trustedPackages`:** pesos são configuração da implementação do motor; a regra 3 sai da ausência de S1.
  - **Regra 1 no inventário:** o `AppInventory` não devolve apps do sistema, e o `InstalledApp` não tem campo para isso. O teste da regra 1 fica na SPEC-011, e o critério "100% das regras de ajuste" da SPEC-017 cobre as regras 2 a 4.
  - **`ScanReport`** recusa `finishedAt` anterior a `startedAt`.
- **Alternatives:** canal de comandos ao cartão (`transceive`) no domínio (rejeitado: anteciparia a SPEC-041 e passaria a resposta com o número completo por um contrato do domínio); `kotlinx-collections-immutable` (rejeitado: dependência anterior à 1.0 num módulo que vai virar SDK); só tipos de leitura por convenção (não impede alteração pela origem nem por cast); máscara num conversor do `core-data`; `ordinal` como bit (reordenar mudaria valores gravados); `isSystemApp` no `InstalledApp`; `NfcUnavailable`/`NfcDisabled` no `CardReadResult` (não acontecem em `read(tag)`); subir o `functionThreshold` da `LongParameterList` no módulo (afrouxaria a regra para todo o domínio); agrupar campos do `InstalledApp` em subtipos (inventaria tipos fora da especificação).
- **Consequences:** a SPEC-011 testa a regra 1 e a SPEC-017 cobre as regras 2 a 4. A SPEC-018 converte `Instant` e a máscara para as colunas. A SPEC-041 decide o resultado para um `NfcTagHandle` de outra origem e para cartão sem validade ou sem nome. Renomear `RiskLevel` ou `ScanTrigger` muda valores gravados (ADR-014). Fixtures de teste não espelham construtores longos: expõem só os parâmetros usados.

## ADR-016 — Inventário de apps: permissão fora da biblioteca, regra 1 e supressões
- **Date:** 2026-11-18
- **Status:** Aceita (implementada na SPEC-011)
- **Context:** a SPEC-011 implementa o `AppInventory` no `core-detection`, que vai virar SDK para bancos. Para ver todos os pacotes a partir da API 30, o app precisa de `QUERY_ALL_PACKAGES`, que é restrita na Play Store. A regra 1 da seção 5 (apps do sistema ignorados) ficou com o inventário (ADR-015). As APIs do `PackageManager` mudam entre a API 26 e a 36: o código de versão longo vem na 28, a origem da instalação na 30 e o `PackageInfoFlags` na 33. O compileSdk 37 marca como depreciados o `versionCode` e o `getInstallerPackageName`, e o lint recusa `QUERY_ALL_PACKAGES` com erro.
- **Decision:**
  - **`QUERY_ALL_PACKAGES` só no manifesto do `app`**, com `tools:ignore="QueryAllPackagesPermission"` e comentário. A biblioteca não declara permissão nenhuma: uma permissão no manifesto dela seria herdada por todo app que usasse o SDK. Quem usa a biblioteca declara a permissão (README do módulo). O `MergedManifestTest` exige a permissão no `app`, e o `LibraryManifestTest` falha se o manifesto mesclado da biblioteca declarar qualquer permissão além de `REORDER_TASKS`, que vem do `androidx.test:core` e só existe em teste.
  - **Regra 1:** fica fora o app com `FLAG_SYSTEM` **ou** `FLAG_UPDATED_SYSTEM_APP`. Um app pré-instalado atualizado mantém `FLAG_SYSTEM`, e a atualização precisa da mesma assinatura do original. Há um teste para cada caso.
  - **Próprio app fora:** o pacote de quem consulta (`context.packageName`) não é devolvido, também no SDK (o app do banco não avalia a si mesmo). RF-101 atualizado em `docs/especificacao.md`.
  - **Busca em duas etapas:** uma lista leve com flags 0, onde rodam os filtros. Depois, para cada app de usuário, `GET_PERMISSIONS | GET_SERVICES | MATCH_DISABLED_COMPONENTS` e o instalador. Cada chamada carrega um só app, e os dados dos apps do sistema nunca são pedidos. Serviços desligados entram em `services`, e app inteiro desligado aparece. `ensureActive()` a cada app. App desinstalado no meio (`NameNotFoundException`) é pulado; outros erros do sistema são propagados.
  - **Instalador no inventário:** `getInstallSourceInfo().installingPackageName` a partir da API 30 e `getInstallerPackageName` abaixo. A SPEC-012 só compara com a lista de lojas (comentário na issue #8).
  - **Exceção de alcance fechado ao `@Suppress`, ao lado da `LongParameterList` (ADR-015):** `@Suppress("DEPRECATION")` só no ramo antigo de um teste de `SDK_INT` cujo outro ramo usa a API nova. No código de produção, só no `PackageManagerVersionCompat.kt` (funções `internal`, único arquivo com ramos por versão); em teste, só na fixture que grava o `versionCode` para a API 26.
  - **Supressões de lint no próprio elemento, com comentário, sem `lint.xml`:** `tools:ignore="QueryAllPackagesPermission"` no `app` e `@SuppressLint("QueryPermissionsNeeded")` em `installedPackagesCompat`.
  - **`api` para tipos da API pública:** o `core-detection` expõe `api(project(":core-domain"))` e `api(kotlinx-coroutines-core)`, porque `AppInventory`, `InstalledApp` e `CoroutineDispatcher` aparecem na API pública dele. Regra geral para módulos de biblioteca: dependência cujo tipo aparece na API pública é `api`; o resto é `implementation`.
  - **API pública mínima:** só o `PackageManagerAppInventory(context, ioDispatcher)`, que guarda o `PackageManager` e o nome do pacote, não o `Context`. Hilt na SPEC-018.
- **Alternatives:**
  - permissão no manifesto da biblioteca (rejeitada: herdada pelos bancos);
  - uma chamada com permissões e serviços de todos os pacotes (rejeitada: dados do sistema descartados e resposta maior);
  - só `FLAG_SYSTEM` (rejeitada: a intenção fica implícita);
  - `androidx.core` (`PackageInfoCompat`) (rejeitada: mais uma dependência no SDK, que resolveria só o `versionCode`);
  - aceitar os avisos de depreciação (rejeitada: regra de "sem aviso novo");
  - `lint.xml` por módulo (rejeitada: supressão longe do motivo);
  - ponto de troca `internal` só para teste (rejeitada: os ganchos do Robolectric falham em vez de passar se o mecanismo mudar).
- **Consequences:**
  - O CI baixa as imagens do Robolectric das APIs 26, 28, 30, 33 e 36.
  - Os testes de cancelamento e de desinstalação no meio dependem de o Robolectric copiar o `PackageInfo` (Parcel); se isso mudar, eles falham.
  - A visibilidade de pacotes, o limite de transferência e o desempenho em aparelho ficam para o teste ponta a ponta e para a SPEC-018.
- **Open:** `explicitApi()` no `core-detection` quando o SDK for publicado, para que todo símbolo público seja declarado de propósito.
- **Resultado em aparelho (SPEC-022, 2026-12-06):**
  - **Visibilidade e Binder:** no A54 (Android 17, 557 pacotes), a varredura terminou com 109 apps, sem `TransactionTooLargeException` (C-13).
  - **App desligado:** um app desligado por `pm disable-user` continua na lista leve (flags 0), com os sinais (C-05).
  - **Sem `QUERY_ALL_PACKAGES`,** as iscas somem do inventário (mutação 6 do BATCH-01).

## ADR-017 — Sinal S1: coletor no `core-detection`, lojas confiáveis e limitações
- **Date:** 2026-11-18
- **Status:** Aceita (SPEC-012; emenda SPEC-019 implementada em 2026-11-26). A emenda incorpora a forma (B) aprovada na SPEC-017, sem nova regra no motor.
- **Context:** a SPEC-012 entrega o coletor do S1 (instalado fora de uma loja confiável). O `AppInventory` já lê o instalador nos dois caminhos de API (ADR-016, comentário na issue #8), então o coletor só compara `InstalledApp.installerPackageName` com uma lista e não usa API do Android. A §5 citava cinco lojas sem pacote. Desde 30/09/2026, o Google exige verificação de desenvolvedores no Brasil para instalações de sete lojas participantes ([Android Developers Blog, jun/2026](https://android-developers.googleblog.com/2026/06/android-developer-verification.html)). O `core-detection` vai virar SDK para bancos.
- **Decision:**
  - **Coletor no `core-detection`** (`InstallSourceCollector`, pacote `core.detection.signal`), mesmo sem API do Android. A §7 põe os coletores no `core-detection` e só as interfaces no `core-domain`. A regra "nada de lógica de score fora do `core-domain`" vale para o score: o coletor só detecta. Para o SDK não muda nada, porque o `core-detection` expõe o `core-domain` como `api`. Todos os coletores ficam juntos com o `ScanDevice`. Custo aceito: o coletor fica fora do Kover. Os testes são JUnit 4 sem Robolectric.
  - **S1 — emenda SPEC-019:** Sem S1 quando o instalador está nas lojas OU (pacote está nos bancos E instalador está nos clonadores). Instalador nulo e todos os demais casos geram S1. Comparação exata e sensível a maiúsculas e minúsculas. O coletor continua sem API do Android.
  - **Lista `TrustedStores.packageNames`**, com 11 pacotes e a fonte de cada um num comentário:
    - as sete lojas da verificação do Google: Google Play `com.android.vending`, Galaxy Store `com.sec.android.app.samsungapps`, Xiaomi GetApps `com.xiaomi.mipicks`, OPPO App Market `com.heytap.market`, vivo V-Appstore `com.vivo.appstore`, HONOR App Market `com.hihonor.appmarket` e Palm Store `com.transsnet.store`;
    - as variantes `com.xiaomi.market` e `com.oppo.market`: sem elas, celulares Xiaomi e realme teriam falso positivo;
    - Huawei AppGallery `com.huawei.appmarket`, que está na §5;
    - Amazon Appstore `com.amazon.venezia`: está na §5 e fechou em celulares Android comuns em 20/08/2025, mas segue nos aparelhos Fire. Os apps instalados antes ainda mostram esse instalador, e tirar a loja daria S1 a eles.
    - Os pacotes vêm de fontes de terceiros: [Talsec](https://docs.talsec.app/appsec-articles/glossary/sideloading/installation-sources-cookbook), APKMirror, [bayton](https://sysapps.bayton.org) e Stack Overflow. Não há documento oficial dos fabricantes.
  - **Ficam fora:**
    - os instaladores de pacote do sistema (`com.google.android.packageinstaller`, `com.android.packageinstaller` e os de fabricante, como `com.miui.packageinstaller`) e `com.android.shell`, porque são o que aparece num APK instalado à mão ou por adb;
    - F-Droid (`org.fdroid.fdroid`): o cliente aceita repositórios de terceiros, que não seguem as regras do repositório oficial;
    - Aurora Store (`com.aurora.store`): cliente não oficial da Play, que aparece como instaladora de tudo o que baixa;
    - apps de clonagem (Smart Switch, Mi Mover, Clone Phone), que copiam também um APK de golpe;
    - `com.motorola.installer`: tem `INSTALL_PACKAGES`, mas a função não está descrita. Não foi achada loja própria da Motorola no Brasil.
  - **Risco de app ruim em loja confiável:** vem do limite da regra 3 (score até 29 sem S7 ou S9), que não é desta spec. Exemplo: o app pirata MovieBox passou de 300 milhões de downloads na Palm Store.
  - **Extensão pelo SDK — emenda SPEC-019:** `InstallSourceCollector(trustedInstallers, knownBankPackages, knownCloneApps)`, três `Set<String>` obrigatórios, sem padrão ou overload antigo, copiados separadamente com `Collections.unmodifiableSet(LinkedHashSet(...))`. Listas públicas imutáveis inclusive por cast; consumidores ampliam/reduzem conjuntos com `+`/`-`. Bancos vazios ou clonadores vazios desligam somente a exceção; lojas vazias ainda permitem banco com clonador; todos vazios geram S1 para qualquer app. A SPEC-018 monta os três conjuntos no Hilt do `app`: `TrustedStores.packageNames`, `KnownBanks.apps.map { it.packageName }.toSet()` e `KnownCloneApps.packageNames`. O mapeamento deduplica as 29 entradas em 26 pacotes; a cópia defensiva continua sendo feita pelo coletor.
  - **Lista num arquivo próprio** (`object` público no `core.detection.signal`). As listas da SPEC-015 (carteiras e bancos) seguem a mesma forma ([comentário na #11](https://github.com/Valossa515/tap-guard/issues/11#issuecomment-6989480523)).
  - **Fixtures do domínio em `core-domain/src/testFixtures`** (`java-test-fixtures`), usadas pelo `core-detection` com `testImplementation(testFixtures(project(":core-domain")))`. Duas correções no build, verificadas num projeto descartável:
    - a tarefa `detekt` não analisava `src/testFixtures` e passa a analisar (`source.from`);
    - o Kover contava as fixtures na cobertura e passa a excluir o source set (`excludedSourceSets`).
- **Limitações conhecidas do S1:**
  - **Instalador falsificado com shell ou root:**
    - um app comum não consegue se passar por uma loja: `setInstallerPackageName` lança `SecurityException` se o novo instalador não tiver o certificado de quem chama, ou se o atual for de outro certificado (documentação do SDK);
    - com shell, isso é possível: `pm install -i com.android.vending` via adb, ou apps que usam o Shizuku (depuração sem fio), como o Universal Installer, com a opção "Set Install Source";
    - com root, um módulo como o AlterInstaller edita o registro de pacotes;
    - exige que a vítima ligue a depuração ou tenha root. Não foi achado relato de golpe de NFC que use isso.
  - **Nome de pacote emprestado** (dedução, sem fonte): o nome de pacote é único por aparelho, não no mundo. Num aparelho sem uma das lojas (por exemplo, `com.huawei.appmarket` num Samsung), um app comum pode usar o pacote dela e instalar outros apps, que aparecem como instalados por loja confiável. Análise:
    - o app que instala o golpe foi instalado à mão e recebe S1;
    - se ele se desinstalar, o instalador do golpe vira nulo e também gera S1;
    - a brecha é o tempo em que o app instalador continua no aparelho.
    - Defesa planejada na issue #57 (pós-MVP): confiar no instalador só se ele for app do sistema, com exceção a decidir para a Amazon Appstore, e `getInitiatingPackageName` (API 30+), que não muda com `setInstallerPackageName`, como segunda defesa.
  - **Apps de clonagem — emenda SPEC-019:** o falso positivo S1 + S2 + S3 = 65 é tratado no coletor pela forma estreita (B), não no score. `KnownCloneApps.packageNames` contém sete pacotes: Samsung Smart Switch (`com.sec.android.easyMover`), Xiaomi Mi Mover (`com.miui.huanji`), OPPO Clone Phone (`com.coloros.backuprestore`), OnePlus Clone Phone (`com.oneplus.backuprestore`), Huawei Phone Clone (`com.hicloud.android.clone`), HONOR Device Clone (`com.hihonor.android.clone`) e vivo EasyShare (`com.vivo.easyshare`). ShareMe (`com.xiaomi.midrop`), SHAREit (`com.lenovo.anyshare.gps`), SHAREit Lite (`shareit.lite`) e MIUI Backup (`com.miui.backup`) ficam fora. Formato público e imutável do ADR-020; cada entrada tem comentário com nome e fonte. Fontes aprovadas no plano da SPEC-017 (2026-11-25): [Talsec, Cloners & Movers](https://docs.talsec.app/appsec-articles/glossary/sideloading/installation-sources-cookbook), páginas da Play por pacote e [APKMirror para Huawei Phone Clone](https://apkmirror.com/apk/huawei-internet-services/phone-clone/). O pacote de banco emprestado transferido do aparelho antigo e o instalador com pacote de clonador emprestado continuam sendo limitações; defesas nas #57/#65. Não há capacidade nova frente à brecha já registrada de loja com pacote emprestado. Atribuição real do instalador fica para a SPEC-022 (#17). Sem S1, o motor mantém teto 29 salvo S7/S9 e teto 59 pela regra 4; não há verde incondicional.
  - **Instalação à mão a partir da API 30:** não foi confirmado se o instalador registrado é o do sistema ou o app que abriu o APK (navegador, WhatsApp). Nos dois casos fica fora da lista e gera S1.
- **Alternatives:**
  - coletor no `core-domain` (rejeitada: os coletores ficariam em dois módulos, contra a §7);
  - valor padrão no construtor (rejeitada: um esquecimento passaria calado);
  - lista num recurso JSON (rejeitada: ler recurso Android exige `Context`, e o arquivo Kotlin compila);
  - tornar `unmodifiableCopy()` público (rejeitada: mudaria a API do `core-domain` por uma linha);
  - F-Droid, Aurora Store e apps de clonagem na lista (rejeitadas pelos motivos acima);
  - `detektTestFixtures` no `check` (rejeitada: experimental e com outra configuração).
- **Consequences:**
  - a §5 da especificação, o glossário e o `backlog_rules.md` passam a listar os pacotes;
  - os testes do coletor parametrizam sobre uma lista escrita à mão, para que uma mudança na lista de produção derrube um teste;
  - fora de `src/test`, a regra `MagicNumber` do detekt vale no `testFixtures`.
- **Resultado em aparelho (SPEC-022, 2026-12-06):** o `adb install` grava o instalador como `null` (não `com.android.shell`) e dá S1:
  - nas APIs 26, 31 e 34 (CI), na 37 (emulador) e no A54 (C-11);
  - o Gradle grava o mesmo;
  - `adb install -i com.android.vending` tira o S1 (mutação 3b do BATCH-01);
  - no A54, 5 de 5 bancos e carteiras instalados pela loja ficaram verdes (C-21).

## ADR-018 — Sinais S2 e S3: permissão de NFC, descoberta do HCE e critério mais largo
- **Date:** 2026-11-19
- **Status:** Aceita (implementada na SPEC-013)
- **Context:**
  - A SPEC-013 entrega os sinais S2 (declara a permissão de NFC) e S3 (declara serviço de emulação de cartão, HCE).
  - `InstalledApp.services` só guardava nomes de classe, e pelo nome não dá para saber se um serviço é de HCE.
  - O sistema NFC acha os serviços em [`RegisteredServicesCache.getInstalledServices`](https://android.googlesource.com/platform/packages/modules/Nfc/+/refs/heads/main/NfcNci/src/com/android/nfc/cardemulation/RegisteredServicesCache.java) (AOSP, main):
    - duas consultas `queryIntentServicesAsUser`, com `HostApduService.SERVICE_INTERFACE` e `OffHostApduService.SERVICE_INTERFACE`, com `GET_META_DATA` e sem `MATCH_DISABLED_COMPONENTS`;
    - pula o serviço não exportado, o de pacote sem a permissão `NFC`, o que não exige `BIND_NFC_SERVICE` e o de meta-data ausente ou inválido.
  - `BIND_NFC_SERVICE` também é exigida por `OffHostApduService` e `HostNfcFService` ([HostNfcFService](https://developer.android.com/reference/android/nfc/cardemulation/HostNfcFService)).
- **Decision:**
  - **S2 só com `android.permission.NFC`** em `requestedPermissions`, com comparação exata. É permissão normal, concedida na instalação, e é a que o modo leitor do golpe exige ([Manifest.permission](https://developer.android.com/reference/android/Manifest.permission)). Não contam:
    - `NFC_TRANSACTION_EVENT` (API 28) e `NFC_PREFERRED_PAYMENT_INFO` (API 30), que não leem nem emulam cartão sem a `NFC`;
    - `BIND_NFC_SERVICE`, de nível signature: o app a usa para proteger o serviço, não a pede.
  - **S3 pela mesma descoberta do sistema:** o inventário faz uma consulta `queryIntentServices(Intent(HostApduService.SERVICE_INTERFACE), MATCH_DISABLED_COMPONENTS)` por varredura, depois da lista leve. Fica com os serviços cuja `ServiceInfo.permission` é `BIND_NFC_SERVICE` e os agrupa por pacote em `InstalledApp.cardEmulationServices`. Pacotes fora da lista leve (sistema, o próprio app) são ignorados.
  - **Off-host e NFC-F não contam:** no off-host os comandos vão para o chip seguro e não passam pelo app ([OffHostApduService](https://developer.android.com/reference/android/nfc/cardemulation/OffHostApduService)). NFC-F (FeliCa) não é o padrão dos cartões EMV no Brasil.
  - **Critério mais largo que o do sistema, de propósito:** não exige serviço exportado, meta-data nem a permissão `NFC` no pacote. Um falso positivo raro (serviço declarado com o filtro e a permissão, mas que o sistema ignoraria) é melhor que deixar de avisar. Por isso o S3 não depende do S2.
  - **Desligados contam:** componente desligado no manifesto, desligado em tempo de execução e app inteiro desligado. O app pode ligar o serviço depois com `setComponentEnabledSetting`. Segue o inventário da SPEC-011, que já inclui serviços e apps desligados.
  - **Dois coletores, um por sinal:** `NfcPermissionCollector` e `CardEmulationServiceCollector`, públicos, `class` sem parâmetros, no `core.detection.signal`, sem API do Android ([comentário na #9](https://github.com/Valossa515/tap-guard/issues/9#issuecomment-7027958269)). Cada um devolve o seu sinal ou nada, como o do S1. Os dois leem partes diferentes do `InstalledApp`, e o SDK pode usar só um. As constantes do Android que eles comparam ficam como literais, sem `import android.*`.
  - **Campo `InstalledApp.cardEmulationServices: Set<String>`**, obrigatório, depois de `services`, copiado com `unmodifiableCopy()`. O nome é o do `Signal.CARD_EMULATION_SERVICE`; `hostApduServices` levaria uma classe do Android para o `core-domain`. Não é validado como parte de `services`: os dois vêm de chamadas diferentes. A SPEC-016 (S7) pode reaproveitá-lo para montar o `ComponentName` de cada serviço.
  - **Segunda supressão de lint:** `@SuppressLint("QueryPermissionsNeeded")` em `queryIntentServicesCompat`, com comentário, ao lado da de `installedPackagesCompat` (ADR-016). O lint acusa os dois ramos (`ResolveInfoFlags` na API 33+).
  - **Banco:** sem mudança. `app_snapshot` não guarda serviços; S2 e S3 vão nos bits 1 e 2 de `signals` pela SPEC-018. O `1.json` não muda.
- **Alternatives:**
  - `ServiceInfo.permission` do `getPackageInfo` que já existia (rejeitada: conta off-host e NFC-F e não confere o filtro de intent, que é como o sistema acha o serviço);
  - permissão mais a chave do meta-data com `GET_META_DATA` (rejeitada: não confere o filtro e carrega o meta-data de todos os serviços de cada app);
  - a mesma consulta por app com `setPackage` (rejeitada: N chamadas em vez de uma);
  - `services` como pares nome e permissão (rejeitada: o filtro de intent não vem no `ServiceInfo`, e o coletor repetiria a regra do inventário);
  - exigir exportação, meta-data e `NFC`, como o sistema (rejeitada pelo usuário: deixaria de avisar sobre serviços mal declarados);
  - um coletor para os dois sinais (rejeitada pelo usuário: motivos acima);
  - lista pública das permissões que não contam (rejeitada: o SDK não tem o que ampliar ali).
- **Consequences:**
  - O inventário faz uma chamada a mais por varredura, não por app. Para o SDK, a visibilidade segue a regra da lista (ADR-016); sem `QUERY_ALL_PACKAGES`, o README pede o `<queries>` com a ação de HCE.
  - **Testes no Robolectric 4.18:** um serviço que precisa aparecer no `queryIntentServices` entra com `addOrUpdateService` e `addIntentFilterForService`. Posto no `PackageInfo` do `installPackage`, ele não entra na resolução de intents: no bytecode do `ShadowPackageManager`, `addComponent` só cria a entrada de filtros para componente novo. Cada teste de HCE espera pelo menos um serviço encontrado, então uma mudança na biblioteca derruba os testes em vez de passar por engano.
- **Limitações e riscos:**
  - `MATCH_DISABLED_COMPONENTS` na consulta: o Robolectric o respeita, mas a documentação só o descreve para `PackageInfo` e `ComponentInfo`. Conferir na SPEC-022 com um serviço de HCE desligado no app isca.
  - Um app instalado entre a lista leve e a consulta fica sem S3 nessa varredura; a seguinte corrige.
  - Um serviço com o filtro e a permissão, mas não exportado ou sem meta-data, gera S3 sem funcionar como HCE (falso positivo aceito).
- **Resultado em aparelho (SPEC-022, 2026-12-06):** o `MATCH_DISABLED_COMPONENTS` vale no `queryIntentServices` do Android real. Têm S3 no CI (26, 31 e 34), no emulador da 37 e no A54:
  - o serviço desligado no manifesto (`hceDisabled`);
  - o serviço desligado em tempo de execução (caso 2);
  - o app inteiro desligado por `pm disable-user` (caso 3).

  Sem o flag, os três perdem o S3 (mutações 5 do BATCH-01 e 11 do BATCH-02). O emulador sem `FEATURE_NFC_HOST_CARD_EMULATION` também acha o serviço. O shell não muda o estado de componente de app que não é `testOnly`; por isso o caso 2 usa a permissão do shell adotada.

## ADR-019 — Sinais S4, S5, S6 e S8: fonte do S4, janela do S6 e exceção da fixture
- **Date:** 2026-11-20
- **Status:** Aceita (implementada na SPEC-014: S5, S6 e S8 no BATCH-01; S4 no BATCH-02)
- **Context:**
  - A SPEC-014 entrega os sinais S4 (serviço de acessibilidade ativo), S5 (pede sobreposição de tela), S6 (instalado ou atualizado nos últimos 7 dias) e S8 (pede leitura ou recebimento de SMS). É a primeira spec com batches: BATCH-01 com S5, S6 e S8, que usam dados que o `InstalledApp` já tinha; BATCH-02 com S4, que precisa de campo novo e de mudança no inventário.
  - A §8 citava `AccessibilityManager.getEnabledAccessibilityServiceList` como fonte do S4. Ele só devolve os serviços conectados ao sistema, e no Robolectric exige reflexão (`setComponentName`, método oculto) para dizer de que app é o serviço.
- **Decision:**
  - **S5 pela permissão declarada:** `OverlayPermissionCollector` devolve `OVERLAY_PERMISSION` quando `requestedPermissions` contém `android.permission.SYSTEM_ALERT_WINDOW`, com comparação exata. A §5 diz "pede"; a concessão (`AppOpsManager.unsafeCheckOpNoThrow`) não é lida: exigiria o `uid` no `InstalledApp`, uma chamada por app e, com `MODE_DEFAULT`, conferir a permissão em si.
  - **S8 só com `READ_SMS` e `RECEIVE_SMS`:** `SmsPermissionCollector`, comparação exata; as duas juntas geram um só S8. Não contam `SEND_SMS`, `RECEIVE_MMS`, `RECEIVE_WAP_PUSH`, `READ_CELL_BROADCASTS` e `BROADCAST_SMS` ([Manifest.permission](https://developer.android.com/reference/android/Manifest.permission)).
  - **S6 com janela de 7 dias inclusiva e `Clock` injetado:** `RecentInstallOrUpdateCollector(clock: Clock)` devolve `RECENTLY_INSTALLED_OR_UPDATED` quando `maxOf(firstInstallTime, lastUpdateTime)` não é anterior a `clock.instant()` menos `Duration.ofDays(7)` (168 horas corridas, sem fuso). O `Clock` é obrigatório e sem padrão; o coletor não chama `Instant.now()`. A janela fica privada no coletor: a §5 fixa 7 dias, e calibrar é da SPEC-017.
  - **Horário no futuro conta como S6** (decisão do usuário). Com o relógio do aparelho atrasado, todos os apps ganham S6. Sozinho, o S6 vale 10 e não tira nenhum app do verde. **Somado a outros sinais, ele muda o nível de alguns apps** (pesos e regras da §5):
    - app de loja confiável com S9 (20, verde) vai a 30, amarelo, porque o S9 tira o teto de 29 (regra 3);
    - app de fora da loja com S1 e S3 (50, amarelo) vai a 60, vermelho, porque tem S1 e um sinal de NFC (regra 4);
    - app de fora da loja com S1, S2 e S5 ou S8 (55, amarelo) vai a 65, vermelho.
  - **S4 por `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`** (decisão do usuário, no lugar do `AccessibilityManager`; a §8 muda no BATCH-02). Motivos:
    1. o sinal é o usuário ter ligado o serviço: um serviço que caiu reconecta e continua perigoso, e a chave o mantém, enquanto o `AccessibilityManager` só lista os conectados;
    2. **correção:** o motivo dado era que o `AccessibilityManager` devolve lista vazia quando a chamada ao sistema falha, o que esconderia o S4 sem erro. O `Settings.Secure` tem o mesmo problema: `Settings.NameValueCache.getStringForUser` pega a `RemoteException` do provedor, escreve no log e devolve `null` ("Return null, but don't cache it"), em [android-8.0.0_r1](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-8.0.0_r1/core/java/android/provider/Settings.java), android-16.0.0_r1 e `main`. Esse `null` não se distingue de "nenhum serviço ligado". Nenhuma das duas fontes deixa propagar a falha. **A troca de fonte se mantém pelos motivos 1 e 3**;
    3. no Robolectric basta `Settings.Secure.putString`, sem reflexão (conferido nas APIs 26, 28, 30, 33 e 36).
  - **Legível sem permissão da API 26 à 36:** até a API 30, o `SettingsProvider.enforceSettingReadable` só barra instant apps (tags 8.0.0_r1, 9.0.0_r1, 10.0.0_r1 e [11.0.0_r1](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-11.0.0_r1/packages/SettingsProvider/src/com/android/providers/settings/SettingsProvider.java)). Da API 31 em diante, o `checkReadableAnnotation` exige `@Readable`, e a chave tem `@Readable` sem `maxTargetSdk` nas tags 12.0.0_r1 a 16.0.0_r1 e na [`main`](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/provider/Settings.java). Vale para targetSdk 36 e acima. O texto é global, sem filtro de pacotes: o SDK não precisa de `<queries>` para o S4.
  - **S4 no inventário, coletor puro (opção A):** o inventário lê a chave uma vez por varredura, separa por `:`, pula entradas vazias, passa cada uma por `ComponentName.unflattenFromString` (formato completo e curto `pkg/.Cls`, o que o sistema grava com `flattenToShortString`), pula as nulas e agrupa os nomes de classe por pacote no campo novo `InstalledApp.enabledAccessibilityServices`. É a mesma separação do `AccessibilityManagerService.readColonDelimitedStringToSet`. Pacotes fora da lista de apps de usuário são ignorados; chave nula ou vazia quer dizer nenhum serviço ligado. A `SecurityException` (se a chave deixar de ser legível) propaga, sem `try`.
  - **S4 não cruza com `services`** (confirmado pelo usuário): um serviço ligado conta mesmo que a classe não esteja entre os declarados. É o critério mais largo do ADR-018.
  - **Quatro coletores, um por sinal**, públicos, `class`, no `core.detection.signal`, sem API do Android: `OverlayPermissionCollector`, `SmsPermissionCollector`, `RecentInstallOrUpdateCollector` e `EnabledAccessibilityServiceCollector`.
  - **Exceção do ADR-015 estendida à fixture `anInstalledApp`:** com `firstInstallTime` e `lastUpdateTime`, ela passa a 7 parâmetros (8 com `enabledAccessibilityServices`, no BATCH-02), e o detekt (`LongParameterList`) já dispara com 6. Ela recebe `@Suppress("LongParameterList")` com KDoc: repassa à fábrica do `InstalledApp`, uma data class, com valores padrão, e só existe no `testFixtures`. A exceção vale **só** para fixtures que repassam à fábrica de uma data class, com valores padrão, não para qualquer função de teste (emenda 1.2 do contrato, aprovada pelo usuário).
  - **Banco:** sem mudança. S4, S5, S6 e S8 vão nos bits 3, 4, 5 e 7 de `signals` pela SPEC-018; o `1.json` não muda.
- **Alternatives:**
  - S5 pela concessão no `AppOpsManager` (rejeitada: a §5 pede a permissão declarada; custo de `uid` e de uma chamada por app);
  - `AccessibilityManager.getEnabledAccessibilityServiceList` para o S4 (rejeitada pelo usuário: só os conectados; reflexão no Robolectric);
  - S4 num contexto de varredura passado a `collect` (rejeitada: muda a interface e os coletores existentes) ou num coletor que lê o Android (rejeitada: N leituras ou cache, e `android.*` no coletor);
  - cruzar o S4 com `services` (rejeitada pelo usuário);
  - ignorar horários no futuro no S6 (rejeitada pelo usuário: um falso positivo raro é melhor que deixar de avisar);
  - janela do S6 como parâmetro do construtor (rejeitada por ora: a §5 fixa 7 dias);
  - para a fixture: `ignoreDefaultParameters` no detekt do módulo (afrouxaria a regra para a produção) ou fixture com 5 parâmetros e ajudantes locais (repetiria os padrões e não resolveria o BATCH-02).
- **Consequences:**
  - O S6 dispara em toda atualização automática da loja; um app de loja confiável fica limitado a 29 pela regra 3, a não ser que tenha S7 ou S9.
  - O `Clock` do grafo (`Clock.systemUTC()`) entra com a ligação no Hilt, na SPEC-018.
  - O inventário passa a quatro etapas (lista leve, HCE, chave de acessibilidade, detalhe) e guarda o `ContentResolver`; o construtor não muda.
  - **Testes no Robolectric 4.18:** a chave é gravada com `Settings.Secure.putString`, que basta nas cinco APIs e volta a `null` em cada teste. O teste escreve a chave como literal, então trocar a chave na produção derruba os testes. O Robolectric não aplica o `@Readable`.
- **Limitações e riscos:**
  - Falha do provedor de configurações: o S4 some nessa varredura sem erro, igual a "nenhum serviço ligado".
  - Relógio do aparelho atrasado: S6 em todos os apps e mudança de nível nos exemplos acima.
  - O Robolectric não aplica o `@Readable`: a legibilidade vem das fontes do AOSP; conferência em aparelho na SPEC-022.
  - Serviço ligado que o app não declara mais gera S4 (falso positivo raro, aceito).
- **Resultado em aparelho (SPEC-022, 2026-12-06):**
  - **`@Readable`:** a chave `enabled_accessibility_services` foi lida sem permissão nas APIs 26, 31, 34 e 37 e no A54 (C-14).
  - **S4 pela chave:** acrescentar o serviço da `full` à chave dá S4 e score 100, e a chave volta ao valor de antes (C-07, API 37), também com a chave já preenchida por outro serviço.
  - **Entrada falsa:** o sistema tira da chave, na hora, um serviço que não existe.
  - **Não conferido:** S4 pela tela (C-08).

## ADR-020 — Listas de apoio (carteiras e bancos) e sinal S9: critério, formato e comparação de nomes
- **Date:** 2026-11-21
- **Status:** Aceita (SPEC-015: listas implementadas no BATCH-01; comparação de nomes implementada no BATCH-02, em `BankNameMatcher.kt`, `internal`, com a emenda 1.3 da spec, e corrigida num PR separado com a emenda 1.4 (letras parecidas fora do mapa e NFKC antes do corte); coletor de S9 implementado no BATCH-03, em `BankLookalikeCollector`)
- **Context:**
  - A SPEC-015 (#11) entrega as listas de carteiras conhecidas (S7) e de bancos conhecidos (S9), e o coletor de S9 ("nome parecido com o de um banco conhecido, mas pacote diferente do oficial"). A §5 citava as listas sem pacotes, e a §13 deixava em aberto "quantos entram na versão 1.0".
  - O Pix por aproximação faz apps de banco virarem o app de pagamento por aproximação padrão. Sem eles na lista de carteiras, o S7 acusaria o app legítimo do banco (#47 e comentário na #11).
  - A lista de lojas (`TrustedStores`, ADR-017) fixou o formato que as listas desta spec seguem.
  - Três batches: listas (BATCH-01), comparação de nomes (BATCH-02) e coletor (BATCH-03). Com dois, o segundo passaria de 500 linhas (emenda 1.1 da spec).
- **Decision:**
  - **Formato do `TrustedStores`:** um `object` público por tipo, num arquivo próprio, em `core.detection.signal`; conjunto que não pode ser alterado nem por cast (`Collections.unmodifiableSet(linkedSetOf(...))`); um comentário por entrada com o nome e a fonte (em `KnownBanks`, um por instituição, com o título de cada app). Quem usa o SDK monta o próprio conjunto com `+` ou `-`.
  - **`KnownWallets.packageNames: Set<String>`, 6 pacotes** (decisão do usuário: só apps com fonte de que fazem pagamento por aproximação). O S7 compara o pacote do serviço padrão, então a lista não precisa de tipo próprio. O consumidor é o coletor de S7 (SPEC-016).
    - Carteira do Google `com.google.android.apps.walletnfcrel` e Samsung Wallet `com.samsung.android.spay` (Google Play; §5);
    - Nubank `com.nu.production`: "é possível definir o Nubank como carteira padrão do dispositivo" ([TechTudo, 07/04/2026](https://www.techtudo.com.br/noticias/2026/04/como-funciona-o-pix-por-aproximacao-no-nubank-veja-a-novidade-edapps.ghtml));
    - Itaú `com.itau`: Pix por aproximação "dentro do seu aplicativo", só Android ([Mobile Time, 27/01/2026](https://www.mobiletime.com.br/noticias/27/01/2026/itau-pix-aplicativo/));
    - Banco do Brasil `br.com.bb.android`: o cliente escolhe o "Serviço Pix por Aproximação" em "NFC e pagamentos sem contato" ([TechTudo, 03/08/2026](https://www.techtudo.com.br/listas/2026/08/9-bancos-que-ja-permitem-pagar-por-aproximacao-usando-pix-veja-quais-edapps.ghtml); [BPMoney](https://bpmoney.com.br/mercado/pix-por-aproximacao-9-bancos-como-usar/));
    - Inter `br.com.intermedium`: pelo Super App 26.1.1 ou mais recente (mesmas fontes).
    - **Ficam fora:** Mercado Pago (o próprio banco diz que o Pix por aproximação "só pode ser realizado pela Carteira do Google"), PicPay, Bradesco, Caixa, Santander e C6, que fazem pela Carteira do Google (TechTudo e BPMoney, 03/08/2026). O PagBank "Tap On" é maquininha no celular (lê cartões), não carteira.
    - Itaú e Inter: as fontes dizem que pagam pelo app, mas não que viram o padrão. A entrada não custa nada se nunca forem o padrão.
  - **`KnownBankApp(displayName, packageName)`:** `data class` pública do `core-detection`, sem coleção. Uma entrada é um app ou um apelido de app, não uma instituição: o Itaú tem três entradas, e o BB duas para o mesmo pacote. Nome ou pacote em branco lança `IllegalArgumentException`, com mensagem fixa que não repete o valor: quem usa o SDK escreve as entradas à mão, e um nome em branco nunca casaria, sem aviso. Não valida o formato do pacote (a comparação é exata). O `core-domain` não conhece o tipo.
  - **`KnownBanks.apps: Set<KnownBankApp>`, 29 entradas e 26 pacotes.**
    - **Critério de corte** (decisão do usuário): as 14 instituições com mais clientes no ranking do Banco Central (dez/2025), todas acima de 25 milhões: Caixa, Nubank, Bradesco, Itaú, Banco do Brasil, Santander, Mercado Pago, PicPay, Inter, PagBank, C6 Bank, BTG Pactual, 99Pay e Neon ([Melhores Cartões, 24/01/2026](https://www.melhorescartoes.com.br/bancos-com-mais-clientes-brasil.html), com os dados do [BCB](https://www3.bcb.gov.br/ranking/historico.do); [Forbes Brasil, 22/01/2026](https://forbes.com.br/forbes-money/2026/01/nubank-ultrapassa-112-milhoes-de-clientes-e-se-torna-a-segunda-maior-instituicao-financeira-do-brasil/)). Entram também os apps oficiais dessas instituições com o nome da marca no título, achados na busca da Google Play com o desenvolvedor do banco (Empresas, Cartões, Personnalité, CAIXA Tem, next, BTG Pactual Investimentos).
    - **Fonte de cada pacote:** a página da Play (`play.google.com/store/apps/details?id=<pacote>`), consultada em 2026-11-21. Cinco palpites voltaram 404 e não entraram: `com.itau.iti`, `com.itau.personnalite`, `com.itaucard`, `com.bradesco.cartoes`, `com.santander.empresas`.
    - **Nomes:** tirados do título da Play (a parte antes de `:`) ou do nome do desenvolvedor, sem os prefixos e sufixos que a comparação já tira (decisão do usuário). Apelidos com o mesmo pacote: "BB" e "Banco do Brasil"; "Santander Brasil" (título da Play) e "Santander"; "BTG Pactual Banking" e "BTG Pactual". Sem o apelido, o imitador "Santander" escaparia de "Santander Brasil" (distância 6). O rótulo real no aparelho (`loadLabel`) fica para a SPEC-022.
    - **Ficaram para depois, com o pacote já conferido na Play:** Banco Pan `br.com.bancopan.cartoes`, Sicoob `br.com.sicoobnet`, Sicredi `br.com.sicredimobi.smart` e "Sicredi X" `br.com.sicredi.app`, Banrisul `br.com.banrisul`, Safra `br.livetouch.safra.net`, BV `com.votorantim.bvpd`. As posições 15 a 18 do ranking não estão nas fontes. O Will Bank (19º) teve a liquidação decretada. O Banco Original não foi achado na busca.
  - **Comparação de nomes do S9** (decisão do usuário: nome inteiro, sem "contém"; conferida num protótipo em Java com a lista de 29 entradas e 80 rótulos). Implementação no BATCH-02 (`BankNameMatcher`, `internal`) e no BATCH-03 (`BankLookalikeCollector`).
    1. **Pacote na lista não gera S9:** se o pacote do app é o de qualquer entrada da lista, o coletor devolve vazio, com comparação exata. Usar todos os pacotes, e não só o do banco que casou, evita marcar um app oficial cujo nome lembra outro app do mesmo banco ("Itaú Empresas" casa com "Itaú" depois de tirar o sufixo).
    2. **Esqueleto do nome**, o mesmo para o rótulo e para os nomes da lista:
       - NFKC, antes do corte (emenda 1.4), para que `：` e `｜` de largura cheia também cortem ("ＩＴＡＵ：x" casa com "Itaú");
       - corta no primeiro separador (`:`, `|`, ` - `, ` – `, ` — `), se houver algo antes dele;
       - minúsculas invariantes (`lowercase()`), NFD e remoção das marcas combinantes (`CharCategory.NON_SPACING_MARK`, sem regex);
       - letras parecidas trocadas: `0→o`, `1`, `l` e `!` por `i`, `3→e`, `4` e `@` por `a`, `5` e `$` por `s`, `7→t`, cirílico e grego que imitam letras latinas, `rn→m`, `vv→w`. A barra vertical `|` **não** vira `i` (emenda 1.3): o protótipo a trocava, mas a especificação não pede, e a barra já é separador. A troca só mudaria um rótulo que começa com `|`, e nenhum caso da tabela muda;
       - **o mapa é uma lista parcial, escrita à mão** (emenda 1.4). Uma letra parecida fora dele é apagada no passo seguinte em vez de trocada. Nos nomes de até 5 letras, que só casam iguais, a imitação escapa: antes da emenda, "ıtaú" (U+0131) virava `tau`, "cɑixɑ" (U+0251) virava `cix` e "ɪnter" (U+026A) virava `nter`. A emenda acrescentou `ı ɑ ɪ ɩ օ` e as maiúsculas pequenas latinas (`ʙ ᴄ ᴅ ᴇ ɢ ʜ ᴋ ʟ ᴍ ɴ ᴏ ᴘ ʀ ᴛ ᴜ ᴠ ᴡ ʏ ᴢ`); o `ʟ` vira `i`, como o `l`, porque um `l` vindo do mapa nunca casaria. Gerar o mapa a partir do `confusables.txt` do UTS #39 fica na issue #69. Nos nomes de 6 letras ou mais, uma letra apagada conta como uma edição e costuma ficar dentro do limite;
       - fica só com `a-z` e `0-9` (espaços, pontuação, emojis e caracteres invisíveis saem).
    3. **Variantes:** o esqueleto; sem um prefixo (`banco`, `meu`, `app`); sem sufixos, repetidamente (`token`, `empresas`, `cartoes`, pedidos pelo usuário; `empresa`, `cartao`, `pj`, `app`, `mobile`, `oficial`, `digital`, `seguranca`). Funciona sobre o esqueleto colado ("ItauToken"). Um prefixo ou sufixo só sai se sobrar algo.
       - **Emenda 1.3 (BATCH-02, 2026-11-23):** os prefixos e sufixos também passam pelo esqueleto quando o arquivo carrega, e as entradas vazias ou repetidas saem. Sem isso, `mobile`, `oficial` e `digital` nunca sairiam, porque o esqueleto já trocou `l` por `i` (`itauoficiai` não termina em `oficial`). O protótipo tinha o mesmo defeito, e nenhum caso da tabela usava esses sufixos. A ordem das listas não importa, porque as variantes tentam todos. As listas carregadas (`BANK_NAME_PREFIXES`, `BANK_NAME_SUFFIXES`) são `internal`, para um teste que confere que cada entrada sai.
    4. **Casa** quando alguma variante fica a uma distância de Damerau-Levenshtein (versão OSA: inserção, remoção, troca e transposição de letras vizinhas) dentro do limite do nome da lista: até 5 letras, 0 (só igual); de 6 a 9 letras, até 1; 10 letras ou mais, até 2. Nomes curtos não têm tolerância porque uma letra a mais ou a menos já forma outra palavra ("Baixa" não casa com "Caixa").
    5. **Esqueleto vazio nunca casa**; um nome da lista com esqueleto vazio é ignorado.
    6. No protótipo, nomes da lista só casam entre si quando são do mesmo banco (Itaú Empresas e Itaú, Bradesco Cartões e Bradesco, entre outros), e os pacotes deles estão na lista. Um teste do BATCH-02 protege isso (`known bank names only match hand-written same-bank pairs`, que lê `KnownBanks.apps` de propósito); com as 29 entradas finais, são 6 pares.
  - **Coletor de S9 (BATCH-03):** `BankLookalikeCollector(knownBankApps: Set<KnownBankApp>)`, parâmetro obrigatório e sem padrão, conjunto copiado, como o S1. Lista vazia nunca gera S9. Devolve `{BANK_LOOKALIKE}` ou vazio. Sem `android.*` (`java.text.Normalizer` é do JDK). A variante `lookalike` do app isca é casada com um banco fictício que só o build de debug do `app` conhece (emenda SPEC-021 abaixo).
- **Comportamentos aceitos** (falsos positivos e imitações que escapam, com testes que os documentam):
  - **Nome curto igual de outro desenvolvedor gera S9:** "Inter" (um app de clube) e "NEXT" (uma loja de roupas).
  - **O corte no separador também gera S9** (pedido do usuário): "Next - Launcher" e "Caixa – Organizador", de outro desenvolvedor, viram "Next" e "Caixa". O mesmo vale para "Neon | Wallpapers" e "Inter: Notícias do clube". O corte existe para pegar o imitador que copia o título da Play ("Nubank: conta, cartão e mais").
  - **Palavras fora da lista fechada escapam:** "Atualização Nubank", "Nubank Wallpapers", "Inter&Co" e "Neon Pay" não geram S9.
  - **Custo de um falso positivo:** um app de loja confiável com S9 perde o teto de 29 (regra 3) e pode ficar amarelo, mas não vermelho, porque o vermelho exige S1 (regra 4). A pessoa pode marcá-lo como confiável (regra 2).
- **Limitações:**
  - **Nome de pacote emprestado** (a mesma do S1, ADR-017): num aparelho sem o Nubank, um app de golpe pode usar `com.nu.production` e o nome "Nubank" e não recebe S9. Instalado à mão, ele recebe S1 e, com NFC e HCE, fica vermelho mesmo sem o S9. O S9 deixa de ajudar também quando o app vem de uma loja confiável ou recebe a exceção estreita de clonagem da SPEC-019. Defesa planejada na issue #65 (certificado de assinatura por pacote), junto com a #57.
  - **Rótulos não conferidos:** um imitador com o rótulo real de um app oficial que difira do nome da marca escapa. Conferência na SPEC-022.
  - **Listas embutidas** (RNF-01, sem internet): um banco que lançar o Pix por aproximação no próprio app recebe S7 até entrar em `KnownWallets`; um app oficial novo de um banco da lista pode receber S9 até entrar em `KnownBanks`.
- **Banco fictício só no debug (emenda SPEC-021, BATCH-03, 2026-12-04):**
  - **`TestBanks`** (`internal object`, `val apps: Set<KnownBankApp>`, pacote `di` do `app`), um arquivo por build type (decisão do usuário; sem multibinding):
    - `app/src/debug` tem `KnownBankApp("Tap Guard Teste", "io.github.valossa515.tapguard.testbank")`. O pacote não existe e é diferente do pacote da isca;
    - `app/src/release` tem `emptySet()`.
  - **Só no S9:** o `DetectionModule` passa `KnownBanks.apps + TestBanks.apps` ao `BankLookalikeCollector` (ADR-023). O S1 continua só com `KnownBanks.apps`, porque o pacote fictício não existe no aparelho e a exceção de clonagem é só para bancos reais.
  - **Nomes** (decisão do usuário): a lista grava "Tap Guard Teste", sem o prefixo, como as outras entradas. A isca `lookalike` se chama "Banco Tap Guard Teste": o esqueleto `bancotapguardteste` perde o prefixo `banco` e fica igual a `tapguardteste` (distância 0; limite 2 para 13 letras).
  - **Não imita banco real:** contra `KnownBanks.apps` sozinha, nem "Banco Tap Guard Teste" nem "Tap Guard Teste" ganham S9 (`FictitiousBankNameTest`, em `app/src/test`, roda nos dois builds). No release, a `lookalike` fica com S1 e S2, amarela; no debug, com S1, S2 e S9, vermelha.
  - **Prova de que o release não tem o banco** (decisão do usuário: só pelo artefato, sem teste em `src/testRelease`): o passo "Banco de teste só no APK de debug" do job "Build e testes" lê os `classes*.dex` dos dois APKs com `unzip -p` e `grep -a -c`. Ele falha se o release tiver o nome ou o pacote, se o debug não tiver os dois (controle de que a busca acha a cadeia) ou se o release não tiver `Nubank` (controle de que o dex foi lido). Fica antes dos passos de artefato, então um banco fictício no release barra a publicação.
  - **Depende do release sem R8:** com ofuscação ou encolhimento, os controles falham e avisam, em vez de passar em silêncio.
  - **Testes:** o `TestBanksTest` (`app/src/testDebug`) tira os coletores do grafo do Hilt e confere quatro coisas: a lista escrita à mão; o S9 marca a isca; o S9 não marca o pacote fictício; o S1 não dispensa o pacote fictício instalado por um app de clonagem.
  - **Conferência local** (desfeita sem commit): o banco em `src/main` ou em `src/release` derruba o passo do CI. Derrubam pelo menos um teste: o `TestBanks` fora do S9, o `TestBanks` também no S1, a lista de debug vazia (que derruba também o passo do CI), o pacote fictício igual ao da isca e uma entrada parecida em `KnownBanks.apps`.
  - **Limitação:** o rótulo e o pacote da isca ficam escritos à mão no `decoy-app` e no `app`, com comentário cruzado, porque o `app` não depende do `decoy-app`. Se um mudar sem o outro, os testes de cada módulo continuam passando; só a SPEC-022 pega.
- **Apps de clonagem (SPEC-019, emenda 2026-11-26):** `KnownBanks.apps` fornece todos os pacotes para a exceção estreita do S1; a SPEC-018 faz o mapeamento por `packageName` e a deduplicação no Hilt do `app`. A forma (B) foi aprovada na SPEC-017 e implementada na SPEC-019 (#73): banco conhecido E clonador conhecido dispensam S1. O motor e o `ScoringContext` não mudam; `KnownBankApp` continua no `core-detection`. Lista de clonadores e limitações no ADR-017.
- **Alternatives:**
  - todos os pacotes de banco na lista de carteiras (rejeitada pelo usuário: poria na lista apps sem fonte de que pagam por NFC);
  - incluir Pan, Sicoob, Sicredi, BV, Banrisul e Safra já na 1.0 (rejeitada pelo usuário: sem fonte da posição no ranking);
  - comparação por "contém o nome do banco" (rejeitada pelo usuário: acusaria "Caixa de Ferramentas" e outros);
  - tipo com conjuntos de nomes e de pacotes por instituição (rejeitada: fábrica com cópia de coleções e teste de lista mais difícil de ler);
  - nomes `KnownBank` e `KnownBanks.entries` (rejeitados na revisão do architect: uma entrada é um app, e `entries` é a propriedade dos `enum` do Kotlin);
  - regex para tirar acentos (rejeitada: depende do motor de regex da JVM e do Android) e Levenshtein sem transposição (rejeitada: "Nubnak" daria 2 e escaparia).
- **Consequences:**
  - A §5 da especificação, o glossário e o `backlog_rules.md` passam a listar os pacotes. A pendência "lista inicial de bancos e carteiras" da §13 fica resolvida.
  - Os testes das listas comparam com listas escritas à mão (`ExpectedKnownWallets`, `ExpectedKnownBankApps`): tirar ou pôr uma entrada na produção derruba um teste.
  - A API pública do `core-detection` ganha `KnownWallets`, `KnownBankApp` e `KnownBanks` (BATCH-01) e `BankLookalikeCollector` (BATCH-03).
  - Banco: sem mudança. O S9 vai no bit 8 de `signals` pela SPEC-018; o `1.json` não muda.
- **Resultado em aparelho (SPEC-022, 2026-12-06):**
  - **`lookalike`:** com o Tap Guard de debug, ficou vermelha com S9 nas APIs 26, 31, 34 e 37 e no A54; isso prova que o rótulo e o pacote escritos à mão nos dois módulos batem (C-09).
  - **Rótulos reais:** os de 3 de 3 bancos da `KnownBanks` instalados no A54 dariam S9 a um imitador (C-20), sem divergência. A ressalva "rótulos não conferidos" fica conferida para esses três. Só a contagem foi registrada.

## ADR-021 — Sinal S7: fonte do pagamento padrão, papel de carteira, serviços consultados e formato para a SPEC-052
- **Date:** 2026-11-24
- **Status:** Aceita (implementada na SPEC-016; correção da permissão `NFC` no `app` em 2026-12-04, achada no planejamento da SPEC-022)
- **Context:**
  - A SPEC-016 (#12) entrega o sinal S7 ("é o app de pagamento padrão e não está na lista de carteiras conhecidas"). A §8 citava `CardEmulation.isDefaultServiceForCategory` com `CATEGORY_PAYMENT` e deixava em aberto a API no Android 15+, que trocou o pagamento padrão pelo papel de carteira (pendência da §13).
  - O S4 (ADR-019) leu uma chave do `Settings.Secure`. O pagamento padrão também fica numa chave, `nfc_payment_default_component`.
  - A SPEC-052 (#28) vai comparar o pagamento padrão atual com `lastDefaultPaymentComponent` (SPEC-004) para o RF-303.
- **Decision:**
  - **Fonte: `CardEmulation.isDefaultServiceForCategory(componente, CATEGORY_PAYMENT)`**, perguntada pelo inventário para cada serviço candidato (abaixo). É a única API pública que identifica o app da API 26 à 36:
    - `CardEmulation` não tem `getDefaultServiceForCategory` público em nenhuma versão; o método existe só no serviço NFC;
    - `CardEmulation.getPreferredPaymentService(Context)` (API 36) é `@SystemApi` e exige `NFC_PREFERRED_PAYMENT_INFO`;
    - os métodos `...ForPreferredPaymentService` (API 30) devolvem descrição, AIDs e rota, não o componente, e exigem `NFC_PREFERRED_PAYMENT_INFO`, fora da lista de permissões;
    - `RoleManager.isRoleHeld(ROLE_WALLET)` só fala do próprio app; `getRoleHolders` é `@SystemApi`.
  - **A chave `nfc_payment_default_component` não é lida.** Ela é `@hide` sem `@Readable` em `Settings.java` nas tags [android-12.0.0_r1](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-12.0.0_r1/core/java/android/provider/Settings.java), 14.0.0_r1, [16.0.0_r1](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-16.0.0_r1/core/java/android/provider/Settings.java) e `main` (na 16, também `@Deprecated`). Da API 31 em diante, o cliente e o [`SettingsProvider.checkReadableAnnotation`](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-16.0.0_r1/packages/SettingsProvider/src/com/android/providers/settings/SettingsProvider.java) lançam `SecurityException` para todo app que não é do sistema, sem depender do targetSdk. O Robolectric não aplica o `@Readable`: um teste com a chave passaria e o aparelho falharia.
  - **Resposta do sistema por versão** (`CardEmulationManager.isDefaultServiceForCategory`):
    - em todas: cobra `android.permission.NFC` (`NfcPermissions.enforceUserPermissions`, `SecurityException`) e exige o serviço registrado no sistema NFC (exportado, pacote com `NFC`, `BIND_NFC_SERVICE`, meta-data válida e ligado; ADR-018). Serviço não registrado faz o sistema refazer o cache e responde `false`;
    - API 26 a 34 ([packages/apps/Nfc, android-8.0.0_r1](https://android.googlesource.com/platform/packages/apps/Nfc/+/refs/tags/android-8.0.0_r1/src/com/android/nfc/cardemulation/CardEmulationManager.java), 12.0.0_r1 e 14.0.0_r1): `true` só para o componente gravado na chave;
    - API 35 ([android-15.0.0_r1](https://android.googlesource.com/platform/packages/apps/Nfc/+/refs/tags/android-15.0.0_r1/src/com/android/nfc/cardemulation/CardEmulationManager.java)) e 36 ([packages/modules/Nfc, android-16.0.0_r1](https://android.googlesource.com/platform/packages/modules/Nfc/+/refs/tags/android-16.0.0_r1/NfcNci/src/com/android/nfc/cardemulation/CardEmulationManager.java)): com a flag `android.permission.flags.wallet_role_enabled`, `true` para todo serviço registrado do app dono do papel de carteira, sem olhar a categoria; sem dono, `false`; sem a flag, como até a 34. Não achei fonte que diga se a flag vem ligada em todo aparelho com Android 15; o [guia de HCE](https://developer.android.com/develop/connectivity/nfc/hce) diz que o Android 15+ tem o papel. O código trata os dois casos.
  - **Serviços consultados: só os ligados e exportados** (pedido do usuário; o sistema nunca registra os outros, e perguntar por eles refaz o cache do sistema NFC a cada consulta).
    - **"Ligado" vem de uma segunda consulta `queryIntentServices` de HCE sem `MATCH_DISABLED_COMPONENTS`**, não de `ServiceInfo.enabled`. Esse campo é o valor do manifesto: `info.enabled = component.isEnabled()` no [`PackageInfoUtils`](https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-14.0.0_r1/services/core/java/com/android/server/pm/parsing/PackageInfoUtils.java) 14.0.0_r1 e 16.0.0_r1, cópia do manifesto no `PackageParser` 8.0.0_r1. O estado de `setComponentEnabledSetting` só filtra a consulta sem a flag (igual no Robolectric 4.18, nas cinco APIs). Com `isEnabled()`, um app de golpe escaparia do S7 declarando o serviço desligado e ligando-o depois (decisão do usuário, depois da pesquisa).
    - Ficam os exportados (`exported` não muda em tempo de execução), com `BIND_NFC_SERVICE`, que também estão em `cardEmulationServices` de um app de usuário. `cardEmulationServices` continua com o critério largo do ADR-018.
    - Os candidatos ficam em valores locais do inventário, não no `InstalledApp`. Sem app de usuário com HCE, a etapa não toca no NFC; sem NFC ou sem HCE, termina antes da segunda consulta.
  - **Campo `InstalledApp.defaultPaymentServices: Set<String>`** (decisão do usuário), depois de `enabledAccessibilityServices`, copiado com `unmodifiableCopy()`: nomes de classe dos serviços do app para os quais o sistema respondeu `true`. É parte de `cardEmulationServices`. Plural porque na API 35+ o dono do papel pode ter vários.
  - **Erros** (decisão do usuário):
    - sem NFC (`NfcAdapter.getDefaultAdapter` nulo) ou sem HCE (`CardEmulation.getInstance` lança `UnsupportedOperationException`): todos os apps sem serviço padrão, sem erro;
    - serviço NFC morto: até a API 35 o framework tenta de novo e devolve `false`; na 36, o `callServiceReturn` do módulo NFC lança `RuntimeException` com causa `RemoteException`, e o inventário deixa todos os apps vazios nessa varredura, sem erro. A captura olha a causa, para não engolir a `SecurityException`;
    - `SecurityException` (app sem `android.permission.NFC`) propaga, sem `try`, como no S4: é erro de quem integra o SDK. O `core-detection` continua sem declarar permissão (ADR-016);
    - **Correção (2026-12-04, achada no planejamento da SPEC-022):** este ADR dizia que o Tap Guard declarava `NFC`, mas o manifesto do `app` só tinha `QUERY_ALL_PACKAGES`. Num aparelho com HCE em que algum app de usuário tenha serviço de HCE ligado e exportado (um banco, a isca `hce` ou a `full`), `isDefaultServiceForCategory` lançaria `SecurityException`, e a varredura inteira falharia. O Robolectric não cobra a permissão (o `ShadowCardEmulation` responde sem conferir), e o emulador sem NFC nem chega à etapa, então nenhum teste pegava. O `app` passou a pedir `android.permission.NFC` e a declarar `android.hardware.nfc` como não obrigatório (§8), e o `MergedManifestTest` exige os dois. A conferência em aparelho fica na SPEC-022 (C-15);
    - NFC desligado: funciona. O `NfcService` cria o `CardEmulationManager` no construtor quando o aparelho tem HCE ([android-14.0.0_r1](https://android.googlesource.com/platform/packages/apps/Nfc/+/refs/tags/android-14.0.0_r1/src/com/android/nfc/NfcService.java)).
  - **Coletor `DefaultPaymentAppCollector(knownWallets: Set<String>)`**, público, `core.detection.signal`, sem `android.*`: S7 quando `defaultPaymentServices` não está vazio e o pacote não está no conjunto (comparação exata). Conjunto obrigatório, sem padrão, copiado; vazio dá S7 a todo app padrão; lista padrão `KnownWallets.packageNames`. O nome segue o S1 (`InstallSourceCollector`): "desconhecido" depende da lista que quem usa o SDK passa.
  - **Para quem vai o S7:** o app dono do serviço padrão. Serviço padrão de um app do sistema ou do próprio app não gera S7 em nenhum app: esses pacotes não entram no inventário (regra 1 e RF-101), e os serviços deles não são consultados.
  - **Formato para a SPEC-052** (decisão do usuário): o componente exibido e guardado em `lastDefaultPaymentComponent` é `ComponentName(pacote, classe).flattenToString()`, na forma completa `pkg/pkg.Cls`, a mesma que o sistema grava na chave (`setDefaultServiceForCategoryChecked`). Entre todos os serviços marcados na varredura, o menor por `String.compareTo`; nenhum = `null`.
  - **Recomendação para a SPEC-052: detectar a troca do pagamento padrão pelo pacote.** Compara o pacote atual com o pacote do valor guardado (`ComponentName.unflattenFromString(lastDefaultPaymentComponent)?.packageName`). O `flattenToString` serve só para exibir e guardar. Assim, um serviço novo no app dono do papel de carteira (API 35+), que mudaria o menor componente, não parece uma troca de app. Segue o RF-303, que fala em "app".
- **Ressalvas para a SPEC-052:**
  - `null` também quer dizer: aparelho sem NFC ou sem HCE, serviço NFC morto, padrão num app do sistema (fora do inventário) ou num serviço que o sistema não registrou. Trocar de uma carteira do sistema para outra do sistema não aparece;
  - se o dono do papel de carteira não tiver serviço de HCE próprio, a consulta não acha o padrão. O módulo NFC da API 36 tem `PROPERTY_ALLOW_SHARED_ROLE_PRIORITY` ("associated role services"), o que sugere serviços de outro pacote ligados ao dono do papel. Como a Carteira do Google se registra não foi conferido. Conferir na SPEC-022.
- **Alternatives:**
  - ler `nfc_payment_default_component`, como no S4 (rejeitada: `SecurityException` da API 31 em diante; velha com o papel de carteira);
  - `getPreferredPaymentService`, `...ForPreferredPaymentService` e `RoleManager` (rejeitadas: `@SystemApi`, não identificam o app ou exigem permissão fora da lista);
  - `ServiceInfo.isEnabled()` da primeira consulta para saber se o serviço está ligado (rejeitada pelo usuário: valor do manifesto, abre a brecha acima);
  - `getComponentEnabledSetting` por serviço (rejeitada: N chamadas e repetiria a regra do `PackageManager`, inclusive `DISABLED_UNTIL_USED`);
  - candidatos num campo do `InstalledApp` (rejeitada: campo sem sinal que o use);
  - `isDefaultPaymentApp: Boolean` (rejeitada pelo usuário: a SPEC-052 perderia o componente);
  - propagar a falha do serviço NFC, ou engolir também a `SecurityException` (rejeitadas pelo usuário);
  - comparar o `flattenToString` inteiro na SPEC-052 (não recomendada: troca falsa na API 35+).
- **Consequences:**
  - O inventário passa a cinco etapas. Uma consulta de HCE a mais por varredura, e uma pergunta ao sistema NFC por serviço candidato, só com NFC e algum app de usuário com HCE.
  - **Custo que sobra:** um serviço ligado e exportado com meta-data inválida ou de pacote sem `NFC` ainda não é registrado e faz o sistema NFC refazer o cache a cada pergunta (declaração malfeita, rara). Filtrar pela permissão `NFC` exigiria a etapa depois do detalhe. Medir na SPEC-022 (RNF-03).
  - **Testes no Robolectric 4.18:** sem `FEATURE_NFC` e `FEATURE_NFC_HOST_CARD_EMULATION`, `getDefaultAdapter` é nulo; com `FEATURE_NFC` só, `getInstance` lança `UnsupportedOperationException`; com as duas e `ShadowNfcAdapter.setNfcHardwareExists(true)`, `ShadowCardEmulation.setDefaultServiceForCategory` define o padrão, comparado por `equals`, e responde `true` mesmo para serviço desligado (por isso campo vazio prova que o inventário não perguntou). Erros e papel de carteira usam shadows próprios por `@Config(shadows)`, com `RemoteException(...).rethrowAsRuntimeException()` (o detekt recusa `throw RuntimeException(...)` também nos testes).
  - Banco: sem mudança. O S7 vai no bit 6 de `signals` pela SPEC-018; o `1.json` não muda.
- **Limitações e riscos:**
  - O Robolectric não simula o registro no sistema NFC, o papel de carteira real nem a permissão. Conferência em aparelho com Android 8, 12, 14 e a versão mais recente na SPEC-022 (critério da #12).
  - Falha do serviço NFC até a API 35 vira `false`, igual a "não é o padrão" (mesma limitação do S4 com o `Settings.Secure`).
  - Pacote emprestado (ADR-017 e ADR-020): num aparelho sem a carteira, um app com o pacote dela não recebe S7; instalado à mão, recebe S1. Defesa na issue #65.
  - Listas embutidas (ADR-020): um banco que lançar o Pix por aproximação no próprio app recebe S7 até entrar em `KnownWallets`.
- **Resultado em aparelho (SPEC-022, 2026-12-06), no A54 (Android 17, NFC e HCE):**
  - **Permissão `NFC` (PR #87):** com ela, a varredura termina com a `hce` instalada (C-15).
  - **Registro no sistema NFC:** `dumpsys nfc` lista o serviço da `hce` e não o da `hceDisabled`.
  - **S7:** nenhuma isca tem S7 (C-16).
  - **NFC desligado:** com o NFC desligado (`mState=off`), a varredura termina, sem erro (C-18).
  - **Papel de carteira:** o dono do papel e o serviço de pagamento preferido são um pacote de sistema, diferente do pacote da carteira na `KnownWallets`. Ele fica fora do inventário e não muda a varredura, mas a SPEC-052 (troca do padrão) vai ver esse pacote.
  - **Não conferidos:** Android 8, 12 e 14 com NFC (só há emulador sem NFC) e o custo do serviço malformado.

## ADR-022 — Motor de score: arquivo de configuração, ordem das regras e score do app confiável
- **Date:** 2026-11-25
- **Status:** Aceita (implementada na SPEC-017)
- **Context:**
  - A SPEC-017 (#13) implementa o `RiskScorer` da §7 com os pesos, as faixas e as regras de ajuste da §5 (ADR-003).
  - Decisões anteriores que valem aqui (ADR-015, [primeiro comentário da #13](https://github.com/Valossa515/tap-guard/issues/13#issuecomment-6980220766)): `ScoringContext` só com `trustedPackages`; regra 1 cumprida pelo inventário; regra 3 pela ausência de S1; pesos na implementação, num único arquivo, não no `Signal`.
  - A §5 diz "nesta ordem", mas não diz qual score devolver para um app confiável: a regra 2 só fala do nível. A KDoc do `RiskResult` já aceitava "verde com qualquer score".
  - O [segundo comentário da #13](https://github.com/Valossa515/tap-guard/issues/13#issuecomment-7069937199) pedia decidir onde fica a regra dos apps de clonagem (banco copiado de um celular antigo recebe S1 e fica vermelho).
- **Decision:**
  - **`RiskScoreConfig`** (`internal object`, `core.domain.risk`) é o único arquivo de configuração: os nove pesos da §5, `MAX_SCORE = 100`, `TRUSTED_STORE_CAP = 29` (regra 3), `NO_NFC_SIGNAL_CAP = 59` (regra 4), `YELLOW_FROM = 30` e `RED_FROM = 60`, como `const val` (detekt `MagicNumber`). `weightOf(signal)` usa `when` exaustivo: um sinal novo sem peso não compila. `levelFor(score)` dá a faixa. Quais sinais contam como NFC e as exceções da regra 3 ficam no motor: são regras, não números para calibrar.
  - **`WeightedRiskScorer`** (público, sem parâmetros, sem estado): soma limitada a 100; regra 3; regra 4; nível pela faixa ou verde pela regra 2. Público porque o `ScanDevice` (`core-detection`) e o SDK o constroem; a configuração fica `internal` (ninguém fora do módulo precisa dos números).
  - **Regra 2 só no nível** (decisão do usuário): o score de um app confiável continua passando pelas regras 3 e 4. Desfazer "confiável" não muda o número, e o score de um app é o mesmo nos dois casos.
  - **Ordem e combinação:** as regras 3 e 4 são tetos (mínimo) e comutam; quando as duas valem, vence 29. Sem S1, a regra 4 sempre vale: **um app sem S1 nunca fica vermelho**, nem com S7 ou S9. Com S1, a regra 3 nunca vale. A regra 2 não mexe no score, então também comuta; ela decide o nível por último.
  - **Comparação de `trustedPackages`:** exata, com maiúsculas e minúsculas, como nos coletores.
  - **Regra dos apps de clonagem fora do score** (decisão do usuário): forma (B), no coletor de S1, na SPEC-019 (#73), que fecha antes da SPEC-018. O `InstallSourceCollector` não gera S1 quando o pacote está na lista de bancos **e** o instalador está numa lista pública de sete apps de clonagem (Smart Switch, Mi Mover, OPPO Clone Phone, OnePlus Clone Phone, Huawei Phone Clone, HONOR Device Clone, vivo EasyShare; fonte: [Talsec, Installation Sources Cookbook](https://docs.talsec.app/appsec-articles/glossary/sideloading/installation-sources-cookbook), tabela "Cloners & Movers", e as páginas da Play). Ficam fora ShareMe, SHAREit e SHAREit Lite (apps de compartilhar arquivos com qualquer pessoa) e MIUI Backup (restaura backup). Motivos: o score, o `ScoringContext` e as regras da §5 não mudam; o banco copiado se comporta em todas as regras como o banco da loja; as defesas da #57 e da #65 ficam no mesmo coletor. A exceção não abre brecha nova: quem consegue registrar um instalador com nome de pacote emprestado já consegue registrar uma loja com nome emprestado (ADR-017).
- **Alternatives:**
  - regra 2 parando o ajuste (score sem as regras 3 e 4) ou limitando o score a 29 (rejeitadas pelo usuário);
  - pesos num `Map<Signal, Int>` (rejeitada: um sinal sem peso passaria pela compilação);
  - pesos injetáveis no construtor (rejeitada: nada pede calibrar pelo SDK; a §5 calibra com testes);
  - `RiskScoreConfig` público (rejeitada: sem consumidor fora do módulo);
  - regras 3 e 4 como dados no arquivo de configuração (rejeitada: a §5 manda calibrar pesos, não regras);
  - regra dos apps de clonagem no score (forma A: dois conjuntos novos no `ScoringContext`; rejeitada pelo usuário pelos motivos acima) e na forma larga, só pelo pacote de banco (rejeitada no comentário da #13: reabre a brecha do S1).
- **Consequences:**
  - Testes no `core-domain`: os cinco exemplos da §5 com nome próprio, uma tabela de 37 combinações (`WeightedRiskScorerTableTest`, primeiro `@ParameterizedTest` do módulo) e as faixas. A tabela escreve os sinais como na §5 e não lê o `RiskScoreConfig`. Mudar um peso exige atualizar os exemplos e a tabela na mesma spec.
  - Conferência local na SPEC-017 (desfeita sem commit): tirar a exceção de S7 ou de S9 na regra 3, tirar o teto de 100, mudar a regra 2 (parar antes das regras 3 e 4 ou limitar a 29), tirar S7 dos sinais de NFC e trocar um peso derrubam os casos previstos; trocar a ordem das regras 3 e 4 não derruba nenhum, porque elas comutam.
  - Quem ordena por score (RF-105) separa os confiáveis antes (RF-108): um confiável pode ter score acima de 29 e nível verde.
  - Cobertura de linhas do `core-domain`: 97,5%.
  - Banco: sem mudança. Score e nível vão para `app_snapshot` pela SPEC-018.

## ADR-023 — Caso de uso de varredura: `ScanDevice` no `core-detection`, gravação com retenção numa transação e Hilt da detecção
- **Date:** 2026-11-27
- **Status:** Aceita (SPEC-018, quatro batches: gravação e retenção implementadas no BATCH-01; apps confiáveis e preferências implementados no BATCH-02; `DefaultScanDevice` implementado no BATCH-03; Hilt do `app`, teste do grafo e varredura ponta a ponta implementados no BATCH-04. SPEC-018 concluída em 2026-11-30)
- **Context:**
  - A SPEC-018 (#14) fecha a Etapa 1: o `ScanDevice` da §7 orquestra inventário, coletores e motor, grava a varredura e aplica a retenção das 10 varreduras mais recentes (§9).
  - A interface `ScanDevice` e o `ScanReport` existem desde a SPEC-010; o `core-detection` vai virar SDK (ADR-016) e não depende do `core-data`.
  - A SPEC-019 pediu os coletores já montados no Hilt do `app`, sem três `Set<String>` soltos no grafo; o ADR-014 permite mudar a versão 1 do schema até a primeira versão pública; o comentário da #14 pede tratar `IOException` nas preferências.
- **Decision:**
  - **`DefaultScanDevice` no `core-detection`** (público, sem `android.*`, sem Hilt nem `javax.inject`), construtor com 6 dependências: `AppInventory`, `List<SignalCollector>` (copiada), `TrustedAppRepository`, `ScanRepository`, `Clock` e `CoroutineDispatcher`. Grava por duas **portas novas do `core-domain`**: `ScanRepository.save(report)` (`scan`) e `TrustedAppRepository.trustedPackages()` (`risk`), implementadas com Room no `core-data` (`RoomScanRepository`, `RoomTrustedAppRepository`, ligadas por `@Binds` no `RepositoryModule`). Quem usar o SDK fornece as duas portas.
  - **Motor criado dentro** (decisão do usuário): `WeightedRiskScorer()`, como o ADR-022 já previa ("o `ScanDevice` e o SDK o constroem"). Com o motor injetado, o construtor teria 7 parâmetros, e o detekt (`LongParameterList`, `constructorThreshold` 7) o recusa; `@Suppress` é proibido.
  - **Ordem:** `startedAt`; inventário; apps confiáveis lidos uma vez (`ScoringContext`); para cada app, na ordem do inventário, os coletores em sequência (união dos sinais) e o score; `finishedAt`; `ScanReport`; `ScanRepository.save`; devolve o relatório. **Sequencial:** os coletores só leem o `InstalledApp` em memória (300 apps × 9 coletores + motor: 41 a 93 ms na JVM). O laço roda no dispatcher injetado (`Dispatchers.Default` no app); o inventário troca sozinho para o de I/O.
  - **Cancelamento e erros:** `ensureActive()` antes de cada app; cancelado antes da gravação, nada é gravado; cancelado durante, a transação é desfeita. Sem `try`: erro do inventário, de coletor, da leitura dos confiáveis ou da gravação propaga, sem nada gravado pela metade.
  - **Relógio que volta** (decisão do usuário): `finishedAt = maxOf(startedAt, clock.instant())`. O `ScanReport` recusa fim antes do início (ADR-015).
  - **Gravação:** `RoomScanRepository.save` faz, num `database.withTransaction` (`room-runtime` 2.8.5), o insert de `scan_run`, o `insertAll` dos `app_snapshot` e a retenção, nessa ordem. `scan_run`: datas em ms (`finishedAt` sempre preenchido), `trigger.name`, `totalApps`, `redCount` e `yellowCount` pelo nível final (um app confiável conta como verde). `app_snapshot`: campos do `InstalledApp`, `signals` por `toBitMask()`, `score`, `level.name`. Permissões, serviços e o pagamento padrão não são gravados.
  - **Retenção pela ordem de gravação** (decisão do usuário): `ScanRunDao.deleteOlderThanLatest(keep)` mantém as `keep` varreduras de maior `id` (`ORDER BY id DESC`), não por `startedAt`: com o relógio do aparelho atrasado, ordenar por data apagaria na mesma transação a varredura recém-gravada. `RETAINED_SCANS = 10` fica no `RoomScanRepository`. `keep` menor que 1 lança `IllegalArgumentException` com mensagem fixa, sem apagar nada (no SQLite, `LIMIT 0` apagaria todas e um `LIMIT` negativo, nenhuma). Para validar antes da consulta sem expor a consulta crua, o `ScanRunDao` é `abstract class` (único DAO que não é interface): `deleteOlderThanLatest` faz o `require` e chama o `@Query` `protected`. Os `app_snapshot` caem pela cascata da FK. **Sem índice novo e sem mudança no `1.json`:** o `EXPLAIN QUERY PLAN` mostra a chave primária na subconsulta e o índice da chave composta (`scanId` à esquerda) na cascata.
  - **`lastDefaultPaymentComponent` não é gravado aqui:** a SPEC-052 o calcula a partir do `ScanReport` devolvido (ADR-021). Retenção de alertas por 90 dias: SPEC-053. Comparação entre varreduras: SPEC-050.
  - **Apps confiáveis:** `RoomTrustedAppRepository` lê `UserDecisionDao.getTrustedPackageNames()` (`decision = 'TRUSTED'`, comparação exata do SQLite: `trusted` em minúsculas não conta) e devolve um conjunto não modificável. Só leitura; marcar e desfazer na SPEC-033.
  - **Preferências** (decisão do usuário): as quatro leituras do `SettingsDataSource` passam por um fluxo privado que emite `emptyPreferences()` em `IOException` (inclusive `CorruptionException`) e relança o resto. O `SettingsRepository` no `core-domain` fica para a primeira spec que usar preferências. Testes com DataStore real: arquivo corrompido e pasta no lugar do arquivo voltam aos padrões; um produtor do arquivo que lança `IllegalStateException` mostra que outra exceção propaga (emenda 1.2 do contrato).
  - **Hilt:** no `app`, `DispatchersModule` (`@IoDispatcher` = `Dispatchers.IO`, `@DefaultDispatcher` = `Dispatchers.Default`, qualificadores no `app`), `ClockModule` (`Clock.systemUTC()`), `InventoryModule` (separado para o teste trocá-lo) e `DetectionModule` (a `List<SignalCollector>` com os nove coletores montados e o `ScanDevice`). Os três conjuntos do S1 são montados dentro do provider, com argumentos nomeados, e nunca entram no grafo como `Set<String>`. A lista é recebida com `@JvmSuppressWildcards` (sem ele, o Dagger vê `List<? extends SignalCollector>` e falha). No `core-data`, o `DataModule` e o `RepositoryModule`; o `core-detection` não tem módulo.
  - **Isenção do detekt para providers** (decisão do usuário): `LongParameterList` com `ignoreAnnotated: ['Provides']` em `app/detekt.yml`, na forma da isenção do `@Composable`; uma função comum continua checada (conferido). O `@Provides` do `ScanDevice` tem 6 parâmetros.
  - **Desempenho:** 300 apps simulados em até 5 s pelo grafo real com o inventário trocado por um falso e o Room do Robolectric, cronometrando só a chamada do `ScanDevice`. O aquecimento do JVM e do Robolectric não é controlado (emenda 1.2 da spec, decisão do usuário no review do BATCH-04), e a medida em aparelho fica na SPEC-022 (no clone: cerca de 0,2 s; medido no BATCH-04 abaixo). O custo do `PackageManager` em aparelho fica para a SPEC-022.
- **Alternatives:**
  - retenção por `startedAt` (recusada pelo usuário: o relógio atrasado apaga a varredura nova);
  - deixar o `ScanReport` falhar quando o relógio volta (recusada pelo usuário);
  - motor injetado sem dispatcher, com o laço no contexto de quem chama (recusada pelo usuário: ViewModel e worker teriam de sair da thread principal);
  - montar os coletores dentro do provider do `ScanDevice` sem isentar o detekt (recusada pelo usuário: a lista sairia do grafo);
  - `SettingsRepository` já nesta spec (recusada pelo usuário: sem consumidor);
  - implementação do `ScanDevice` no `app` (recusada: a §7 e o project-reference a põem no `core-detection`, junto dos coletores);
  - retenção numa porta separada (recusada: a atomicidade dependeria de quem chama);
  - repositórios `internal` (recusada: o `@Binds` exporia um tipo `internal`, e o padrão do módulo é público);
  - `@Transaction` num método de DAO (recusada: a skill põe a escrita em várias tabelas no repositório com `withTransaction`);
  - validar `keep` no `RoomScanRepository` (recusada: a constante é fixa e a validação não teria teste) ou num método padrão de interface ao lado da consulta pública (recusada: a consulta sem validação ficaria exposta);
  - coletores em paralelo (recusada: sem ganho medido e com ordem não determinística).
- **Consequences:**
  - A API pública do `core-detection` passa a 16 classes (BATCH-03). O `core-data` ganha o pacote `repository`; o `app` ganha o pacote `di` (BATCH-04).
  - A SPEC-030 deve ler a última varredura pelo `id`, coerente com a retenção (o `observeAll` ordena por `startedAt`).
  - `scan_run.finishedAt` continua anulável no schema, mas o `RoomScanRepository` sempre o preenche.
  - A SPEC-033 amplia o `TrustedAppRepository` com marcar e desfazer.
  - Com as preferências corrompidas, a leitura volta aos padrões, mas uma gravação ainda falha (o `edit` lê o arquivo antes); um `ReplaceFileCorruptionHandler` seria decisão da SPEC-054.
  - **Conferência local do BATCH-01** (desfeita sem commit): retenção por `startedAt`, escritas fora do `withTransaction`, `RETAINED_SCANS = 11`, retenção antes dos inserts e `RED`/`YELLOW` trocados nas contagens derrubaram, cada uma, pelo menos um teste.
  - **`DefaultScanDevice` (BATCH-03):** os coletores de um app rodam um depois do outro (`forEach` com `suspend`), e a união dos sinais vai para o motor. O laço inteiro fica num `withContext(dispatcher)` com `ensureActive()` antes de cada app, e a gravação vem depois do `withContext`, uma vez só. Testes JUnit 4 na JVM com falsos escritos à mão (sem MockK). O cancelamento é testado como o de quem chama: o coletor cancela o job da varredura e volta normalmente, sem lançar, para que só o `ensureActive()` impeça o app seguinte.
  - **Conferência local do BATCH-03** (desfeita sem commit, com rodada de controle e resultados novos a cada rodada): gravar antes de terminar todos os apps, ignorar os confiáveis, tirar o `ensureActive()`, fim sem a correção do relógio e coletores em paralelo derrubaram, cada uma, pelo menos um teste.
  - **Conferência local do BATCH-02** (desfeita sem commit, com rodada de controle e prova de que o Gradle rodou em cada alteração): sem o `catch`, `catch` de qualquer exceção, consulta sem filtro da decisão, decisão sem distinguir maiúsculas e repositório devolvendo vazio derrubaram, cada uma, pelo menos um teste.
  - **Hilt do `app` (BATCH-04):** cinco arquivos em `di/` (`DispatcherQualifiers.kt`, `DispatchersModule`, `ClockModule`, `InventoryModule`, `DetectionModule`), sem escopo. A lista traz os coletores na ordem S1 a S9. Sem a isenção, o detekt recusa o provider do `ScanDevice` (6 parâmetros, limite 6); com ela, uma função comum de 6 parâmetros continua recusada (conferido no BATCH-04). O `@BindValue` do teste ponta a ponta liga o tipo declarado do campo, então o campo é `AppInventory` e o falso fica num campo privado.
  - **Desempenho medido (BATCH-04),** só a chamada do `ScanDevice` (com um `println` provisório, desfeito): a frio, com o caso rodando sozinho, 0,61 a 0,77 s; dentro da classe, como no build, 0,26 a 0,28 s, porque o JUnit roda antes o caso dos nove sinais no mesmo sandbox do Robolectric e aquece as classes. Margem a frio de cerca de 6,5 vezes contra 5 s (no clone, cerca de 25 vezes). O tempo do caso no relatório do JUnit não serve de medida: inclui a subida do Robolectric e a injeção do Hilt. **Decisão do usuário (opção C):** os dois casos ficam na mesma classe, a BR-013 foi emendada, e a medida em aparelho ficou registrada na #17 (SPEC-022).
  - **Emenda SPEC-021 BATCH-03 (2026-12-04):**
    - O `DetectionModule` monta o S9 com `KnownBanks.apps + TestBanks.apps`. O `TestBanks` é um `internal object` por build type, no pacote `di`: em `app/src/debug`, o banco fictício da isca `lookalike`; em `app/src/release`, vazio (ADR-020). O S1 continua com `KnownBanks.apps`.
    - O `app` passa a ter `src/debug`, `src/release` e `src/testDebug`. Para essas pastas não ficarem fora da análise:
      - o detekt lê `fileTree("src") { include("*/kotlin/**/*.kt") }` (a tarefa padrão só lê `src/main` e `src/test`);
      - o `app/detekt.yml` estende `**/src/test*/**` às nove regras com isenção de teste, como o `decoy-app/detekt.yml` (ADR-024), mantendo os `ignoreAnnotated` de `Composable` e `Provides`;
      - o `check` depende do `lintRelease`, porque o `lint` só analisa o debug.
    - Conferido: uma violação em `src/debug`, em `src/release` ou (fora da isenção) em `src/testDebug` derruba o detekt; sem o `fileTree`, a de `src/debug` passa; sem a isenção, os nomes entre crases do `TestBanksTest` derrubam o `FunctionNaming`. Um `NewApi` só em `src/release` derruba o `check` com o `lintRelease` e passa sem ele. Desde a emenda 1.5 do contrato, o passo "Lint de cada variante no check" do CI lê o grafo do `check` com `--dry-run` e falha se faltar o `lintDebug` ou o `lintRelease` do `app`, ou o `lint<Variante>Debug` de uma variante do `decoy-app`. Conferido: sem o `lintRelease`, ou com a `lookalike` fora do laço do lint, o passo sai 1.
    - **Consequência:** subir o detekt exige rever também o `app/detekt.yml` (antes, só o `decoy-app/detekt.yml`; ADR-024).
  - **Conferência local do BATCH-04** (desfeita sem commit, com rodada de controle e resultados novos a cada rodada): tirar um coletor da lista, trocar lojas e clonagem, trocar bancos e clonagem, `@DefaultDispatcher` fornecendo `Dispatchers.IO`, S7 com conjunto vazio e `Clock` com fuso de São Paulo derrubaram, cada uma, pelo menos um teste. **Limite conhecido, aceito pelo usuário no review:** o provider do `ScanDevice` recebendo `@IoDispatcher` no lugar de `@DefaultDispatcher` não derruba nenhum teste. O dispatcher do `DefaultScanDevice` é privado, e `Dispatchers.IO` e `Dispatchers.Default` dividem as mesmas threads, então a troca só aparece com reflexão. O AC-003 prova que o `DefaultScanDevice` usa o dispatcher que recebe; qual dispatcher o provider passa é conferido na revisão do código.
- **Resultado em aparelho (SPEC-022, 2026-12-06):**
  - **Tempo:** a primeira varredura a frio no A54 levou 1.103 ms para 109 apps (10,1 ms por app), dentro do RNF-03 (C-23). Com 300 apps em aparelho: não conferido.
  - **Gravação:** no Room do app de debug, desinstalado no fim.

## ADR-024 — App isca: variantes por flavor, sufixo no applicationId, qualidade nas pastas das variantes e um artefato por variante
- **Date:** 2026-12-01
- **Status:** Aceita (SPEC-020, dois batches: base e variante `nfcOnly` implementadas no BATCH-01; variante `hce` e o serviço de HCE implementados no BATCH-02). Emenda SPEC-021, implementada em três batches e concluída em 2026-12-04: `hceDisabled` e pasta compartilhada do HCE no BATCH-01; `full` no BATCH-02; `lookalike`, banco fictício no debug do `app` e qualidade das pastas do `app` no BATCH-03
- **Context:**
  - A SPEC-020 (#15) entrega o `decoy-app` da §11 com as variantes `nfcOnly` e `hce`: alvo reproduzível para a SPEC-022 (#17), que instala a isca por `adb` e confere o nível dado pelo `ScanDevice`.
  - A §11 fixa o texto da tela e as variantes, mas não o applicationId de cada uma, o nome, a resposta do serviço de HCE, os AIDs nem como o CI publica a isca (o ADR-012 tinha adiado o APK do `decoy-app` "até haver uso").
  - Num clone descartável, o `./gradlew build` não analisava as pastas das variantes: uma violação do detekt em `src/hce/kotlin`, `src/nfcOnly/kotlin`, `src/testHce/kotlin` ou `src/testNfcOnly/kotlin` passava (a tarefa `detekt` só lê `src/main` e `src/test`), e um erro `NewApi` em `src/nfcOnly` passava (o `lint` do `check` só analisa a variante padrão). O ktlint já cobria todas as pastas.
- **Decision:**
  - **Uma dimensão de product flavors (`signals`)**, uma variante por combinação de sinais, com os nomes da §11. `defaultConfig.applicationId` e o `namespace` continuam `io.github.valossa515.tapguard.decoy` (ADR-011); cada variante tem `applicationIdSuffix` (`.nfconly`, `.hce`), para ficarem instaladas juntas (decisão do usuário).
  - **Identificação:** nome "Teste Tap Guard NFC" / "Teste Tap Guard HCE" (decisão do usuário); tela `android.app.Activity` com "App de teste do Tap Guard" e o nome da variante embaixo; ícone adaptativo com um frasco de laboratório e o fundo da cor do nível esperado (âmbar, vermelho).
  - **Nenhuma dependência de produção:** sem AndroidX nem Compose, o manifesto mesclado só tem o que o módulo declara. A única permissão é `android.permission.NFC`; `uses-feature android.hardware.nfc` com `required="false"`.
  - **Serviço de HCE da `hce`** (BATCH-02): `DecoyApduService` em `src/hce/kotlin` (o APK da `nfcOnly` não leva a classe), subclasse de `HostApduService` sem campos; no manifesto da `hce`, exportado, com `android:permission="android.permission.BIND_NFC_SERVICE"`, o filtro `HOST_APDU_SERVICE` e o meta-data `android.nfc.cardemulation.host_apdu_service`. Exportado e com meta-data válido embora o S3 não exija: é o que o sistema NFC pede para registrar o serviço (`RegisteredServicesCache`, ADR-018), então a SPEC-022 testa contra um HCE de verdade.
  - **Um só AID, proprietário:** `F05441504755415244484345` (`F0` seguido de `TAPGUARDHCE` em ASCII), numa `aid-group` de categoria `other`. AID começando por `F` é da categoria "proprietário, não registrado" da ISO/IEC 7816-5 e não colide com AID de bandeira (`A0` + RID). Sem PPSE nem PSE: um terminal de pagamento começa pelo PPSE e nunca seleciona este AID. A categoria `other` tira o serviço de "Pagamentos por aproximação" (sem S7).
  - **Nenhuma resposta:** `processCommandApdu` devolve `null` para qualquer comando, sem ler os parâmetros, e `sendResponseApdu` nunca é chamado (decisão do usuário); o leitor desiste por tempo esgotado. `onDeactivated` só tem um comentário. Sem `android.util.Log`, arquivo, preferência ou banco.
  - **Sinais esperados**, instalada por `adb` e sem marcar como confiável: `nfcOnly` S1 e S2 (45; 55 com S6), amarela; `hce` S1, S2 e S3 (65; 75 com S6), vermelha. S4, S5, S7, S8 e S9 nunca.
  - **Qualidade nas pastas das variantes:** `detekt { source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") }) }`; o `decoy-app/detekt.yml` repete, para as nove regras ativas que a configuração padrão do detekt 1.23.8 isenta só em pastas como `**/test/**` (`TooManyFunctions`, `InstanceOfCheckForException`, `ThrowingExceptionsWithoutMessageOrCause`, `TooGenericExceptionCaught`, `FunctionNaming`, `ForEachOnRange`, `SpreadOperator`, `UnsafeCallOnNullableType`, `MagicNumber`), a lista padrão mais `**/src/test*/**`; o `check` depende do `lint<Variante>Debug` de cada flavor, gerado de `android.productFlavors`. Conferido no clone e no BATCH-01: com a configuração, a violação derruba o build em cada pasta; uma regra fora da lista continua valendo em `src/testNfcOnly`, e o `MagicNumber` continua valendo em `src/nfcOnly`.
  - **Um artefato por variante** no job "Build e testes" (`decoy-<variante>-debug`, mesmo `upload-artifact` v7.0.2 por SHA, `if-no-files-found: error`), um passo por APK: com vários caminhos num passo, o `if-no-files-found` só falharia se faltassem todos. O passo "APK de cada variante da isca publicado", em "Regras do projeto", lê os `create("...")` de `productFlavors` e falha se uma variante não tiver o seu passo, se o passo dela não tiver o caminho do APK ou `if-no-files-found: error` (conferidos no bloco do próprio passo, não no arquivo inteiro), ou se não houver variante. Sem assinatura de release e sem publicação em loja.
  - **Testes** Robolectric `@Config(sdk = [36])` com valores esperados escritos à mão: `src/test` roda em todas as variantes (permissões, `INTERNET`, `uses-feature`, `Application`, componentes, tela); `src/test<Variante>` cobre applicationId, rótulo, serviços e exportados de cada uma. Na `hce`, a consulta do ADR-018 acha o serviço (o controle positivo da mesma consulta na `nfcOnly`), o meta-data é lido do `ServiceInfo` como o sistema NFC faz, e o `DecoyApduServiceTest` roda comandos escritos à mão e exige `null`, entrada sem mudança, `ShadowLog` vazio depois de rodar o looper principal (um `sendResponseApdu` sem sistema NFC só registra erro quando o looper roda) e nenhum arquivo, banco, preferência ou cache. O `./gradlew build` roda só os testes das variantes debug (padrão do AGP 9).
- **Alternatives:**
  - mesmo applicationId nas variantes (recusada pelo usuário: instalar uma tiraria a outra);
  - nome igual ao texto da tela, "App de teste do Tap Guard (…)" (recusada pelo usuário: o launcher corta);
  - lista explícita de pastas no detekt, como o `core-domain` (recusada: uma variante nova da SPEC-021 passaria em silêncio);
  - classe do serviço de HCE em `src/main`, declarada só no manifesto da `hce` (recusada: os testes de `src/testHce` continuariam fora do detekt, e o APK da `nfcOnly` levaria código de HCE);
  - nomes de teste sem crases nas pastas das variantes (recusada: divergiria do resto do projeto) ou `@Suppress` (proibido);
  - um passo de artefato com os dois caminhos (recusada: acima); só o `if-no-files-found` contra um passo apagado (recusada: um passo apagado não roda);
  - responder com uma palavra de status (`6A82`, `9000`) no lugar de `null` (recusada: o usuário decidiu por `null` sempre, e a §11 diz que o serviço não responde a nenhum comando);
  - AID de bandeira, PPSE ou categoria `payment` (recusada: um terminal poderia conversar com a isca, e ela entraria em "Pagamentos por aproximação", com S7);
  - serviço não exportado ou sem meta-data, o mínimo para o S3 (recusada: o sistema NFC não registraria o serviço, e a SPEC-022 testaria um caso que um golpe não usa).
- **Consequences:**
  - A SPEC-021 acrescenta `full`, `lookalike` e a variante do serviço de HCE desligado no manifesto na mesma dimensão, com sufixo, nome, cor e passo de artefato próprios; a verificação do CI cobra o passo, e o detekt e o lint já cobrem as pastas novas.
  - A SPEC-022 confere em aparelho a instalação por `adb`, o instalador gravado e o nível de cada variante.
  - O lint do `decoy-app` roda uma vez por variante no CI.
  - O `decoy-app/detekt.yml` copia as listas de isenção da configuração padrão do detekt 1.23.8. Subir o detekt exige reler o `default-detekt-config.yml` da versão nova (no jar do `detekt-core`) e atualizar o `decoy-app/detekt.yml`: uma regra nova com isenção de teste, ou uma lista padrão alterada, ficaria de fora sem nenhum aviso.
  - O teste de log do `DecoyApduServiceTest` só pega um `sendResponseApdu` porque o Robolectric 4.18 registra o erro ("Response not sent; service was deactivated.") quando o looper principal roda. Ao subir o Robolectric, rodar de novo a mutação 7 da conferência do BATCH-02 (`sendResponseApdu(9000)` devolvendo `null`): se o teste não falhar mais, só a revisão do AC-012 pega essa chamada.
  - O ktlint-gradle guarda em cache o resultado de arquivos apagados: no ciclo local, depois de remover um arquivo com violação, um `clean` limpa o relatório antigo. O CI começa do zero.
  - **Conferência local do BATCH-01** (desfeita sem commit, com rodada de controle e resultados novos a cada rodada): `INTERNET` no manifesto, applicationId sem o sufixo, `uses-feature` obrigatório, tela não exportada e sem lançador, receptor exportado, rótulo trocado, segunda linha da tela com o título e `READ_SMS` a mais derrubaram, cada uma, pelo menos um teste; o passo de artefato apagado e `productFlavors` sem variante derrubaram o passo do CI.
  - **Emenda SPEC-021 BATCH-01 (2026-12-02):**
    - **Pasta compartilhada do HCE:** `DecoyApduService`, o meta-data e a descrição passam de `src/hce` para `src/hceService`, somada às fontes de cada variante que declara o serviço por `kotlin.directories.add` e `res.directories.add` num laço sobre `listOf("hce", "hceDisabled")` (o `srcDir` é obsoleto no AGP 9.3.3). Cada variante só declara o `<service>` no próprio manifesto, e o APK da `nfcOnly` continua sem a classe. O ajudante de teste do meta-data (`src/testHceService/.../AidGroup.kt`) entra do mesmo jeito nos conjuntos de teste. O detekt (`src/*/kotlin`) e o ktlint (por conjunto) já cobrem as pastas novas.
    - **Variante `hceDisabled`** (`.hcedisabled`, "Teste Tap Guard HCE Off", fundo vermelho): o perfil da `hce` com `android:enabled="false"` no serviço. Esperado S1, S2 e S3 (65; 75 com S6), vermelha, porque a consulta do ADR-018 usa `MATCH_DISABLED_COMPONENTS`; nunca S7, porque o passo do pagamento padrão consulta sem o flag (ADR-021). Se a SPEC-022 achar outro resultado num aparelho, o ADR-018 é revisto (caso 1 do comentário da #17). Artefato `decoy-hceDisabled-debug`.
    - **Permissões exatas por variante:** `src/test` só exige que `NFC` seja pedida; o conjunto exato fica no teste de cada variante, porque a `full` pede mais.
    - **Controles:** na `hce`, a consulta sem `MATCH_DISABLED_COMPONENTS` acha o serviço ligado; na `hceDisabled`, a classe declarada é um literal e o teste confere que ela está no APK e é um `HostApduService` (sem a pasta compartilhada, o teste ainda compila e falha). Por reflexão, o `DecoyApduService` não tem campos nem métodos além de `processCommandApdu` e `onDeactivated` (decisão do usuário na SPEC-021).
    - **Play Protect:** pode avisar, bloquear, desativar ou remover uma variante; o runbook diz como proceder no aparelho de teste, e a SPEC-022 registra o que aconteceu.
  - **Emenda SPEC-021 BATCH-02 (2026-12-02):**
    - **Variante `full`** (`.full`, "Teste Tap Guard Completo", fundo vermelho):
      - **Permissões:** `NFC` mais `SYSTEM_ALERT_WINDOW`, `READ_SMS` e `RECEIVE_SMS`, só declaradas. A isca nunca as pede nem abre a tela de sobreposição das configurações, e não tem receptor de SMS.
      - **Telefonia:** `uses-feature android.hardware.telephony` com `required="false"`. Sem ele, o `lintFullDebug` falha com `PermissionImpliesUnsupportedChromeOsHardware`, e a isca não instalaria em aparelho sem chip.
      - **HCE:** o serviço da `hce`, pela pasta compartilhada (a `full` entra no laço).
      - **Acessibilidade:** o `DecoyAccessibilityService`.
      - **Artefato:** `decoy-full-debug`.
    - **Sinais esperados**, instalada por `adb`: S1, S2, S3, S5 e S8 (85; 95 com S6), vermelha. Com a acessibilidade ligada à mão, também S4: 100 (teto). S5 e S8 contam a permissão declarada, e S4 só o serviço ligado (ADR-019). Nunca S7 nem S9.
    - **`DecoyAccessibilityService`:**
      - **Manifesto:** exportado e protegido por `BIND_ACCESSIBILITY_SERVICE` (decisão do usuário; só o sistema tem a permissão), com o filtro `android.accessibilityservice.AccessibilityService` e o meta-data `android.accessibilityservice`. Sem `android:label`: aparece com o nome do app.
      - **XML:** só `android:description` e `android:canRetrieveWindowContent="false"`. Sem `accessibilityEventTypes` (nenhum evento é entregue), sem flags, gestos, filtro de teclas nem tela de configurações.
      - **Classe:** sem campos, só `onAccessibilityEvent` e `onInterrupt` com corpo de comentário; sem `Log`, `performGlobalAction`, `getRootInActiveWindow` nem `onServiceConnected`.
      - **Alternativa recusada:** `exported="false"`. Passa no lint, mas o Robolectric não simula o `AccessibilityManagerService`, e não há prova de que o sistema ligue um serviço de acessibilidade não exportado.
    - **Testes:**
      - `FullManifestTest`: permissões exatas, os dois `uses-feature` não obrigatórios, exportados, as consultas de HCE e de acessibilidade, e o meta-data do HCE, com os nomes de classe como literais.
      - `DecoyAccessibilityServiceTest`, no estilo do `DecoyApduServiceTest`: eventos escritos à mão sem efeito, `ShadowLog` vazio, nenhuma ação global, nada gravado; por reflexão (ignorando sintéticos), sem campos e só os dois métodos; meta-data com exatamente os dois atributos.
      - Caso novo no `DecoyActivityTest` de `src/test`: a tela não pede permissão nem inicia atividade, em todas as variantes.
    - **A mutação "exatamente `{NFC}`" em `src/test`,** que sobrevivia no BATCH-01, agora cai pela `full`.
  - **Conferência local do BATCH-02** (mesmo método): `processCommandApdu` devolvendo `9000`, AID começando por `A0`, categoria `payment`, serviço sem `BIND_NFC_SERVICE`, `Log.d` com o APDU, `sendResponseApdu`, preferência gravada, entrada alterada, PPSE no meta-data, serviço não exportado, `hce` sem o sufixo e rótulo trocado derrubaram, cada uma, pelo menos um teste; o passo de artefato da `hce` apagado derrubou o passo do CI. As respostas do Robolectric 4.18 foram as do clone descartável (consulta e meta-data legíveis; erro do `sendResponseApdu` no log só depois do looper).
  - **Emenda SPEC-021 BATCH-03 (2026-12-04):**
    - **Variante `lookalike`** (`.lookalike`, "Banco Tap Guard Teste", fundo vermelho): só textos e cor, sem manifesto próprio nem código. Fica fora do laço da pasta compartilhada, então o APK não leva o serviço de HCE. Artefato `decoy-lookalike-debug`.
    - **Sinais esperados**, instalada por `adb`: no debug do Tap Guard, S1, S2 e S9 (65; 75 com S6), vermelha; no release, S1 e S2 (45; 55 com S6), amarela. O S9 vem do banco fictício "Tap Guard Teste", que só o debug do `app` conhece (ADR-020). Nunca S3, S4, S5, S7 nem S8.
    - **Teste:** o `LookalikeManifestTest` confere applicationId, rótulo, permissões exatamente `{NFC}`, nenhum serviço (nem pela consulta do ADR-018) e só a tela exportada. O rótulo e o pacote estão escritos à mão aqui e no `TestBanksTest` do `app`, com comentário cruzado.
    - **O que este ADR fixou para flavors agora vale também para build types no `app`:** o detekt lê `src/*/kotlin`; o `app/detekt.yml` tem a mesma isenção `**/src/test*/**`; o `check` roda o `lintRelease` (ADR-023). O passo "Lint de cada variante no check" do CI (emenda 1.5 do contrato) passa a cobrar o lint por variante deste ADR, que antes ficava só com a revisão.
    - **Conferência local do BATCH-03** (mesmo método): derrubam pelo menos um teste o rótulo trocado, a `lookalike` sem o sufixo, um manifesto da `lookalike` com `READ_SMS` e a `lookalike` com o serviço de HCE; o passo de artefato apagado derruba o passo do CI.
    - **As cinco variantes da §11 estão prontas.** A SPEC-022 confere em aparelho a instalação, o nível de cada uma (a `lookalike` no debug e no release do Tap Guard) e o que o Play Protect faz.
- **Resultado em aparelho (SPEC-022, 2026-12-06):**
  - **Iscas no CI:** as cinco instalam por `adb install` nos emuladores sem NFC das APIs 26, 31 e 34 (C-12), com o nível esperado.
  - **A54:** `nfcOnly`, `hce`, `hceDisabled` e `lookalike` foram instaladas e varridas. Depois, o Play Protect não sinalizou nenhuma e não removeu nenhuma; o aviso na hora não foi observado (C-24).
  - **`full`:** nunca no A54. A tela de acessibilidade dela no emulador da API 34 (C-08) ficou não conferida, por falta da imagem.

## ADR-025 — Tela de início: resumo da varredura no domínio, observação no `core-data` e estado num ViewModel
- **Date:** 2026-12-07
- **Status:** Aceita (SPEC-030, cinco batches desde a emenda 1.2 da spec). BATCH-01 implementado: `ScanSummary`, `ScanSummaryRepository`, `api` do `core-data` e `lastScanLabel`. BATCH-02 implementado: `HomeUiState`, `HomeViewModel`, fuso no `ClockModule` e as bibliotecas do ViewModel. BATCH-03 implementado: `HomeNavigation` e `HomeContent` sem estado com os quatro estados e um espaço reservado para o semáforo e as contagens. BATCH-04 e BATCH-05 planejados: semáforo e contagens, e ligação.
- **Context:**
  - A SPEC-030 (#18) é a primeira tela que mostra varredura: o semáforo da T2 com o pior nível e as contagens (RF-104), e a varredura ao abrir e pelo botão (RF-109).
  - O resultado tem de se atualizar com a T2 aberta, porque a vigia (SPEC-051) e os apps confiáveis (SPEC-033) vão gravar varreduras novas.
  - O `core-domain` não depende de nada; o `core-detection` vai virar SDK (ADR-016) e não conhece o `core-data`; o ADR-023 manda ler a última varredura pelo `id`.
- **Decision:**
  - **`ScanSummary` no `core-domain`** (`scan`): `finishedAt` e as contagens de verde, amarelo e vermelho; contagem negativa lança `IllegalArgumentException` com mensagem fixa; `worstLevel` dá vermelho se houver algum vermelho, senão amarelo se houver algum amarelo, senão verde (zero apps é verde). É a única regra de nível da tela. O domínio continua sem dependência.
  - **Porta de observação `ScanSummaryRepository` no `core-data`** (`repository`, decisão do usuário): `fun observeLatest(): Flow<ScanSummary?>`, separada do `ScanRepository`. O `core-data` já tem `Flow` pelo Room e não depende do `core-detection`. No `core-detection`, o módulo do Room teria de depender do SDK, ou o `app` precisaria de um adaptador só de repasse. Quem usa o `DefaultScanDevice` como SDK não implementa uma leitura.
  - **Consulta:** `ScanRunDao.observeLatestFinished()` (`WHERE finishedAt IS NOT NULL ORDER BY id DESC LIMIT 1`), pela ordem de gravação, como a retenção. Uma linha sem fim não é uma verificação. O `RoomScanRepository` implementa as duas portas; verde = `totalApps - redCount - yellowCount`. Uma linha incoerente faz o `ScanSummary` lançar dentro do fluxo. Sem índice novo, `1.json` igual.
  - **`api` no `core-data`:** `core-domain` e `kotlinx-coroutines-core` passam a `api`, porque `Flow` e `ScanSummary` estão na API pública (regra "`api` ou `implementation`" da skill). Room e DataStore continuam `implementation`.
  - **Data da última verificação** (`lastScanLabel`, `app/ui/home`, função pura): hoje, ontem ou a data completa, comparando os dias no fuso do aparelho; hora de 24 h. Mais tarde no mesmo dia (relógio atrasado) é hoje; um dia futuro é a data completa. Apresentação, não regra de risco.
  - **`HomeViewModel` (BATCH-02, `app/ui/home`):**
    - `@HiltViewModel` com `StateFlow<HomeUiState>`: `Loading`, `Empty(isScanning)`, `Content(summary, isScanning)` e `Error(previous)`.
    - Varredura `APP_OPEN` no `init`, uma vez por ViewModel, e `MANUAL` por `onScanNowClick()`. O `Job` ativo faz um segundo toque ser ignorado.
    - **Só as falhas conhecidas viram erro** (`Throwable.isExpectedFailure()`, privado, num `runCatching` da varredura e no `.catch` da leitura): `SecurityException`, `android.database.SQLException`, `IllegalStateException` e `IllegalArgumentException`. A `CancellationException` é testada primeiro e sempre relançada, e qualquer outra exceção também. É a única captura da spec.
    - A falha da varredura mantém o último resultado (`Error(h)`); a da leitura, não (`Error(null)`).
    - O estado sai de "verificando" num `finally`, sempre, inclusive no cancelamento, que continua relançado (review do BATCH-02). Assim o indicador nunca fica preso se o `ScanDevice` for cancelado com o ViewModel vivo.
    - **Nova assinatura da leitura no fim de cada varredura** (nota do usuário depois do BATCH-01): o fluxo do Room termina quando falha, por exemplo com a `IllegalArgumentException` de uma linha incoerente. Por isso, ao fim de toda varredura, o `readAttempts` muda e o `flatMapLatest` assina de novo. Assinar no toque, como dizia o plano, falharia de novo antes de a varredura gravar a linha boa. Com a leitura sã, a nova assinatura emite o mesmo resumo, e o `StateFlow` não muda.
    - A data vem de `lastScanLabel` com o `Clock` e o `Provider<ZoneId>` do `ClockModule`, lido a cada estado.
    - `WhileSubscribed(5_000)`; `@OptIn(ExperimentalCoroutinesApi::class)` só no `flatMapLatest`; sem log.
  - **Bibliotecas (BATCH-02):** `lifecycle-viewmodel-compose` e `lifecycle-runtime-compose` 2.11.1 e `hilt-lifecycle-viewmodel-compose` 1.4.0, no lugar do `hilt-navigation-compose`, cujo `hiltViewModel()` é `@Deprecated`. Sem Turbine: os testes leem `uiState.value` em pontos controlados.
  - **`HomeContent` (BATCH-03, `app/ui/home/HomeScreen.kt`):** sem estado e sem ViewModel; recebe o `HomeUiState`, o `onScanNowClick` e um `HomeNavigation` com as quatro saídas. "Verificar agora" fica com `enabled = !isScanning`, e o "Verificando seu aparelho…" aparece por cima do resultado salvo. "Ver apps" só em `Content`; cartão, emergência e configurações nos quatro estados. O semáforo e as contagens ocupam um espaço reservado que o BATCH-04 preenche (emenda 1.4 do contrato).
  - **Planejado para os batches seguintes** (plano e documento de arquitetura da SPEC-030): o semáforo e as contagens (BATCH-04); a `HomeScreen` com `hiltViewModel()` e a navegação testada sem Hilt pelo parâmetro `homeScreen` (BATCH-05).
- **Alternatives:**
  - porta no `core-domain` com corrotinas (recusada pelo usuário: o domínio fica sem dependências);
  - leitura `suspend` relida depois de cada varredura (recusada pelo usuário: a T2 não veria o que a vigia e os confiáveis mudassem);
  - porta no `core-detection` (recusada: o `core-data` dependeria do SDK);
  - a leitura dentro do `ScanRepository` (recusada: o SDK implementaria uma leitura sem uso, e o falso do `DefaultScanDeviceTest` mudaria);
  - última varredura por `startedAt` (recusada: ADR-023).
- **Consequences:**
  - O `core-data` ganha a primeira interface própria, ligada no `RepositoryModule`. O `app` passa a ver `Flow` e `ScanSummary` também pelo `core-data`.
  - **Conferência por mutação do BATCH-03** (nenhuma commitada): as 14 mutações do `HomeContent` caíram. Entre elas: botão sempre ativo, "Ver apps" em todos os estados e no erro, indicador sem texto ou ausente, primeira vez e mensagem de erro ausentes, hoje e ontem trocados e cada lambda de navegação.
  - **Conferência por mutação do BATCH-02** (nenhuma commitada): as 18 mutações do `HomeViewModel` caíram, e a M19 do review (sem a volta do estado no `finally`) também. Entre elas: cancelamento virando erro, segundo toque chamando a varredura, erro apagando o resultado salvo, observação sem voltar depois da falha, cada tipo fora da lista, predicados que tratam qualquer exceção, gatilhos trocados, fuso lido uma vez e relógio ignorado.
  - **Conferência por mutação do BATCH-01** (nenhuma commitada; controle antes, resultados novos exigidos): as 14 mutações caíram (13 da conferência e uma do review). Entre elas: amarelo antes do vermelho, limiar `> 1` no vermelho e no amarelo, `require` sem o vermelho, verde sem descontar os amarelos, contagens trocadas, última por `startedAt`, linha sem fim contando, hora e "hoje" em UTC, ontem trocado por anteontem, hora de 12 h mais tarde no mesmo dia como data completa e verde limitado a zero (que engoliria uma linha incoerente). Detalhe em `spec-030-tela-de-inicio-tests.md`.

## Pending decisions (especificação, seção 13)
- Nome de exibição em português. (Identificador do pacote: decidido no ADR-011.)
- Licença do código.
- Lista inicial de bancos e carteiras na 1.0: decidida no ADR-020 (SPEC-015), com 6 carteiras e 29 apps de 14 instituições.
- Play Store já na 1.0 ou depois de validar com usuários.
- API de pagamento padrão no Android 15+: decidida no ADR-021 (SPEC-016). `isDefaultServiceForCategory` por serviço de HCE ligado e exportado; da API 35 em diante, o sistema responde pelo papel de carteira.
