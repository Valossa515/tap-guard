# Project Context

> Fonte: `docs/especificacao.md` (13/11/2026). A SPEC-001 criou o projeto Gradle com os seis módulos, ainda sem funcionalidade: o resto continua **(planned)** até ser implementado.

## Project Overview
- **Name:** `tap-guard` (repositório). Nome de exibição em português: em aberto. Identificador do pacote: `io.github.valossa515.tapguard` (`decoy-app`: `io.github.valossa515.tapguard.decoy`, com sufixo por variante, `.nfconly`, `.hce`, `.hcedisabled`, `.full` e `.lookalike`; ADR-024).
- **Type:** App Android, só local, sem backend.
- **Stack:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, corrotinas e Flow, Hilt, Room, DataStore, WorkManager **(planned)**.
- **Build tool:** Gradle 9.7.0 com Kotlin DSL e catálogo de versões (`gradle/libs.versions.toml`), monorepo de seis módulos (criado na SPEC-001).
- **Persistência e injeção (SPEC-004):** Hilt por KSP; banco Room `tapguard.db` versão 1 com as quatro tabelas da seção 9; DataStore `settings` com as quatro preferências; backup do app desligado. Repositórios e retenção na SPEC-018.
- **Gravação e retenção (SPEC-018 BATCH-01):** porta `ScanRepository` no `core-domain`; `RoomScanRepository` no `core-data` grava `scan_run` e os `app_snapshot` e mantém as 10 varreduras de maior `id` (ordem de gravação) numa só transação; sem mudança de schema (ADR-023). O `ScanDevice` e o Hilt da detecção vêm nos batches seguintes.
- **Caso de uso de varredura (SPEC-018 BATCH-03):** `DefaultScanDevice` no `core-detection` (16 classes públicas): inventário, confiáveis, os coletores em sequência e o motor no dispatcher injetado, `ensureActive()` antes de cada app, fim limitado ao início quando o relógio volta e gravação uma vez no fim. Sem Hilt: a ligação fica no `app` (BATCH-04, ADR-023).
- **Varredura completa (SPEC-018 BATCH-04; SPEC-018 concluída, fecha a Etapa 1):** primeira ligação da detecção no Hilt do `app` (`di/`): dispatchers por qualificador, `Clock.systemUTC()`, inventário, os nove coletores montados (os três conjuntos do S1 dentro do provider, nunca `Set<String>` no grafo) e o `DefaultScanDevice`. Teste do grafo e teste ponta a ponta pelo grafo real com inventário falso: 300 apps bem abaixo de 5 s e um app com os nove sinais em 100, vermelho. A tela vem na SPEC-030 (ADR-023).
- **Apps confiáveis e preferências (SPEC-018 BATCH-02):** porta `TrustedAppRepository` no `core-domain` e `RoomTrustedAppRepository` no `core-data` (pacotes com `decision = 'TRUSTED'`); as leituras do `SettingsDataSource` voltam aos padrões quando o arquivo está ilegível ou corrompido (`IOException`) e relançam outras exceções (ADR-023).
- **Domínio (SPEC-010):** modelos imutáveis e as cinco interfaces da seção 7 no `core-domain` (`InstalledApp`, `Signal`, `RiskLevel`, `RiskResult`, `ScoringContext`, `ScannedApp`, `ScanReport`, `ScanTrigger`, `NfcTagHandle`, `LastFourDigits`, `CardReadResult`). Coletores da SPEC-012 à SPEC-016; motor de score na SPEC-017; leitor EMV na SPEC-041.
- **Inventário (SPEC-011):** `PackageManagerAppInventory` no `core-detection` devolve os apps de usuário (sem apps do sistema, regra 1, e sem o próprio app) com rótulo, código de versão longo, instalador, datas, permissões e serviços. `QUERY_ALL_PACKAGES` declarada só no manifesto do `app`; a biblioteca não declara permissões (ADR-016). Ligado no Hilt do `app` pelo `InventoryModule` (SPEC-018).
- **Sinal S1 (SPEC-012 e SPEC-019):** `InstallSourceCollector(trustedInstallers, knownBankPackages, knownCloneApps)` recebe três conjuntos obrigatórios e copiados. Sem S1 quando o instalador está nas lojas OU (pacote está nos bancos E instalador está nos clonadores). Instalador nulo e todos os demais casos geram S1. `KnownCloneApps.packageNames` tem os sete clonadores aprovados e permanece separado das lojas. A SPEC-018 monta os três conjuntos no Hilt do `app`: `TrustedStores.packageNames`, `KnownBanks.apps.map { it.packageName }.toSet()` e `KnownCloneApps.packageNames`. O mapeamento deduplica as 29 entradas em 26 pacotes; a cópia defensiva continua sendo feita pelo coletor. Sem API do Android; fixtures do domínio continuam em testFixtures (ADR-017).
- **Sinais S2 e S3 (SPEC-013):** `NfcPermissionCollector` gera S2 com `android.permission.NFC`, e `CardEmulationServiceCollector` gera S3 com serviço de HCE. O inventário acha os serviços de HCE com uma consulta `queryIntentServices` por varredura (ação `HOST_APDU_SERVICE`, inclusive desligados, só os que exigem `BIND_NFC_SERVICE`) e os guarda em `InstalledApp.cardEmulationServices`. Off-host e NFC-F não contam (ADR-018).
- **Sinais S4, S5, S6 e S8 (SPEC-014):** `OverlayPermissionCollector` gera S5 com `SYSTEM_ALERT_WINDOW` declarada, `SmsPermissionCollector` gera S8 com `READ_SMS` ou `RECEIVE_SMS`, e `RecentInstallCollector` (nome desde a SPEC-023) gera S6 quando a instalação cai nos últimos 7 dias (limite inclusivo, futuro conta; a atualização deixou de contar na SPEC-023), pelo `Clock` recebido no construtor. `EnabledAccessibilityServiceCollector` gera S4 com serviço de acessibilidade ligado: o inventário lê `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` uma vez por varredura e guarda os serviços de cada app em `InstalledApp.enabledAccessibilityServices` (ADR-019).
- **Listas de apoio (SPEC-015, BATCH-01):** `KnownWallets` (6 pacotes de carteiras que podem ser o app de pagamento padrão sem S7, inclusive os apps de banco com Pix por aproximação no próprio app) e `KnownBanks` (29 entradas `KnownBankApp`, nome de exibição e pacote oficial, das 14 instituições com mais clientes no ranking do Banco Central), no formato do `TrustedStores` (ADR-020).
- **Coletor do S9 (SPEC-015, BATCH-02 e BATCH-03):** `BankLookalikeCollector(knownBankApps)` devolve `BANK_LOOKALIKE` quando o rótulo casa com um nome de `KnownBanks.apps` (comparação de nomes `internal`, `BankNameMatcher`: esqueleto, variantes e distância OSA) e o pacote não é o de nenhuma entrada. Com ele, os coletores de S1 a S6, S8 e S9 existiam; faltava o de S7.
- **Coletor do S7 (SPEC-016):** o inventário pergunta ao sistema (`CardEmulation.isDefaultServiceForCategory` com `CATEGORY_PAYMENT`) qual serviço de HCE ligado e exportado de um app de usuário é o padrão de pagamento e o guarda em `InstalledApp.defaultPaymentServices`; `DefaultPaymentAppCollector(knownWallets)` devolve `UNKNOWN_DEFAULT_PAYMENT_APP` quando o pacote está fora de `KnownWallets`. Os coletores de S1 a S9 existem (ADR-021).
- **App isca (SPEC-020; SPEC-021 concluída):** o `decoy-app` tem as cinco variantes da seção 11 (`nfcOnly`, `hce`, `hceDisabled`, `full` e `lookalike`), cada uma com sufixo, nome, cor e artefato no CI próprios, sem `INTERNET` e sem fazer nada de verdade (ADR-024). Para o S9 marcar a `lookalike` ("Banco Tap Guard Teste"), o build de debug do `app` soma ao S9 o banco fictício "Tap Guard Teste" (`TestBanks` em `app/src/debug`; vazio em `app/src/release`); o S1 não o usa, e um passo do CI prova que o APK de release não o contém (ADR-020). O detekt do `app` passou a ler todas as pastas `src/*/kotlin`, e o `check` roda também o `lintRelease` (ADR-023). A SPEC-022 conferiu em aparelho.
- **Teste ponta a ponta (SPEC-022 concluída; fecha a Etapa 2):**
  - **Testes instrumentados** (`app/src/androidTest`):
    - o `ScanDevice` real acha as cinco iscas instaladas por `adb install` e confere sinais, nível, score e instalador (`null` em todas as APIs);
    - os casos de HCE desligado (manifesto, tempo de execução e app inteiro) e o S4 da `full` pela chave, com o estado devolvido;
    - testes só de aparelho: bancos e carteiras da loja verdes, rótulos reais e tempo.
  - **Script:** `.github/scripts/ponta-a-ponta.sh` monta, instala e roda.
  - **CI:** o job "Ponta a ponta" roda nas APIs 26, 31 e 34, mas ainda não é obrigatório.
  - **A54 (Android 17):** tudo verde. A primeira varredura levou 1,1 s com 109 apps, e o Play Protect não sinalizou as iscas.
  - **Roteiro manual** no runbook. A matriz e as divergências estão no plano da SPEC-022.
- **Tela de início (SPEC-030 concluída; primeira spec da Etapa 3):** a T2 mostra o semáforo da última varredura salva (o pior nível, com cor, ícone e a frase da §10), as contagens por nível e a data da última verificação, nos quatro estados (carregando, primeira vez, conteúdo e erro). O app varre ao abrir, uma vez por ViewModel, e por "Verificar agora", uma por vez. "Ver apps" leva à T3; cartão e emergência aparecem sempre. A leitura é observada pelo `ScanSummaryRepository` do `core-data`, e o resumo com a regra do pior nível fica no `core-domain` (ADR-025). Teste instrumentado da T2 no job "Ponta a ponta".
- **Tela de resultado (SPEC-031 concluída):** a T3 lista os apps da mesma varredura da T2: os amarelos e os vermelhos primeiro, por score, com o selo do nível e os motivos em português, e os verdes numa lista recolhida, em ordem alfabética. A ordem fica no `core-domain` (`ScanResult`), a leitura numa transação no `core-data`, e os ícones são lidos só para as linhas à vista, com cache em bytes no ViewModel (ADR-027). O toque numa linha abre a T4 com o pacote dela. Teste instrumentado da T3 com as iscas no job "Ponta a ponta", e a C-10 (a `lookalike` sem o S9 no release) conferida no emulador.
- **Calibração da regra 4 (SPEC-023, #94, ADR-026):** o S6 passa a ser "instalado nos últimos 7 dias" (`RECENTLY_INSTALLED`, `RecentInstallCollector`, mesmo bit 5; a atualização não conta) e vale 15; S1 com S2 só passa de 59 com S4, S6 ou S9, e S1 com S3 ou S7 continua passando. O golpe tipo NGate recém-instalado (S1 S2 S6) fica em 60, vermelho; o app legítimo antigo de fora da loja com S1, S2 e S5 fica em 55, amarelo. A `nfcOnly` recém-instalada passa a vermelha, e o ponta a ponta fica sem isca amarela. Os amarelos só com S1 ficam na #96.
- **Motor de score (SPEC-017):** `WeightedRiskScorer` soma os pesos de `RiskScoreConfig` (único arquivo de configuração), limita a 100 e aplica as regras 2 a 4; a regra 2 só troca o nível. A regra dos apps de clonagem fica no coletor de S1, na SPEC-019 (#73), antes da SPEC-018 (ADR-022).
- **Runtime version:** Android 8.0 (API 26) ou superior; compileSdk 37 e targetSdk 36 (separados desde a SPEC-003, ADR-013). Kotlin 2.4.21, AGP 9.3.3 (Kotlin embutido nos módulos Android), JDK 21 (toolchain, daemon do Gradle e CI).

## Problem
- Golpistas entram em contato por SMS, WhatsApp ou ligação, se passando por banco ou operadora de cartão.
- A vítima instala um APK fora da loja oficial ("proteção do cartão", "atualização de segurança").
- O app pede para encostar o cartão físico no celular e digitar a senha, lê o cartão por NFC e retransmite os comandos pela internet.
- O celular do comparsa emula o cartão (HCE) em uma maquininha ou caixa eletrônico e paga ou saca.
- Variações cobertas: app que pede para virar o app de pagamento por aproximação padrão; app que usa acessibilidade ou sobreposição de tela para controlar o aparelho.

## Objectives
- Detectar apps de risco já instalados (F1).
- Demonstrar o risco com o cartão do próprio usuário (F2).
- Vigiar novas instalações e trocas do app de pagamento padrão (F3).
- Orientar quem já caiu no golpe (F4).
- Ensinar que nenhum banco pede para encostar o cartão no celular.

## Personas
- **Usuário comum:** pessoa sem conhecimento técnico, no Brasil. Precisa de português simples, frases curtas, sem jargão (sem "HCE", "APDU" na interface).
- **Vítima em potencial ou recente:** quem suspeita que caiu no golpe e precisa de um passo a passo que funcione sem internet.
- Futuro, fora do MVP: bancos que integrariam um SDK com `core-domain` e `core-detection` (seção 14 da especificação).

## Main Flows
1. **Varredura (F1, planned):** ao abrir o app ou em "Verificar agora", `ScanDevice` pede o inventário ao `AppInventory`, cada `SignalCollector` devolve os sinais, o `RiskScorer` calcula score e nível, o resultado é gravado como nova varredura e comparado com a anterior, e a interface observa o repositório. T2 mostra o semáforo; T3 lista amarelos e vermelhos (verdes recolhidos); T4 explica cada sinal e oferece desinstalar, ver no sistema, marcar como confiável.
2. **Teste do cartão (F2, planned):** T5 explica e pede confirmação; T6 liga o modo leitor NFC só enquanto visível, lê o cartão EMV e mostra bandeira/nome da aplicação, 4 últimos dígitos e validade, mais a mensagem educativa. Nada é gravado; dados descartados ao sair da tela.
3. **Vigia (F3, planned):** `PeriodicWorkRequest` (padrão 6 h) refaz a varredura, compara com a última gravada, notifica app novo/atualizado amarelo ou vermelho e troca do pagamento padrão; tocar na notificação abre T4. Receptor de instalação em tempo de execução só como complemento enquanto o app está aberto.
4. **Emergência (F4, planned):** botão "Acho que caí em um golpe" sempre visível em T2; T7 com lista marcável e atalhos para as telas do sistema de NFC e de apps instalados.
5. **Onboarding e configurações (planned):** T1 com três páginas (o golpe, o que o app faz, permissão de notificação); T8 com vigia, intervalo, apps confiáveis, privacidade, versão; T9 com histórico de alertas.

## Available Endpoints
Não se aplica: sem backend e sem API HTTP. As telas T1–T9 estão em `project-reference.md` §4.

## Constraints
- **Privacidade:** o app não declara `INTERNET`; sem backend, cadastro, login, telemetria ou anúncios.
- **Dados de cartão:** nunca persistidos nem logados; só em memória; tela do teste marcada como segura contra captura; número mascarado já no `core-nfc`.
- **Limites do Android:** um app não consegue observar nem bloquear o uso de NFC por outro app, nem medir se uma leitura está sendo retransmitida. A defesa é por perfil estático do app instalado e por educação.
- **Fora do modelo de ameaça:** malware bancário sem relação com NFC, phishing por site, golpes de Pix, aparelhos com root ou comprometidos.
- **Fora do escopo do MVP:** iOS; alerta em tempo real pelo app em primeiro plano; bloqueio ou desinstalação automática; análise de código de APK, assinaturas de malware ou serviços de reputação; SDK para bancos.
- **Desempenho:** varredura de 300 apps em até 5 s; abertura a frio em até 2 s; leitura do cartão em até 3 s.
- **Bateria:** vigia via agendador do sistema, sem serviço permanente em primeiro plano.
- **Compatibilidade:** API 26+; aparelho sem NFC usa F1, F3 e F4 normalmente (`uses-feature` NFC com `required=false`).
- **Acessibilidade:** TalkBack, contraste AA, fonte escalável; nível de risco sempre por cor + ícone + texto.
- **Loja:** `QUERY_ALL_PACKAGES` é restrita na Play Store e exige declaração como app de segurança.
- **Testabilidade:** lógica de score sem classes do Android; cobertura mínima de 80% de linhas no domínio, exigida pelo Kover no `./gradlew build` e no CI desde a SPEC-002.
- **Transparência:** código aberto, regras de score documentadas no repositório. Licença: em aberto.
- **Processo:** 8 etapas e 38 specs (SPEC-000 a SPEC-074, issues #1 a #38); uma branch e um PR por spec. Quando a spec tiver batches (acima de 500 linhas de código e testes), um PR por batch, com o ID da spec e o `BATCH-NN` no título; só o PR do último batch leva `Closes #N`.

## Dependencies
Ver `project-reference.md` §8. Versões: só em `gradle/libs.versions.toml`. Já no catálogo: AGP 9.3.3, Kotlin 2.4.21, ktlint-gradle 14.2.0 (motor 1.8.0), detekt 1.23.8, Kover 0.9.11, JUnit 5.14.4 e JUnit 4.13.2; desde a SPEC-004, KSP 2.3.14, Hilt 2.60.1, Room 2.8.5 e DataStore 1.3.0; desde a SPEC-011, `kotlinx-coroutines-core` 1.11.0 (`api` no `core-detection`). As demais bibliotecas de produção entram nas specs que as usam.

## Open Decisions (especificação, seção 13)
- Nome de exibição do app em português. (O identificador do pacote foi decidido na SPEC-001: ADR-011.)
- Licença do código.
- Lista inicial de bancos e carteiras na versão 1.0: decidida no ADR-020 (SPEC-015), com 6 carteiras e 29 apps de 14 instituições.
- Publicar na Play Store já na 1.0 ou só depois de validar com usuários.
- API do pagamento padrão no Android 15+ (papel de carteira): decidida no ADR-021 (SPEC-016). `isDefaultServiceForCategory` responde pelo papel de carteira da API 35 em diante; conferido no A54 (Android 17) na SPEC-022: o dono do papel é um pacote de sistema, fora do inventário.
