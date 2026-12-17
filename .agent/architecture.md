# Architecture

> Fonte: `docs/especificacao.md`, seções 7, 8 e 14. Nada implementado ainda: tudo **(planned)**.

## Overview
- **Style:** monorepo Gradle multimódulo com núcleo de domínio puro e adaptadores de plataforma atrás de interfaces (portas). Regra central: a lógica de detecção fica em módulos sem interface gráfica, para virar SDK depois sem reescrita.
- **Packaging strategy:** por módulo de capacidade. Pacotes internos de cada módulo: TODO: no code yet.
- **Base package:** em aberto (identificador do pacote é decisão pendente, seção 13).

## Modules (planned)

| Módulo | Tipo | Responsabilidade | Depende de |
| --- | --- | --- | --- |
| `core-domain` | Kotlin puro | Modelos (app, sinal, score, nível), motor de score, interfaces dos coletores | nada |
| `core-detection` | Biblioteca Android | Coletores de sinais sobre as APIs do Android, caso de uso de varredura | `core-domain` |
| `core-nfc` | Biblioteca Android | Leitura EMV por aproximação e parser TLV | `core-domain` |
| `core-data` | Biblioteca Android | Banco local, preferências, repositórios, histórico | `core-domain` |
| `app` | Aplicativo | Telas, navegação, vigia agendada, notificações, injeção de dependências | todos os `core-*` |
| `decoy-app` | Aplicativo de teste | App isca inofensivo com o perfil de um app de golpe | nada |

Regras de dependência:
- `core-domain` não usa nenhuma API do Android.
- Nenhuma lógica de score fora do `core-domain`.
- `core-domain` e `core-detection` não podem depender do `app` (serão o SDK para bancos).

## Layers and Responsibilities (dentro do `app`)

| Layer | Onde | Responsibility |
|-------|------|----------------|
| Interface | `app` | Telas em Compose, um ViewModel por tela, estado exposto como fluxo imutável |
| Domínio | módulos `core-*` | Casos de uso (ex.: `ScanDevice`) e motor de score |
| Dados | `core-data` | Repositórios sobre Room e DataStore |

## Module & Class Map

TODO: no code yet. Contratos definidos na especificação **(planned)**:

```kotlin
interface AppInventory { suspend fun installedApps(): List<InstalledApp> }
interface SignalCollector { suspend fun collect(app: InstalledApp): Set<Signal> }
interface RiskScorer { fun score(app: InstalledApp, signals: Set<Signal>, ctx: ScoringContext): RiskResult }
interface ScanDevice { suspend operator fun invoke(trigger: ScanTrigger): ScanReport }
interface CardReader { suspend fun read(tag: NfcTagHandle): CardReadResult }
```

Repositórios, DAOs e entidades Room ficam no `core-data` (SPEC-004 e SPEC-018). Módulos Hilt do `app` (SPEC-018 BATCH-04, `di/`): `DispatchersModule` e os qualificadores `@IoDispatcher` e `@DefaultDispatcher`, `ClockModule`, `InventoryModule`, `DetectionModule` (os nove coletores e o `DefaultScanDevice`) e, desde a SPEC-031 BATCH-02, `AppIconModule` (o `AppIconLoader` ligado ao `PackageManagerAppIconLoader`, sem escopo). **Ícones dos apps (SPEC-031, ADR-027):** lidos do `PackageManager` e desenhados no tamanho da linha no `@IoDispatcher`; o pacote desinstalado vira `null`; o cache em bytes (`CachedAppIconLoader`, 4 MiB) fica no ViewModel da T3, e não no grafo. ViewModels: `HomeViewModel` (T2, `ui/home`, SPEC-030 BATCH-02), com `StateFlow<HomeUiState>`, e `ScanResultViewModel` (T3, `ui/scanresult`, SPEC-031 BATCH-03), só de leitura: observa o `ScanResultRepository`, assina de novo no "Tentar de novo" e guarda o `CachedAppIconLoader`. Desde a SPEC-032 BATCH-02, `AppDetailViewModel` (T4, `ui/appdetail`), também só de leitura: recebe o pacote por injeção assistida (`@HiltViewModel(assistedFactory)`, ADR-028), procura o app nos alertas e nos verdes da mesma porta, assina de novo no "Tentar de novo" e confere se o pacote ainda está instalado a cada `onScreenResumed()` (o `InstalledPackageChecker`, ligado pelo `InstalledPackageModule` ao `PackageManagerInstalledPackageChecker`). Desinstalado tem prioridade sobre a varredura, e a falha da leitura sobre o desinstalado. Sem cache de ícone. Os três usam o predicado `isExpectedFailure` de `ui/ExpectedFailure.kt`. O `ClockModule` também fornece o `ZoneId` do aparelho, sem escopo, lido por `Provider`. Workers e receptores: TODO: no code yet.

## Scan Flow (planned)

1. O ViewModel chama o caso de uso `ScanDevice` (`DefaultScanDevice`, `core-detection`, SPEC-018, ADR-023). O início vem do `Clock`.
2. `ScanDevice` pede o inventário de apps ao `AppInventory`.
3. Os apps confiáveis são lidos uma vez do `TrustedAppRepository` e viram o `ScoringContext` (regra 2).
4. No dispatcher injetado, para cada app (com `ensureActive()` antes), cada `SignalCollector` devolve os sinais, um depois do outro.
5. O `RiskScorer` (domínio puro; `WeightedRiskScorer`, SPEC-017, criado dentro do `DefaultScanDevice`) calcula score e nível com os pesos de `RiskScoreConfig`.
6. O fim é o maior entre o início e o agora. O `ScanReport` é gravado uma vez pelo `ScanRepository` (insert e retenção numa transação) e devolvido. Erros e cancelamento não gravam nada pela metade.
7. A comparação com a varredura anterior é da SPEC-050. A T2 observa a última varredura terminada pelo `ScanSummaryRepository` (`core-data`) e se atualiza a cada gravação (SPEC-030, ADR-025). O `HomeViewModel` varre como `APP_OPEN` na criação e como `MANUAL` pelo botão, uma por vez. Só as falhas conhecidas viram erro, e o cancelamento é relançado. A leitura é assinada de novo no fim de cada varredura, porque o fluxo termina quando falha.

**Navegação da T2 (SPEC-030):** o `TapGuardNavHost` recebe a T2 pelo parâmetro `homeScreen: @Composable (HomeNavigation) -> Unit`. O padrão é a `HomeScreen` com estado, que tem o único `hiltViewModel()` do app (a `MainActivity` é `@AndroidEntryPoint`); o `NavHost` monta o `HomeNavigation` com as saídas para a T5, a T7, a T8 e, por "Ver apps", a T3. "Verificar agora" só varre. Os testes de navegação passam uma T2 falsa e rodam sem Hilt e sem varredura.

**Navegação da T3 (SPEC-031):** o `TapGuardNavHost` recebe também a T3 pelo parâmetro `scanResultScreen: @Composable ((String) -> Unit) -> Unit`. O padrão é a `ScanResultScreen` com estado, o segundo `hiltViewModel()` do app; o toque numa linha abre a T4 com o pacote dela (`AppDetailRoute(packageName)`). O pacote provisório só sobra na T9, até existir o histórico de alertas. Os testes de navegação passam uma T3 falsa, também sem Hilt.

No `app`, o `ScanDevice` vem do `DetectionModule` (Hilt, SPEC-018 BATCH-04): o laço roda no `@DefaultDispatcher` (`Dispatchers.Default`), o inventário no `@IoDispatcher` (`Dispatchers.IO`) e o Room no executor próprio. Um só `Clock` (`Clock.systemUTC()`) serve ao S6 e ao início e fim da varredura.

## Signal Collection (planned, especificação §8)

| Sinal | API do Android |
| --- | --- |
| Inventário | `PackageManager.getInstalledPackages` com permissões e serviços; filtrar `FLAG_SYSTEM` |
| S1 origem | O inventário lê `getInstallSourceInfo().installingPackageName` (API 30+) ou `getInstallerPackageName` (abaixo). `InstallSourceCollector(trustedInstallers, knownBankPackages, knownCloneApps)` compara exatamente os campos já lidos: loja OU (banco E clonador) dispensa S1; nulo gera S1. Três conjuntos obrigatórios e copiados; montagem no Hilt pela SPEC-018 (ADR-017, SPEC-019) |
| S2 NFC | `android.permission.NFC` em `requestedPermissions` |
| S3 HCE | `queryIntentServices` com `android.nfc.cardemulation.action.HOST_APDU_SERVICE` |
| S4 acessibilidade | `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`, lida pelo inventário uma vez por varredura (ADR-019) |
| S5 sobreposição | `SYSTEM_ALERT_WINDOW` em `requestedPermissions` |
| S6 instalação recente | `firstInstallTime` do `PackageInfo` (a atualização não conta desde a SPEC-023) |
| S7 pagamento padrão | No inventário: uma segunda consulta de HCE sem `MATCH_DISABLED_COMPONENTS` dá os serviços ligados; para os exportados de apps de usuário, `CardEmulation.isDefaultServiceForCategory` com `CATEGORY_PAYMENT` (até a API 34, o componente das configurações de NFC; da 35 em diante, o papel de carteira) → `InstalledApp.defaultPaymentServices`. `DefaultPaymentAppCollector(knownWallets)` só lê o campo. Sem NFC, sem HCE ou com o serviço NFC morto, degrada sem erro; sem a permissão `NFC`, a `SecurityException` propaga (ADR-021) |
| S8 SMS | `READ_SMS` ou `RECEIVE_SMS` em `requestedPermissions` |
| S9 imitação | `BankLookalikeCollector(knownBankApps)`: esqueleto do rótulo e variantes sem prefixos e sufixos contra os nomes de `KnownBanks.apps` (distância OSA até 0, 1 ou 2 pelo tamanho do nome); o pacote de qualquer entrada da lista tira o S9 (ADR-020) |

A SPEC-018 monta os três conjuntos no Hilt do `app`: `TrustedStores.packageNames`, `KnownBanks.apps.map { it.packageName }.toSet()` e `KnownCloneApps.packageNames`. O mapeamento deduplica as 29 entradas em 26 pacotes; a cópia defensiva continua sendo feita pelo coletor.

## Card Reading (planned, F2)

- `NfcAdapter.enableReaderMode` com NFC-A e NFC-B, sem checagem NDEF, só enquanto T6 está visível.
- `IsoDep`: selecionar PPSE, selecionar a aplicação, obter opções de processamento (GPO), ler registros.
- Parser TLV extrai nome da aplicação, número e validade. O número é mascarado no `core-nfc`: a interface só recebe os 4 últimos dígitos.

## Background Monitoring (planned, F3)

- `PeriodicWorkRequest` do WorkManager refaz a varredura e compara com a última gravada.
- Receptor de instalação no manifesto não é confiável desde o Android 8: usar receptor registrado em tempo de execução só como complemento, com o app aberto.
- Varredura também ao abrir o app, para compensar fabricantes que matam tarefas em segundo plano.

## Domain Boundaries
- **Detecção:** inventário, sinais, score, varredura (`core-domain` + `core-detection`). Candidato a SDK.
- **Cartão:** leitura EMV e TLV (`core-nfc`). Nada persiste.
- **Histórico e preferências:** varreduras, decisões do usuário, alertas, configurações (`core-data`).
- **Apresentação e orquestração:** telas, navegação, vigia, notificações (`app`).

## C4 Summary
- **Context:** usuário comum e o sistema Android. Nenhum sistema externo de rede.
- **Containers:** um app Android (`app`) com banco Room e DataStore locais; app isca (`decoy-app`) só para testes.
- **Components:** os quatro módulos `core-*` acima.

## External Integrations

| System | Protocol | Purpose |
|--------|----------|---------|
| APIs do Android (`PackageManager`, `Settings.Secure`, `CardEmulation`) | Chamadas locais | Coleta de sinais |
| `NfcAdapter` / `IsoDep` | NFC modo leitor (ISO-DEP) | Teste do cartão |
| WorkManager | Agendador do sistema | Vigia periódica |
| Room / DataStore | Armazenamento local | Histórico e preferências |

Sem rede: o app não declara `INTERNET`.

## Key Design Decisions
Ver `decisions.md` (ADR-001 a ADR-010).
- Database: Room (histórico) — ADR-006.
- Settings: DataStore — ADR-006.
- DI: Hilt — ADR-005.
- Auth: nenhuma (sem login, sem backend) — ADR-001.
- Messaging: nenhuma.
