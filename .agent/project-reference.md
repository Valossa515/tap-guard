# Project Reference

> **Gerado pelo `@bootstrap` em 2026-11-16.** Fonte única: `docs/especificacao.md` (versão de 13/11/2026). Ainda não há código no repositório: tudo o que a especificação descreve está marcado como **(planned)**. Seções que só o código pode responder estão marcadas `TODO: no code yet`.

---

## 1. Project Overview

| Field | Value |
|-------|-------|
| **Name** | `tap-guard` (repositório). Nome de exibição em português: em aberto (especificação, seção 13) |
| **Application id** | `app`: `io.github.valossa515.tapguard`; `decoy-app`: base `io.github.valossa515.tapguard.decoy` (ADR-011), com sufixo por variante: `…decoy.nfconly`, `…decoy.hce`, `…decoy.hcedisabled`, `…decoy.full`, `…decoy.lookalike` (ADR-024) |
| **Description** | App Android que avisa o usuário comum quando há no aparelho um app com o perfil dos usados em golpes de retransmissão de cartão por NFC, e ensina por que nenhum banco pede para encostar o cartão no celular |
| **Type** | App Android (sem backend). Projeto Gradle desde a SPEC-001; desde a SPEC-003 o app abre, com tema, componente de nível e nove telas vazias; desde a SPEC-004 tem Hilt, banco Room e DataStore (infraestrutura, sem regra); desde a SPEC-010, os modelos e contratos do domínio no `core-domain` (sem implementação); desde a SPEC-018 (concluída), a varredura completa (inventário, nove coletores, motor, gravação com retenção) ligada no Hilt do `app`, ainda sem tela |
| **Stack** | Kotlin, Jetpack Compose, Material 3, Navigation Compose, corrotinas e Flow, Hilt, Room, DataStore, WorkManager **(planned)** |
| **Build tool** | Gradle 9.7.0 (wrapper) com Kotlin DSL e catálogo de versões (`gradle/libs.versions.toml`), monorepo de seis módulos. Sem `build-logic` nem plugins de convenção: cada módulo declara a própria configuração |
| **Runtime version** | `minSdk` 26 (Android 8.0), `targetSdk` 36, `compileSdk` 37 (ADR-013). Kotlin 2.4.21, AGP 9.3.3 (Kotlin embutido nos módulos Android), JDK 21 (toolchain de todos os módulos, daemon do Gradle e CI) |
| **Source root** | `<módulo>/src/main/kotlin`. Com código: `app` (pacote `io.github.valossa515.tapguard`), `core-data` (pacote `io.github.valossa515.tapguard.core.data`), `core-domain` (pacote `io.github.valossa515.tapguard.core.domain`) `core-detection` (pacote `io.github.valossa515.tapguard.core.detection`, desde a SPEC-011) e `decoy-app` (pacote `io.github.valossa515.tapguard.decoy`, desde a SPEC-020; recursos e testes também em `src/<variante>` e `src/test<Variante>`). Ainda vazio: `core-nfc` |
| **Test root** | `<módulo>/src/test/kotlin`: teste de fumaça por módulo; no `app`, testes Robolectric da T2 (`HomeContent`, `HomeViewModel`, data e `toUi()`), de navegação sem Hilt (T2 falsa pelo `homeScreen`), níveis, tema, cores, manifesto, grafo do Hilt e varredura ponta a ponta (SPEC-018 e SPEC-030); `app/src/androidTest/kotlin` (SPEC-022): `HiltTestRunner`, a varredura real das iscas (`DecoyScanTest`), os casos de HCE desligado (`HceCasesTest`), o S4 pela chave (`FullAccessibilityScanTest`) e os testes só de aparelho (`DeviceScanTest`, fora do CI), por `.github/scripts/ponta-a-ponta.sh`; no `core-data`, DAOs, migração, preferências, repositório de varreduras e Hilt; no `core-domain`, modelos e máscara de sinais (JUnit 5, sem teste de fumaça); no `core-detection`, inventário de apps nas APIs 26, 28, 30, 33 e 36 e manifesto da biblioteca (Robolectric, sem teste de fumaça) |

### Problem & Purpose
- Golpistas convencem a vítima a instalar um APK fora da loja, encostar o cartão no celular e digitar a senha. O app retransmite o cartão para um comparsa, que paga ou saca.
- Público: pessoas sem conhecimento técnico, foco no Brasil, português simples, sem jargão.
- Princípio de confiança: tudo roda no aparelho; sem backend, sem cadastro, sem envio de dados.

### Key Flows (planned)
1. **F1 Varredura de apps:** lista os apps instalados que não são do sistema, coleta os sinais S1–S9, calcula score e nível (verde/amarelo/vermelho).
2. **F2 Teste do cartão:** o usuário encosta o próprio cartão EMV e vê que dados saem por aproximação (só bandeira/nome da aplicação, 4 últimos dígitos e validade).
3. **F3 Vigia em segundo plano:** varredura periódica (padrão 6 h) via WorkManager; notifica app de risco novo/atualizado e troca do app de pagamento padrão.
4. **F4 Emergência:** passo a passo marcável para quem suspeita que caiu no golpe, funciona sem internet.
5. Onboarding de três telas e configurações.

---

## 2. Architecture (planned)

- **Style:** monorepo Gradle multimódulo; lógica de detecção isolada em módulos sem interface gráfica (para virar SDK depois sem reescrita). Dentro do `app`: camadas Interface → Domínio (casos de uso dos `core-*`) → Dados (repositórios do `core-data`).
- **Packaging:** por módulo de capacidade (`core-domain`, `core-detection`, `core-nfc`, `core-data`). Pacotes por assunto dentro de cada módulo: `core-domain` em `inventory`, `signal`, `risk`, `scan` e `card` (SPEC-010); `core-data` em `database`, `database.entity`, `database.dao`, `settings`, `di` (SPEC-004) e `repository` (SPEC-018); `app` em `navigation`, `ui.components`, `ui.theme` e uma pasta por tela.
- **Base package / application id:** `io.github.valossa515.tapguard` (decidido na SPEC-001, ADR-011). Namespaces: `…tapguard.core.domain`, `.core.detection`, `.core.nfc`, `.core.data`; `app` = `io.github.valossa515.tapguard`; `decoy-app` = `io.github.valossa515.tapguard.decoy` (namespace e applicationId base; cada variante instala com sufixo: `.nfconly`, `.hce`, `.hcedisabled`, `.full`, `.lookalike`; ADR-024).

### Layer Map

| Layer | Módulo | Responsibility |
|-------|--------|----------------|
| Interface | `app` | Telas em Compose, um ViewModel por tela, estado exposto como fluxo imutável, navegação, vigia agendada, notificações, injeção de dependências |
| Domínio | `core-domain` (Kotlin puro) | Modelos (app, sinal, score, nível), motor de score, interfaces dos coletores |
| Adaptadores de plataforma | `core-detection`, `core-nfc` | Coletores de sinais sobre as APIs do Android e caso de uso de varredura; leitura EMV e parser TLV |
| Dados | `core-data` | Banco local (Room), preferências (DataStore), repositórios, histórico |
| Alvo de teste | `decoy-app` | App isca inofensivo com o perfil de um app de golpe; variantes `nfcOnly` (S1 e S2, amarela; com o S6 da instalação, vermelha em 60 desde a SPEC-023) e `hce` (S1, S2 e S3, vermelha) desde a SPEC-020; `hceDisabled` (o serviço de HCE desligado no manifesto; S1, S2 e S3, vermelha) e `full` (HCE, acessibilidade que não faz nada, sobreposição e SMS só declarados; S1, S2, S3, S5 e S8, vermelha; S4 com a acessibilidade ligada à mão) e `lookalike` ("Banco Tap Guard Teste", parecido com o banco fictício "Tap Guard Teste" que só o debug do `app` conhece; S1, S2 e S9, vermelha no debug; S1 e S2, amarela no release, vermelha em 60 com o S6 da instalação desde a SPEC-023) desde a SPEC-021 (concluída) |

### External Integrations

Nenhuma integração de rede: o app **não declara `INTERNET`** (RNF-01). Integrações apenas com APIs do sistema Android:

| System | Protocol | Purpose |
|--------|----------|---------|
| `PackageManager` | API Android | Inventário de apps, permissões, serviços, origem da instalação, datas |
| `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` | API Android | S4 — serviços de acessibilidade que o usuário ligou (ADR-019; substitui o `AccessibilityManager`) |
| `CardEmulation` | API Android | S7 — app de pagamento padrão: `isDefaultServiceForCategory(componente, CATEGORY_PAYMENT)` por serviço de HCE ligado e exportado, no inventário. Até a API 34, o componente escolhido nas configurações de NFC; da 35 em diante, com o papel de carteira, todo serviço registrado do dono do papel (ADR-021) |
| `NfcAdapter` / `IsoDep` | NFC modo leitor | F2 — leitura EMV (PPSE, SELECT, GPO, READ RECORD) |
| WorkManager | API Android | F3 — varredura periódica |
| Notificações | API Android | F3 — alertas |
| Telas do sistema | Intents | Desinstalação, informações do app, configurações de NFC, apps instalados |

---

## 3. Module & Class Map

### Contratos do domínio (SPEC-010, especificação seção 7)

Interfaces no `core-domain` desde a SPEC-010; as implementações são das specs indicadas **(planned)**.

| Interface | Módulo | Responsibility |
|-----------|--------|----------------|
| `AppInventory` | `core-domain` (`inventory`) / `core-detection` (`PackageManagerAppInventory`, SPEC-011) | `suspend fun installedApps(): List<InstalledApp>` — inventário; não devolve apps do sistema (regra 1) nem o próprio app |
| `SignalCollector` | `core-domain` (`signal`) / `core-detection` (`InstallSourceCollector`, SPEC-012; `NfcPermissionCollector` e `CardEmulationServiceCollector`, SPEC-013; `OverlayPermissionCollector`, `SmsPermissionCollector`, `RecentInstallCollector` (renomeado na SPEC-023) e `EnabledAccessibilityServiceCollector`, SPEC-014; `BankLookalikeCollector`, SPEC-015; `DefaultPaymentAppCollector`, SPEC-016) | `suspend fun collect(app: InstalledApp): Set<Signal>` — sinais de um app |
| `RiskScorer` | `core-domain` (`risk`) / `WeightedRiskScorer` (impl., SPEC-017) | `fun score(app: InstalledApp, signals: Set<Signal>, ctx: ScoringContext): RiskResult` — score e nível, domínio puro. Pesos, tetos e faixas em `RiskScoreConfig` (`internal`); regras 2 a 4 na ordem da §5, com a regra 2 só no nível (ADR-022) |
| `ScanDevice` | `core-domain` (`scan`) / `core-detection` (`DefaultScanDevice`, SPEC-018 BATCH-03) | `suspend operator fun invoke(trigger: ScanTrigger): ScanReport` — orquestra a varredura: inventário, confiáveis, coletores em sequência e motor no dispatcher injetado, fim limitado ao início, gravação uma vez (ADR-023) |
| `TrustedAppRepository` | `core-domain` (`risk`) / `core-data` (`RoomTrustedAppRepository`, SPEC-018 BATCH-02) | `suspend fun trustedPackages(): Set<String>` — pacotes de `user_decision` com `decision = 'TRUSTED'` (regra 2); marcar e desfazer na SPEC-033 |
| `ScanRepository` | `core-domain` (`scan`) / `core-data` (`RoomScanRepository`, SPEC-018 BATCH-01) | `suspend fun save(report: ScanReport)` — grava `scan_run` e os `app_snapshot` e aplica a retenção numa transação (ADR-023) |
| `ScanSummaryRepository` | `core-data` (`repository`; porta do próprio `core-data`, não do domínio) / `RoomScanRepository` (SPEC-030 BATCH-01) | `fun observeLatest(): Flow<ScanSummary?>` — resumo da última varredura terminada pelo maior `id`, emitido de novo a cada gravação (ADR-025) |
| `ScanResultRepository` | `core-data` (`repository`; porta do próprio `core-data`) / `RoomScanRepository` (SPEC-031 BATCH-01) | `fun observeLatestResult(): Flow<ScanResult?>` — os apps da mesma varredura, lidos numa `@Transaction` com a `@Relation` `ScanRunWithApps`; `null` sem varredura, vazio sem apps (ADR-027) |
| `CardReader` | `core-domain` (`card`) / `core-nfc` (impl., SPEC-041) | `suspend fun read(tag: NfcTagHandle): CardReadResult` — leitura do cartão |

### Modelos do domínio (SPEC-010)

Imutáveis: data classes só com `val`. Os modelos com coleção (`InstalledApp`, `RiskResult`, `ScoringContext`, `ScanReport`) têm construtor e `copy()` privados e uma fábrica com o mesmo nome que copia as coleções para coleções não modificáveis (nem por cast). Detalhes no ADR-015.

| Tipo | Pacote | Forma |
|------|--------|-------|
| `InstalledApp` | `inventory` | `packageName`, `label`, `versionCode: Long`, `installerPackageName: String?`, `firstInstallTime: Instant`, `lastUpdateTime: Instant`, `requestedPermissions: Set<String>`, `services: Set<String>` (nomes de classe), `cardEmulationServices: Set<String>` (nomes de classe dos serviços de HCE, SPEC-013), `enabledAccessibilityServices: Set<String>` (nomes de classe dos serviços de acessibilidade ligados, SPEC-014), `defaultPaymentServices: Set<String>` (nomes de classe dos serviços de HCE que o sistema diz serem o padrão de pagamento, parte de `cardEmulationServices`, SPEC-016). Sem campo de app do sistema |
| `Signal` | `signal` | Enum com `bit`: `UNTRUSTED_INSTALL_SOURCE` (S1, bit 0), `NFC_PERMISSION` (S2), `CARD_EMULATION_SERVICE` (S3), `ACCESSIBILITY_SERVICE_ENABLED` (S4), `OVERLAY_PERMISSION` (S5), `RECENTLY_INSTALLED` (S6; antes da SPEC-023, `RECENTLY_INSTALLED_OR_UPDATED`), `UNKNOWN_DEFAULT_PAYMENT_APP` (S7), `SMS_PERMISSION` (S8), `BANK_LOOKALIKE` (S9, bit 8). Sem peso |
| `toBitMask()` / `signalsFromBitMask()` | `signal` (`SignalBitMask.kt`) | Conjunto ↔ máscara de `app_snapshot.signals`; máscara negativa ou com bit acima do 8 lança `IllegalArgumentException` |
| `RiskLevel` | `risk` | `GREEN`, `YELLOW`, `RED`, em ordem crescente de gravidade; a faixa de cada nível fica em `RiskScoreConfig.levelFor` (SPEC-017) |
| `RiskResult` | `risk` | `score` (0 a 100, senão `IllegalArgumentException`), `level`, `signals: Set<Signal>`; nível não conferido contra o score (regra 2) |
| `ScoringContext` | `risk` | `trustedPackages: Set<String>` (apps marcados como confiáveis) |
| `ScanTrigger` | `scan` | `MANUAL`, `APP_OPEN`, `PERIODIC` |
| `ScannedApp` | `scan` | `app: InstalledApp`, `risk: RiskResult` |
| `ScanReport` | `scan` | `trigger`, `startedAt`, `finishedAt` (não anterior a `startedAt`), `apps: List<ScannedApp>`; sem id e sem contagens |
| `ScanSummary` | `scan` | `finishedAt`, `greenCount`, `yellowCount`, `redCount` (negativo lança `IllegalArgumentException`) e `worstLevel` (vermelho se algum vermelho, senão amarelo se algum amarelo, senão verde); SPEC-030, ADR-025 |
| `ResultApp` | `scan` | pacote, nome gravado e `RiskResult`; SPEC-031, ADR-027 |
| `ScanResult` | `scan` | `alerts` (amarelos e vermelhos, score decrescente) e `greens` (ordem alfabética); desempate pelo nome sem caixa e sem acento, pelo nome gravado e pelo pacote; pacote repetido lança `IllegalArgumentException`; SPEC-031, ADR-027 |
| `NfcTagHandle` | `card` | Interface sem membros: o `core-nfc` embrulha a `Tag` do Android (SPEC-041) |
| `LastFourDigits` | `card` | Value class: exatamente quatro dígitos ASCII; `toString()` mascarado |
| `CardReadResult` | `card` | `Success(applicationLabel, lastFourDigits: LastFourDigits, expiry: YearMonth)` com `toString()` mascarado, `UnsupportedCard`, `ReadInterrupted`. Sem campo para o número completo |

### Detecção (SPEC-011 a SPEC-014)

| Classe / arquivo | Pacote | Responsibility |
|------------------|--------|----------------|
| `PackageManagerAppInventory(context, ioDispatcher)` | `core.detection.inventory` | `AppInventory` sobre o `PackageManager`, o `Settings.Secure` e o `CardEmulation`, em cinco etapas: lista leve (sem apps com `FLAG_SYSTEM` ou `FLAG_UPDATED_SYSTEM_APP` e sem o próprio pacote), uma consulta de serviços de HCE por varredura (ação `HOST_APDU_SERVICE` com `MATCH_DISABLED_COMPONENTS`, só os que exigem `BIND_NFC_SERVICE`; ADR-018), uma leitura de `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (separada por `ComponentName.unflattenFromString`, agrupada por pacote; ADR-019), o pagamento padrão (segunda consulta de HCE sem `MATCH_DISABLED_COMPONENTS` para os ligados; `isDefaultServiceForCategory` com `CATEGORY_PAYMENT` para os exportados de apps de usuário; sem NFC, sem HCE ou com o serviço NFC morto, vazio; ADR-021) e detalhe por app (permissões, serviços inclusive desligados, instalador). `ensureActive()` a cada app; app desinstalado no meio é pulado; outros erros do sistema são propagados, inclusive a `SecurityException` sem `android.permission.NFC`. Guarda o `PackageManager`, o `ContentResolver`, o nome do próprio pacote e o `Context` da aplicação |
| `PackageManagerVersionCompat.kt` | `core.detection` | Funções `internal` com os ramos por versão: lista e detalhe com `PackageInfoFlags` e consulta de serviços com `ResolveInfoFlags` (API 33+), instalador por `getInstallSourceInfo().installingPackageName` (API 30+), código de versão longo (API 28+). Único arquivo de produção com `@Suppress("DEPRECATION")` (ADR-016) |
| `InstallSourceCollector(trustedInstallers, knownBankPackages, knownCloneApps)` | `core.detection.signal` | Sem S1 quando o instalador está nas lojas OU (pacote está nos bancos E instalador está nos clonadores). Instalador nulo e todos os demais casos geram S1. Três conjuntos obrigatórios, sem padrão e copiados separadamente; comparação exata; sem API do Android (ADR-017, SPEC-019) |
| `TrustedStores.packageNames` | `core.detection.signal` | Lista padrão de lojas confiáveis, 11 pacotes, que não pode ser alterada: Google Play, Galaxy Store, Xiaomi GetApps (`com.xiaomi.mipicks`, `com.xiaomi.market`), OPPO App Market (`com.heytap.market`, `com.oppo.market`), vivo V-Appstore, HONOR App Market, Palm Store, Huawei AppGallery, Amazon Appstore. Quem usa o SDK amplia ou reduz com `+` e `-` |
| `KnownCloneApps.packageNames` | `core.detection.signal` | Sete clonadores conhecidos; conjunto público não modificável inclusive por cast, com fonte por entrada. Só dispensa S1 junto com pacote de banco (SPEC-019, ADR-017) |
| `KnownWallets.packageNames` | `core.detection.signal` | Carteiras conhecidas para o S7 (SPEC-016), 6 pacotes, que não podem ser alterados: Carteira do Google, Samsung Wallet e os apps de banco com Pix por aproximação no próprio app (Nubank, Itaú, Banco do Brasil, Inter). Quem usa o SDK amplia ou reduz com `+` e `-` (ADR-020) |
| `KnownBankApp(displayName, packageName)` | `core.detection.signal` | Um app de banco conhecido, ou um apelido dele, para o S9. `data class` sem coleção; nome ou pacote em branco lança `IllegalArgumentException` (ADR-020) |
| `KnownBanks.apps` | `core.detection.signal` | Bancos conhecidos para o S9 e pacotes da exceção de S1: 29 entradas (26 pacotes) das 14 instituições com mais clientes no ranking do Banco Central (dez/2025), com os apps oficiais delas. Não pode ser alterada; quem usa o SDK amplia ou reduz com `+` e `-` (ADR-020) |
| `NfcPermissionCollector()` | `core.detection.signal` | Sinal S2: `NFC_PERMISSION` quando `requestedPermissions` contém `android.permission.NFC` (comparação exata). As permissões relacionadas não contam. Sem API do Android (ADR-018) |
| `CardEmulationServiceCollector()` | `core.detection.signal` | Sinal S3: `CARD_EMULATION_SERVICE` quando `cardEmulationServices` não está vazio. Não depende do S2. Sem API do Android (ADR-018) |
| `DefaultPaymentAppCollector(knownWallets)` | `core.detection.signal` | Sinal S7: `UNKNOWN_DEFAULT_PAYMENT_APP` quando `defaultPaymentServices` não está vazio e o pacote não está no conjunto (comparação exata; conjunto obrigatório e copiado; lista padrão `KnownWallets.packageNames`). Sem API do Android (ADR-021) |
| `OverlayPermissionCollector()` | `core.detection.signal` | Sinal S5: `OVERLAY_PERMISSION` quando `requestedPermissions` contém `android.permission.SYSTEM_ALERT_WINDOW` (comparação exata). Vale a permissão declarada, não a concedida. Sem API do Android (ADR-019) |
| `SmsPermissionCollector()` | `core.detection.signal` | Sinal S8: `SMS_PERMISSION` quando `requestedPermissions` contém `android.permission.READ_SMS` ou `android.permission.RECEIVE_SMS` (comparação exata). As outras permissões de SMS não contam. Sem API do Android (ADR-019) |
| `EnabledAccessibilityServiceCollector()` | `core.detection.signal` | Sinal S4: `ACCESSIBILITY_SERVICE_ENABLED` quando `enabledAccessibilityServices` não está vazio. Serviço só declarado não conta. Sem API do Android (ADR-019) |
| `RecentInstallCollector(clock)` | `core.detection.signal` | Sinal S6: `RECENTLY_INSTALLED` quando `firstInstallTime` não é anterior ao agora do `Clock` menos 7 dias; a atualização não conta (SPEC-023, ADR-026). Limite inclusivo; futuro conta. `Clock` obrigatório no construtor; sem API do Android (ADR-019) |

API pública do `core-detection` (dezesseis classes): `PackageManagerAppInventory`, `InstallSourceCollector`, `TrustedStores`, `NfcPermissionCollector`, `CardEmulationServiceCollector`, `OverlayPermissionCollector`, `SmsPermissionCollector`, `RecentInstallCollector`, `EnabledAccessibilityServiceCollector`, `KnownWallets`, `KnownBankApp`, `KnownBanks`, `BankLookalikeCollector`, `DefaultPaymentAppCollector`, `KnownCloneApps` e `DefaultScanDevice` (SPEC-018).

A SPEC-018 monta os três conjuntos no Hilt do `app`: `TrustedStores.packageNames`, `KnownBanks.apps.map { it.packageName }.toSet()` e `KnownCloneApps.packageNames`. O mapeamento deduplica as 29 entradas em 26 pacotes; a cópia defensiva continua sendo feita pelo coletor. Bancos vazios ou clonadores vazios desligam somente a exceção; lojas vazias ainda permitem banco com clonador; todos vazios geram S1 para qualquer app.

### App (SPEC-003)

| Classe / função | Pacote | Responsibility |
|-----------------|--------|----------------|
| `MainActivity` | raiz | Única Activity exportada, `@AndroidEntryPoint` (SPEC-030); `setContent { TapGuardTheme { Surface { TapGuardNavHost() } } }` |
| `OnboardingRoute` … `AlertHistoryRoute`, `AppDetailRoute(packageName)` | `navigation` | Rotas `@Serializable`, uma por tela |
| `TapGuardNavHost` | `navigation` | Grafo provisório da seção 10; único lugar que conhece o `NavController`; a T2 vem do parâmetro `homeScreen`, cujo padrão é a `HomeScreen` com estado (SPEC-030) |
| `TapGuardTheme` | `ui/theme` | Material 3 com paleta fixa clara/escura, sem cores dinâmicas |
| `RiskLevelUi`, `RiskLevel.toUi()` | `ui/components` | `GREEN`, `YELLOW`, `RED`; tipo da interface, ligado ao `RiskLevel` do domínio um para um pelo `toUi()` (SPEC-030), sem regra |
| `riskLevelColors` | `ui/components` | Função pura: fundo e conteúdo de cada nível, em claro e escuro |
| `RiskLevelIndicator` | `ui/components` | Nível com cor, ícone e frase exata (RNF-06) |
| `RiskLevelBadge` | `ui/components` | Selo do nível na linha da T3 (SPEC-031): cor, ícone sem descrição e texto curto ("Perfil de golpe", "Merece atenção", "Nada suspeito"), que é o que o leitor de tela lê |
| `Signal.labelRes()` | `ui/components` | Rótulo curto de cada sinal (SPEC-031), juntado nos motivos da T3; "pode" só nos sinais de declaração ou de permissão (S2, S3, S5 e S8) |
| `Signal.explanationRes()` | `ui/components` | Explicação de cada sinal na T4 (SPEC-032, RF-106): duas frases curtas num recurso só, o que o app pode fazer (ou o fato) e por que isso importa num golpe; textos aprovados pelo usuário |
| `InstalledPackageChecker` | `ui/appdetail` | `fun interface` (SPEC-032): `suspend fun isInstalled(packageName): Boolean`. Implementação: `PackageManagerInstalledPackageChecker(context, ioDispatcher)`, que lê `getApplicationEnabledSetting` no `@IoDispatcher` e só converte a `IllegalArgumentException` do pacote ausente em `false`; ligada pelo `InstalledPackageModule` (`@Binds`, sem escopo) |
| `uninstallIntent`, `appInfoIntent`, `Context.startSystemScreen` | `ui/appdetail` (`SystemScreens.kt`, `internal`) | Telas do sistema da T4 (SPEC-032, ADR-028): `ACTION_DELETE` e `ACTION_APPLICATION_DETAILS_SETTINGS`, as duas com `package:<pacote>`; sem a tela, um aviso curto ("Não foi possível abrir essa tela neste celular.") e o app não fecha. Pede `android.permission.REQUEST_DELETE_PACKAGES` no manifesto do `app` |
| `{Feature}Screen` (8) | `ui/<tela>` | Telas vazias: título e botões de saída (a T2 tem dados desde a SPEC-030; ver abaixo) |

### Persistência e injeção (SPEC-004)

| Classe | Pacote | Responsibility |
|--------|--------|----------------|
| `TapGuardDatabase` | `core.data.database` | Room versão 1, arquivo `tapguard.db`, quatro tabelas |
| `ScanRunEntity`, `AppSnapshotEntity`, `UserDecisionEntity`, `AlertEventEntity` | `core.data.database.entity` | Formas de persistência da seção 9 (sem modelo de domínio ainda) |
| `ScanRunDao`, `AppSnapshotDao`, `UserDecisionDao`, `AlertEventDao` | `core.data.database.dao` | Só inserir e ler |
| `SettingsDataSource` | `core.data.settings` | As quatro preferências com padrões, sobre o DataStore `settings` |
| `DataModule` | `core.data.di` | Hilt: banco e DataStore únicos, e cada DAO |
| `TapGuardApplication` | `app` (raiz) | `@HiltAndroidApp` |
| `DispatchersModule`, `ClockModule`, `InventoryModule`, `DetectionModule`, `@IoDispatcher`, `@DefaultDispatcher` | `app` (`di`) | Hilt da detecção (SPEC-018 BATCH-04, ADR-023): dispatchers por qualificador, `Clock.systemUTC()`, `PackageManagerAppInventory`, os nove coletores montados (os conjuntos do S1 dentro do provider) e o `DefaultScanDevice` |

### Demais classes (ViewModels, repositórios, DAOs, workers, receptores)

| Classe / função | Pacote | Responsibility |
|-----------------|--------|----------------|
| `HomeViewModel` | `app` (`ui/home`) | T2 (SPEC-030, ADR-025): `StateFlow<HomeUiState>` com `Loading`, `Empty`, `Content` e `Error`; varre `APP_OPEN` na criação e `MANUAL` pelo botão, uma por vez; observa o `ScanSummaryRepository` |
| `HomeScreen`, `HomeContent`, `HomeNavigation` | `app` (`ui/home`) | A T2 com estado (`hiltViewModel()`, pelo padrão do `homeScreen` do `TapGuardNavHost`; o outro é o da T3), a T2 sem estado e as quatro saídas |
| `ScanResultContent`, `ScanResultRow` | `app` (`ui/scanresult`) | A T3 sem estado (SPEC-031 BATCH-05): carregando, vazio, erro com "Tentar de novo" e o conteúdo num `LazyColumn` (os alertas por cima e a lista recolhida dos verdes); a linha sem estado (BATCH-04), com o ícone pelo `AppIcon` (BATCH-06) |
| `ScanResultScreen` | `app` (`ui/scanresult`) | A T3 com estado (SPEC-031 BATCH-06): `hiltViewModel()` (o segundo do app, pelo padrão do `scanResultScreen` do `TapGuardNavHost`) e `collectAsStateWithLifecycle`; o toque numa linha abre a T4 com o pacote |
| `AppIcon` | `app` (`ui/components`) | O ícone de um app em 40 dp, pedido ao `AppIconLoader` só quando a linha é composta; o quadrado neutro enquanto carrega e com `null` (SPEC-031 BATCH-06) |

Workers e receptores: TODO: no code yet.

---

## 4. Available Endpoints

Não se aplica: o app não tem backend nem API HTTP (especificação, seções 1 e 3).

### Telas (especificação seção 10; vazias e com navegação provisória desde a SPEC-003; a T2 com dados desde a SPEC-030)

| ID | Tela | Rota | Sai para |
|----|------|------|----------|
| T1 | Onboarding (título "Boas-vindas") | `OnboardingRoute` | T2 (sai da pilha) |
| T2 | Início (semáforo, contagens, data e "Verificar agora"; SPEC-030) | `HomeRoute` | T3 (por "Ver apps", só com resultado), T5, T7, T8 |
| T3 | Resultado | `ScanResultRoute` | T4 |
| T4 | Detalhe do app | `AppDetailRoute(packageName)` | Telas do sistema (planned) |
| T5 | Teste do cartão: explicação | `CardTestIntroRoute` | T6 |
| T6 | Teste do cartão: leitura e resultado | `CardTestReadingRoute` | T2 existente |
| T7 | Emergência | `EmergencyRoute` | Telas do sistema (planned) |
| T8 | Configurações | `SettingsRoute` | T9 |
| T9 | Histórico de alertas | `AlertHistoryRoute` | T4 |

Começa sempre na T1, sem persistência (provisório). A T3 e a T9 abrem a T4 com o pacote provisório `io.github.valossa515.tapguard.decoy`.

---

## 5. Database Schema (especificação seção 9; versão 1 desde a SPEC-004)

### Tables (Room)

Colunas com os nomes da especificação (camelCase); datas em milissegundos (`Long`); enums como texto. `?` = opcional.

| Table | Key Columns | Notes |
|-------|-------------|-------|
| `scan_run` | `id` (`Long`, autoincremento); `startedAt`, `finishedAt?`, `trigger`, `totalApps`, `redCount`, `yellowCount` | Uma linha por varredura. Retenção: 10 varreduras mais recentes pela ordem de gravação (`id`), na transação da gravação (SPEC-018, ADR-023) |
| `app_snapshot` | chave `scanId` + `packageName`; FK `scanId` → `scan_run.id` ON DELETE CASCADE; `label`, `versionCode` (`Long`), `installer?`, `firstInstallTime`, `lastUpdateTime`, `signals` (`Int`, máscara de bits), `score` (`Int`), `level` | Estado de cada app em cada varredura |
| `user_decision` | chave `packageName`; `decision`, `decidedAt` | Apps marcados como confiáveis |
| `alert_event` | `id` (`Long`, autoincremento); `type`, `packageName?`, `versionCode?`, `level?`, `createdAt`, `readAt?` | Histórico de alertas e controle de duplicidade. Retenção: 90 dias (SPEC-053) |

Nenhum dado de cartão entra no banco nem nas preferências.

### Preferências (DataStore)

| Chave | Tipo | Padrão |
|-------|------|--------|
| `onboardingDone` | booleano | falso (decidido na SPEC-004) |
| `monitoringEnabled` | booleano | verdadeiro |
| `scanIntervalHours` | inteiro (1, 6, 12, 24) | 6 |
| `lastDefaultPaymentComponent` | texto | nulo quando nunca registrado (usado para detectar troca) |

### Enums / Status Values

| Enum | Values | Used In |
|------|--------|---------|
| Gatilho da varredura | `MANUAL`, `APP_OPEN`, `PERIODIC` | `scan_run.trigger` |
| Decisão do usuário | `TRUSTED` | `user_decision.decision` |
| Tipo de alerta | `RISKY_APP`, `DEFAULT_PAYMENT_CHANGED` | `alert_event.type` |
| Nível de risco | `GREEN`, `YELLOW`, `RED` | `app_snapshot.level`, `alert_event.level` |
| Sinais | S1–S9 | `app_snapshot.signals` (máscara de bits; S1 no bit 0 até S9 no bit 8. A ordem não muda depois de publicada. Conversão no `core-domain`, `SignalBitMask.kt`) |

Versão do schema: 1 (`core-data/schemas/io.github.valossa515.tapguard.core.data.database.TapGuardDatabase/1.json`, commitado). Arquivos: banco `tapguard.db`, preferências `settings`.
Migrações: até a primeira versão pública, a versão 1 pode mudar com o schema regerado e commitado junto; depois, cada mudança sobe a versão e traz uma `Migration` e um teste de migração (ADR-014). O CI falha se o build regerar o schema com diferença do commitado. `fallbackToDestructiveMigration()` é proibido em release.

---

## 6. Conventions Summary

Ver `conventions.md`. Resumo do que a especificação fixa:

| Concern | Choice |
|---------|--------|
| Linguagem / build | Kotlin, Gradle Kotlin DSL, catálogo de versões |
| UI | Compose + Material 3, um ViewModel por tela, estado como fluxo imutável |
| Persistência | Room (histórico), DataStore (preferências) |
| DI | Hilt |
| Segundo plano | WorkManager, sem serviço permanente em primeiro plano |
| Erros | Estados carregando / vazio / conteúdo / erro em toda tela com dados; mensagens próprias para cada falha de NFC |
| Logging | Nunca logar dados de cartão (RNF-02). Biblioteca de log: TODO: no code yet |
| Testes | JUnit 5 no `core-domain`; JUnit 4 nos módulos Android (Robolectric, instrumentados); MockK, Turbine, testes de interface do Compose |
| Qualidade | ktlint, detekt, GitHub Actions; cobertura mínima de 80% no domínio |
| Textos | Português do Brasil, em arquivo de recursos |

Estrutura real de pastas: TODO: no code yet. Padrões de nomes: ver conventions.md.

---

## 7. Domain Glossary

Ver `glossary.md`.

---

## 8. Dependencies (planned)

Todas as versões ficam em `gradle/libs.versions.toml`. Já no catálogo (SPEC-001 a SPEC-004):

| Item | Versão | Uso |
|------|--------|-----|
| Gradle (wrapper) | 9.7.0 | Build |
| Android Gradle Plugin | 9.3.3 | Módulos Android (Kotlin embutido; sem `org.jetbrains.kotlin.android`) |
| Kotlin (`org.jetbrains.kotlin.jvm`) | 2.4.21 | `core-domain` |
| JDK | 21 | Toolchain, daemon do Gradle (`gradle/gradle-daemon-jvm.properties`) e CI |
| minSdk / targetSdk / compileSdk | 26 / 36 / 37 | Módulos Android (compileSdk separado do targetSdk: ADR-013) |
| Plugins `org.jetbrains.kotlin.plugin.compose` e `.serialization` | 2.4.21 | `app` |
| Compose BOM (Material 3, `ui-test-junit4`) | 2026.09.00 | `app` |
| `androidx.activity:activity-compose` | 1.13.0 | `app` |
| `androidx.navigation:navigation-compose` | 2.10.2 | `app` (rotas tipadas) |
| Robolectric | 4.18 | Testes do `app`, do `core-data` e do `core-detection` |
| `androidx.test:core` | 1.7.0 | Testes do `app`, do `core-data` e do `core-detection` |
| KSP (`com.google.devtools.ksp`) | 2.3.14 | Room e Hilt (sem kapt) |
| Hilt (`com.google.dagger.hilt.android`, `hilt-android`, `hilt-compiler`) | 2.60.1 | `app` e `core-data` |
| Room (`androidx.room`, `room-runtime`, `room-compiler`) | 2.8.5 | `core-data` |
| DataStore Preferences | 1.3.0 | `core-data` |
| `hilt-android-testing`, `room-testing` | 2.60.1 / 2.8.5 | Testes do `core-data` |
| `kotlinx-coroutines-core` | 1.11.0 | `core-detection` como `api` (`CoroutineDispatcher` no construtor público) — SPEC-011 |
| `kotlinx-coroutines-test` | 1.11.0 | Testes do `core-data` e do `core-detection` |
| ktlint-gradle (`org.jlleitschuh.gradle.ktlint`) | 14.2.0, motor ktlint 1.8.0 | Estilo, todos os módulos |
| detekt (`io.gitlab.arturbosch.detekt`) | 1.23.8 | Análise estática, todos os módulos |
| Kover (`org.jetbrains.kotlinx.kover`) | 0.9.11 | Cobertura, só no `core-domain` (mínimo de 80% de linhas) — SPEC-002 |
| JUnit 5 (BOM) + `junit-platform-launcher` | 5.14.4 / 1.14.4 | Testes do `core-domain` |
| JUnit 4 | 4.13.2 | Testes dos módulos Android |

Ainda planejadas (versões definidas na spec que as introduzir):

| Dependency | Purpose |
|------------|---------|
| Jetpack Compose + Material 3 | Interface |
| Navigation Compose | Navegação entre T1–T9 |
| Flow | Estado (as corrotinas entraram na SPEC-011) |
| Hilt | Injeção de dependências |
| Room | Histórico de varreduras, decisões e alertas |
| DataStore | Preferências |
| WorkManager | Vigia periódica |
| JUnit 5 | Testes do `core-domain` |
| JUnit 4 + Robolectric | Testes dos módulos Android |
| MockK | Mocks |
| Turbine | Testes de Flow |
| Compose UI Test | Testes de interface |
| ktlint, detekt | Qualidade |

Actions do CI (fora do catálogo, em `.github/workflows/ci.yml`): `actions/checkout@v4`, `actions/setup-java@v4`, `gradle/actions/wrapper-validation` v6.4.1 (`8da46b5…`) `actions/upload-artifact` v7.0.2 (`cf430e0…`) e, no job "Ponta a ponta" (SPEC-022), `reactivecircus/android-emulator-runner` v2.38.0 (`a421e43…`); as três últimas por SHA. Testes instrumentados: `androidx.test:runner` 1.7.0 e `androidx.test.ext:junit` 1.3.0, no catálogo.

---

## 9. How to Run

```bash
# Pré-requisitos: JDK 21 instalado, Android SDK com a plataforma 37, local.properties com sdk.dir

# Build (compila, lint do Android, ktlint, detekt, testes e cobertura do core-domain — o mesmo que o CI)
./gradlew build

# Run (APK de debug; instala e abre no aparelho ou emulador conectado)
./gradlew :app:assembleDebug
./gradlew :app:installDebug

# Test
./gradlew test
./gradlew :core-domain:test
./gradlew :app:testDebugUnitTest   # Robolectric: T2, navegação sem Hilt, níveis, tema, cores e manifesto
./gradlew :core-detection:testDebugUnitTest   # Robolectric: inventário nas cinco APIs e manifesto da biblioteca

# Lint (ktlint + detekt)
./gradlew ktlintCheck detekt
./gradlew ktlintFormat

# Cobertura do core-domain (Kover, mínimo de 80% de linhas)
./gradlew :core-domain:koverVerify       # confere o mínimo de 80% de cobertura de linhas (também roda no build)
./gradlew :core-domain:koverHtmlReport   # relatório em core-domain/build/reports/kover/html/index.html
./gradlew :core-domain:koverXmlReport    # relatório em core-domain/build/reports/kover/report.xml
```

O CI publica o APK de debug do `app` como artefato `app-debug` em cada run do job "Build e testes". O job "Ponta a ponta" (SPEC-022) publica `e2e-reports-api-<api>` (relatório e logcat dos testes instrumentados) para cada API da matriz; ainda não é obrigatório.

O app isca é instalado com `adb install` para simular origem fora da loja (especificação, seção 11).

---

*Last updated: 2026-11-16*
