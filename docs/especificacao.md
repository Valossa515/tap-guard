# Tap Guard: especificação do MVP e descrição técnica

Versão inicial: 13/11/2026. Este documento é a fonte de contexto para o bootstrap do SDD. O detalhe de cada spec (entregável e critérios de aceite) fica nas issues do repositório.

## 1. Visão geral

O Tap Guard é um app Android que avisa o usuário comum quando há no aparelho um app com o perfil dos usados em golpes de retransmissão de cartão por NFC, e ensina na prática por que nenhum banco pede para encostar o cartão no celular.

- **Problema:** golpistas convencem a vítima a instalar um APK fora da loja, encostar o cartão no celular e digitar a senha. O app retransmite o cartão para um comparsa, que paga ou saca.
- **Público:** pessoas sem conhecimento técnico, com foco no Brasil. Texto em português simples, sem jargão.
- **Objetivo do MVP:** detectar apps de risco já instalados, vigiar novas instalações, demonstrar o risco com o cartão do próprio usuário e orientar quem já caiu no golpe.
- **Princípio de confiança:** tudo roda no aparelho. O app não tem backend, não pede cadastro e não envia dados.
- **Nome:** o repositório é `tap-guard`. O nome de exibição do app em português ainda está em aberto (seção 13).

## 2. Modelo de ameaça

O app cobre o golpe de retransmissão (relay) de cartão por NFC no lado da vítima. Ele não substitui antivírus nem o antifraude do banco.

**Fluxo do golpe**

1. Contato por SMS, WhatsApp ou ligação, se passando por banco ou operadora de cartão.
2. A vítima instala um APK fora da loja oficial ("proteção do cartão", "atualização de segurança").
3. O app pede para encostar o cartão físico no celular e digitar a senha.
4. O app lê o cartão por NFC e retransmite os comandos pela internet.
5. O celular do comparsa emula o cartão (HCE) em uma maquininha ou caixa eletrônico.

**Variações cobertas**

- App malicioso que pede para virar o app de pagamento por aproximação padrão.
- App que usa serviço de acessibilidade ou sobreposição de tela para controlar o aparelho.

**O que o Android não permite (limites do produto)**

- Um app não consegue observar nem bloquear o uso de NFC por outro app.
- Não há como medir, no lado da vítima, se uma leitura está sendo retransmitida.
- Por isso a defesa é por perfil do app instalado (sinais estáticos) e por educação, e não por interceptação.

**Fora do modelo de ameaça**

- Malware bancário sem relação com NFC, phishing por site e golpes de Pix.
- Aparelhos com root ou comprometidos no nível do sistema.

## 3. Escopo do MVP

O MVP tem quatro funcionalidades, todas locais, só para Android.

**Entra**

- **F1 Varredura de apps:** analisa os apps instalados e classifica cada um em verde, amarelo ou vermelho.
- **F2 Teste do cartão:** o usuário encosta o próprio cartão e vê que dados saem por aproximação.
- **F3 Vigia em segundo plano:** notifica quando surge um app de risco ou quando o app de pagamento padrão muda.
- **F4 Emergência:** passo a passo para quem suspeita que caiu no golpe.
- Onboarding curto e tela de configurações.

**Fica fora**

- iOS, backend, login, telemetria e anúncios.
- Alerta em tempo real com base no app em primeiro plano (exige acesso a uso de apps ou acessibilidade).
- Bloqueio ou desinstalação automática de apps. O app só leva o usuário à tela do sistema.
- Análise do código dos APKs, assinaturas de malware ou consulta a serviços de reputação.
- SDK para bancos (seção 14).

## 4. Requisitos funcionais

Cada requisito tem um ID que as specs referenciam.

### F1 Varredura de apps

- **RF-101:** listar todos os apps instalados que não são do sistema. O próprio app (o Tap Guard, ou o app que usa o SDK) também fica fora da lista.
- **RF-102:** para cada app, coletar os sinais S1 a S9 da seção 5.
- **RF-103:** calcular score e nível (verde, amarelo, vermelho) conforme a seção 5.
- **RF-104:** mostrar um resumo do aparelho: o pior nível encontrado e a contagem por nível.
- **RF-105:** listar apps amarelos e vermelhos, do maior score para o menor. Verdes ficam em lista recolhida.
- **RF-106:** no detalhe do app, explicar cada sinal encontrado em uma frase simples.
- **RF-107:** oferecer ações no detalhe: abrir a tela de desinstalação do sistema, abrir as informações do app, marcar como confiável.
- **RF-108:** app marcado como confiável sai dos alertas e aparece em lista própria, com opção de desfazer.
- **RF-109:** a varredura roda ao abrir o app e por botão "Verificar agora".

Critérios de aceite de F1:

- Com o app isca instalado por APK, a varredura o mostra em vermelho com os sinais corretos.
- Carteiras e apps de banco instalados pela loja oficial aparecem em verde.
- A varredura de 300 apps termina em até 5 segundos em aparelho intermediário.

### F2 Teste do cartão

- **RF-201:** explicar o teste antes de começar e pedir confirmação.
- **RF-202:** ler um cartão EMV por aproximação usando o modo leitor do NFC.
- **RF-203:** mostrar bandeira ou nome da aplicação, os quatro últimos dígitos e a validade. Nunca o número completo.
- **RF-204:** exibir a mensagem educativa: "Foi assim, encostando, que um app conseguiu ler seu cartão. Nenhum banco pede isso."
- **RF-205:** não gravar nenhum dado do cartão em disco, log ou análise de falhas. Os dados vivem só em memória e são descartados ao sair da tela.
- **RF-206:** tratar ausência de NFC, NFC desligado, cartão não suportado e leitura interrompida, com mensagem própria para cada caso.

Critérios de aceite de F2:

- Leitura concluída em até 3 segundos com cartão Visa ou Mastercard por aproximação.
- Nenhuma ocorrência do número completo em banco local, preferências, logcat ou captura de tela (tela marcada como segura).

### F3 Vigia em segundo plano

- **RF-301:** refazer a varredura periodicamente (padrão: a cada 6 horas) e comparar com a anterior.
- **RF-302:** notificar quando um app novo ou atualizado ficar amarelo ou vermelho.
- **RF-303:** notificar quando o app de pagamento por aproximação padrão mudar.
- **RF-304:** tocar na notificação abre o detalhe do app em questão.
- **RF-305:** o usuário pode desligar a vigia e mudar o intervalo nas configurações.
- **RF-306:** manter histórico local dos alertas emitidos.

Critérios de aceite de F3:

- Instalar o app isca com o Tap Guard fechado gera notificação no próximo ciclo da vigia.
- Nenhuma notificação repetida para o mesmo app na mesma versão.

### F4 Emergência

- **RF-401:** botão "Acho que caí em um golpe" sempre visível na tela inicial.
- **RF-402:** passo a passo em lista marcável: desligar o NFC, desinstalar o app suspeito, bloquear o cartão pelo app oficial ou telefone do verso do cartão, contestar transações, registrar boletim de ocorrência.
- **RF-403:** atalhos para as telas do sistema de NFC e de apps instalados.
- **RF-404:** o conteúdo funciona sem internet.

### Geral

- **RF-501:** onboarding de três telas: o que é o golpe, o que o app faz, pedido de permissão de notificação.
- **RF-502:** configurações: vigia ligada ou desligada, intervalo, apps confiáveis, política de privacidade, versão.

## 5. Regras do score de risco

O score de um app é a soma dos pesos dos sinais presentes, limitada a 100, e depois ajustada pelas regras abaixo. Os pesos são um ponto de partida e ficam em um único arquivo de configuração para calibrar com testes.

| Sinal | Descrição | Peso |
| --- | --- | --- |
| S1 | Instalado fora de loja confiável, salvo quando o pacote está na lista de bancos conhecidos e o instalador está na lista de apps de clonagem conhecidos; instalador nulo gera S1 | 30 |
| S2 | Declara a permissão de NFC | 15 |
| S3 | Declara serviço de emulação de cartão (HCE) | 20 |
| S4 | Tem serviço de acessibilidade ativo | 25 |
| S5 | Pede permissão de sobreposição de tela | 10 |
| S6 | Instalado nos últimos 7 dias (a atualização não conta) | 15 |
| S7 | É o app de pagamento padrão e não está na lista de carteiras conhecidas | 30 |
| S8 | Pede leitura ou recebimento de SMS | 10 |
| S9 | Nome parecido com o de um banco conhecido, mas pacote diferente do oficial | 20 |

**Faixas**

- Verde: 0 a 29.
- Amarelo: 30 a 59.
- Vermelho: 60 ou mais.

**Regras de ajuste, nesta ordem**

1. Apps do sistema são ignorados.
2. App marcado como confiável pelo usuário fica sempre verde.
3. App instalado por loja confiável tem score limitado a 29, a não ser que tenha S7 ou S9.
4. Vermelho exige S1 junto com S3 ou S7, ou junto com S2 e pelo menos um de S4, S6 ou S9. Sem isso, o teto é amarelo (59).

Como as regras se combinam (ADR-022, SPEC-017):

- As regras 3 e 4 são tetos. Quando as duas valem, fica o de 29, e a ordem entre elas não muda o resultado.
- A regra 3 é aplicada pelo motor pela ausência de S1: inclui banco conhecido copiado por clonador conhecido (SPEC-019). As exceções S7/S9 continuam valendo.
- Sem S1 a regra 4 sempre vale: um app sem S1 nunca fica vermelho, nem com S7 ou S9.
- S2 com S1 só chega ao vermelho com um sinal de golpe: instalação recente (S6), acessibilidade (S4) ou nome de banco (S9). Sobreposição e SMS sozinhos não bastam. O app de golpe tipo NGate declara quase só a permissão de NFC e é usado logo depois de instalado; o app legítimo de fora da loja costuma ser antigo e só atualizado (SPEC-023, ADR-026, com as fontes).
- A regra 2 só decide o nível. O score de um app confiável continua passando pelas regras 3 e 4, e desfazer "confiável" não muda o número.
- Os pesos, os tetos e as faixas ficam em `RiskScoreConfig`, no `core-domain`; o motor é o `WeightedRiskScorer`.

**Listas de apoio, embutidas no app**

- Lojas confiáveis (pacote do instalador): Google Play (`com.android.vending`), Galaxy Store (`com.sec.android.app.samsungapps`), Xiaomi GetApps (`com.xiaomi.mipicks` e `com.xiaomi.market`), OPPO App Market (`com.heytap.market` e `com.oppo.market`), vivo V-Appstore (`com.vivo.appstore`), HONOR App Market (`com.hihonor.appmarket`), Palm Store (`com.transsnet.store`), Huawei AppGallery (`com.huawei.appmarket`) e Amazon Appstore (`com.amazon.venezia`). Não são lojas: os instaladores de pacote do sistema e o shell (o que aparece num APK instalado à mão ou por adb), F-Droid, Aurora Store e apps de clonagem. Instalador desconhecido conta como fora da loja e só é dispensado se cumprir a exceção estreita de clonagem descrita abaixo. Motivos e fontes no ADR-017 (SPEC-012 e SPEC-019).
- Apps de clonagem conhecidos (`KnownCloneApps.packageNames`, SPEC-019): Samsung Smart Switch (`com.sec.android.easyMover`), Xiaomi Mi Mover (`com.miui.huanji`), OPPO Clone Phone (`com.coloros.backuprestore`), OnePlus Clone Phone (`com.oneplus.backuprestore`), Huawei Phone Clone (`com.hicloud.android.clone`), HONOR Device Clone (`com.hihonor.android.clone`) e vivo EasyShare (`com.vivo.easyshare`). Só dispensam S1 em conjunto com pacote de banco conhecido; não entram em lojas confiáveis. ShareMe (`com.xiaomi.midrop`), SHAREit (`com.lenovo.anyshare.gps`), SHAREit Lite (`shareit.lite`) e MIUI Backup (`com.miui.backup`) ficam fora. Fontes e limitações no ADR-017.
- Carteiras conhecidas (pacote que pode ser o app de pagamento padrão sem gerar S7): Carteira do Google (`com.google.android.apps.walletnfcrel`), Samsung Wallet (`com.samsung.android.spay`) e os apps de banco que fazem Pix por aproximação no próprio app: Nubank (`com.nu.production`), Itaú (`com.itau`), Banco do Brasil (`br.com.bb.android`) e Inter (`br.com.intermedium`). Os bancos que fazem o Pix por aproximação pela Carteira do Google (Mercado Pago, PicPay, Bradesco, Caixa, Santander e C6) não entram. Motivos e fontes no ADR-020 (SPEC-015).
- Bancos conhecidos para S9 e para os pacotes da exceção de S1: nome de exibição e pacote oficial de 29 apps das 14 instituições com mais clientes no ranking do Banco Central (dez/2025): Caixa, Nubank, Bradesco, Itaú, Banco do Brasil, Santander, Mercado Pago, PicPay, Inter, PagBank, C6 Bank, BTG Pactual, 99Pay e Neon, com os apps oficiais delas que levam o nome da marca (Empresas, Cartões, Personnalité, CAIXA Tem, next, BTG Pactual Investimentos). Um pacote pode ter mais de um nome (por exemplo, "BB" e "Banco do Brasil"). Lista completa, pacotes e fontes no ADR-020 (SPEC-015).

**Exemplos para os testes**

- APK de fora da loja com NFC e HCE: 30 + 15 + 20 = 65, vermelho.
- Mesmo app, instalado ontem e com acessibilidade ativa: 100, vermelho.
- App de banco da loja oficial com NFC e HCE: 35, limitado a 29, verde.
- Jogo instalado por APK sem NFC: 30, amarelo.
- App de fora da loja com acessibilidade e SMS, sem NFC: 65, limitado a 59, amarelo.
- App de fora da loja só com NFC, instalado hoje (golpe tipo NGate): 30 + 15 + 15 = 60, vermelho.
- Mesmo app oito dias depois: 30 + 15 = 45, amarelo.
- App de fora da loja com NFC e sobreposição, instalado há um ano e atualizado ontem: 30 + 15 + 10 = 55, amarelo (a atualização não dá S6).

## 6. Requisitos não funcionais

- **RNF-01 Privacidade:** o app não declara a permissão de internet. Isso prova, no manifesto, que nada sai do aparelho.
- **RNF-02 Dados de cartão:** nunca persistidos nem logados. Tela do teste marcada como segura contra captura.
- **RNF-03 Desempenho:** varredura de 300 apps em até 5 segundos. Abertura a frio em até 2 segundos.
- **RNF-04 Bateria:** vigia via agendador do sistema, sem serviço permanente em primeiro plano.
- **RNF-05 Compatibilidade:** Android 8.0 (API 26) ou superior. Aparelho sem NFC usa F1, F3 e F4 normalmente.
- **RNF-06 Acessibilidade:** compatível com TalkBack, contraste AA, fonte escalável. O nível de risco nunca é comunicado só por cor: sempre cor, ícone e texto.
- **RNF-07 Linguagem:** português do Brasil, frases curtas, sem termos como HCE ou APDU na interface. Textos em arquivo de recursos para tradução futura.
- **RNF-08 Testabilidade:** o núcleo de detecção não depende de classes do Android na lógica de score. Cobertura mínima de 80% no módulo de domínio.
- **RNF-09 Transparência:** código aberto, com as regras de score documentadas no repositório.

## 7. Arquitetura

O projeto é um monorepo Gradle com seis módulos. A regra central: a lógica de detecção fica isolada em módulos sem interface gráfica, para virar SDK depois sem reescrita.

| Módulo | Tipo | Responsabilidade | Depende de |
| --- | --- | --- | --- |
| `core-domain` | Kotlin puro | Modelos (app, sinal, score, nível), motor de score, interfaces dos coletores | nada |
| `core-detection` | Biblioteca Android | Coletores de sinais sobre as APIs do Android, caso de uso de varredura | `core-domain` |
| `core-nfc` | Biblioteca Android | Leitura EMV por aproximação e parser TLV | `core-domain` |
| `core-data` | Biblioteca Android | Banco local, preferências, repositórios, histórico | `core-domain` |
| `app` | Aplicativo | Telas, navegação, vigia agendada, notificações, injeção de dependências | todos os `core-*` |
| `decoy-app` | Aplicativo de teste | App isca inofensivo com o perfil de um app de golpe | nada |

**Camadas dentro do `app`**

- Interface: telas em Compose, um ViewModel por tela, estado exposto como fluxo imutável.
- Domínio: casos de uso vindos dos módulos `core-*`.
- Dados: repositórios do `core-data`.

**Fluxo da varredura**

1. O ViewModel chama o caso de uso `ScanDevice`.
2. `ScanDevice` pede o inventário de apps ao `AppInventory`.
3. Cada `SignalCollector` devolve os sinais de cada app.
4. O `RiskScorer` (domínio puro) calcula score e nível.
5. O resultado é gravado como nova varredura (SPEC-018) e comparado com a anterior (SPEC-050).
6. A interface observa o repositório e se atualiza.

**Contratos principais do domínio**

```kotlin
interface AppInventory { suspend fun installedApps(): List<InstalledApp> }
interface SignalCollector { suspend fun collect(app: InstalledApp): Set<Signal> }
interface RiskScorer { fun score(app: InstalledApp, signals: Set<Signal>, ctx: ScoringContext): RiskResult }
interface ScanDevice { suspend operator fun invoke(trigger: ScanTrigger): ScanReport }
interface CardReader { suspend fun read(tag: NfcTagHandle): CardReadResult }
```

## 8. Stack técnica, APIs e permissões

**Stack**

- Linguagem: Kotlin. Build: Gradle com Kotlin DSL e catálogo de versões.
- Interface: Jetpack Compose, Material 3, Navigation Compose.
- Concorrência: corrotinas e Flow.
- Injeção de dependências: Hilt.
- Persistência: Room (histórico) e DataStore (preferências).
- Segundo plano: WorkManager.
- Testes: JUnit 5 no `core-domain`; JUnit 4 nos módulos Android (Robolectric e testes instrumentados); MockK, Turbine e testes de interface do Compose.
- Qualidade: ktlint, detekt, GitHub Actions.
- SDK mínimo 26. SDK alvo: o mais recente exigido pela Play Store na data da entrega.

**Como cada sinal é coletado**

| Sinal | API do Android |
| --- | --- |
| Inventário | Cinco etapas: `PackageManager.getInstalledPackages` sem flags, filtrando apps com `FLAG_SYSTEM` ou `FLAG_UPDATED_SYSTEM_APP` e o pacote do próprio app; uma consulta dos serviços de HCE de todos os pacotes (linha S3); uma leitura dos serviços de acessibilidade ligados (linha S4); a consulta do pagamento padrão (linha S7); depois `getPackageInfo` de cada app de usuário com permissões e serviços (inclusive desligados) e o instalador |
| S1 origem | O inventário lê `getInstallSourceInfo().installingPackageName` (API 30+) ou `getInstallerPackageName` (abaixo). `InstallSourceCollector(trustedInstallers, knownBankPackages, knownCloneApps)` compara exatamente os campos já lidos: loja OU (banco E clonador) dispensa S1; nulo gera S1. Três conjuntos obrigatórios e copiados, montados dentro do provider da lista de coletores no Hilt do `app` (`DetectionModule`, SPEC-018; ADR-017, SPEC-019) |
| S2 NFC | `android.permission.NFC` em `requestedPermissions` |
| S3 HCE | Uma consulta `queryIntentServices` por varredura com a ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE` e `MATCH_DISABLED_COMPONENTS`, ficando com os serviços que exigem `android.permission.BIND_NFC_SERVICE` (inclusive desligados). Off-host e NFC-F não contam; não exige serviço exportado, meta-data nem a permissão `NFC` no pacote (ADR-018) |
| S4 acessibilidade | Uma leitura de `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` por varredura: o que o usuário ligou, inclusive um serviço que caiu. Cada entrada passa por `ComponentName.unflattenFromString` (formatos completo e curto); vazias e inválidas são ignoradas; agrupado por pacote e cruzado com os apps de usuário, sem exigir a classe entre os serviços declarados. Chave nula = nenhum serviço ligado. Legível sem permissão da API 26 à 36. Substitui o `AccessibilityManager.getEnabledAccessibilityServiceList`, que só lista os conectados (ADR-019) |
| S5 sobreposição | `SYSTEM_ALERT_WINDOW` em `requestedPermissions` |
| S6 recência | `firstInstallTime` e `lastUpdateTime` do `PackageInfo` |
| S7 pagamento padrão | `CardEmulation.isDefaultServiceForCategory` com `CATEGORY_PAYMENT` para cada serviço de HCE de app de usuário que está ligado e exportado. "Ligado" vem de uma segunda consulta de HCE sem `MATCH_DISABLED_COMPONENTS` (o `ServiceInfo.enabled` é o valor do manifesto). Até a API 34, o sistema compara com o componente escolhido nas configurações de NFC; da API 35 em diante, com o papel de carteira, responde `true` para todo serviço registrado do app dono do papel. A chave `nfc_payment_default_component` do `Settings.Secure` não serve: é `@hide` sem `@Readable` (`SecurityException` da API 31 em diante). Sem NFC, sem HCE ou com o serviço NFC morto, nenhum app é o padrão, sem erro; sem a permissão `NFC`, a `SecurityException` propaga. S7 quando o pacote está fora de `KnownWallets`: `DefaultPaymentAppCollector` (SPEC-016, ADR-021) |
| S8 SMS | `READ_SMS` ou `RECEIVE_SMS` em `requestedPermissions` |
| S9 imitação | Nenhuma API: `label` (do `loadLabel`) e `packageName` que o inventário já leu. O rótulo vira um esqueleto (NFKC, corte no primeiro separador, minúsculas, sem acentos, letras parecidas trocadas, só `a-z0-9`) e é comparado, com e sem os prefixos e sufixos da lista fechada, aos nomes de `KnownBanks.apps` pela distância OSA: até 5 letras, só igual; de 6 a 9, 1 edição; 10 ou mais, 2. O pacote de qualquer entrada da lista tira o S9, com comparação exata. `BankLookalikeCollector` (SPEC-015, ADR-020) |

**Leitura do cartão (F2)**

- `NfcAdapter.enableReaderMode` com NFC-A e NFC-B, sem checagem NDEF, só enquanto a tela do teste está visível.
- `IsoDep` para trocar comandos: selecionar o ambiente de pagamento por aproximação (PPSE), selecionar a aplicação, obter opções de processamento e ler registros.
- Parser TLV extrai nome da aplicação, número do cartão e validade. O número é mascarado ainda no `core-nfc`: a interface só recebe os quatro últimos dígitos.

**Vigia (F3)**

- `PeriodicWorkRequest` do WorkManager refaz a varredura e compara com a última gravada.
- Receptor de instalação de pacotes registrado no manifesto não é confiável desde o Android 8. Usar receptor registrado em tempo de execução só como complemento, enquanto o app está aberto.

**Permissões declaradas**

| Permissão | Motivo |
| --- | --- |
| `QUERY_ALL_PACKAGES` | Listar os apps instalados. Restrita na Play Store: exige declaração de uso como app de segurança |
| `NFC` | Teste do cartão e consulta do pagamento padrão. O sistema NFC a cobra em `isDefaultServiceForCategory`: sem ela, a varredura falha num aparelho com HCE em que algum app tenha serviço de HCE ligado (ADR-021). Pedida desde a correção de 2026-12-04, achada no planejamento da SPEC-022 |
| `POST_NOTIFICATIONS` | Alertas da vigia (Android 13+) |
| `REQUEST_DELETE_PACKAGES` | Abrir o diálogo de desinstalar do sistema pela T4 (RF-107). Nível normal, sem pedido na tela; desde o targetSdk 28, sem ela o sistema recusa o pedido em silêncio. Não deixa o app desinstalar nada sozinho: quem confirma é o usuário (SPEC-032, ADR-028) |

O app não declara `INTERNET`. O recurso de NFC é marcado como não obrigatório (`uses-feature` com `required=false`).

## 9. Modelo de dados local

O banco Room guarda quatro tabelas e o DataStore guarda as preferências. Nenhum dado de cartão entra aqui.

| Tabela | Campos | Uso |
| --- | --- | --- |
| `scan_run` | `id`, `startedAt`, `finishedAt`, `trigger` (MANUAL, APP_OPEN, PERIODIC), `totalApps`, `redCount`, `yellowCount` | Uma linha por varredura |
| `app_snapshot` | `scanId`, `packageName`, `label`, `versionCode`, `installer`, `firstInstallTime`, `lastUpdateTime`, `signals` (máscara de bits), `score`, `level` | Estado de cada app em cada varredura. Chave: `scanId` + `packageName` |
| `user_decision` | `packageName`, `decision` (TRUSTED), `decidedAt` | Apps marcados como confiáveis |
| `alert_event` | `id`, `type` (RISKY_APP, DEFAULT_PAYMENT_CHANGED), `packageName`, `versionCode`, `level`, `createdAt`, `readAt` | Histórico de alertas e controle de duplicidade |

**Preferências (DataStore)**

- `onboardingDone`: booleano.
- `monitoringEnabled`: booleano, padrão verdadeiro.
- `scanIntervalHours`: inteiro, padrão 6, opções 1, 6, 12 e 24.
- `lastDefaultPaymentComponent`: texto, para detectar a troca.

**Retenção**

- Manter as 10 varreduras mais recentes, pela ordem de gravação, e apagar as anteriores na mesma transação que grava a nova (SPEC-018, ADR-023).
- Manter alertas por 90 dias (SPEC-053).

## 10. Telas e fluxos

O app tem nove telas. A tela inicial resolve o caso mais comum em um toque: saber se o aparelho está seguro.

| ID | Tela | Conteúdo | Sai para |
| --- | --- | --- | --- |
| T1 | Onboarding | Três páginas: o golpe, o que o app faz, permissão de notificação | T2 |
| T2 | Início | Semáforo do aparelho com ícone e frase, botão "Verificar agora", cartão "Testar meu cartão", botão "Acho que caí em um golpe", data da última verificação | T3, T5, T7, T8 |
| T3 | Resultado | Lista de apps vermelhos e amarelos; verdes recolhidos | T4 |
| T4 | Detalhe do app | Nome, ícone, nível, sinais explicados, ações: desinstalar, ver no sistema, marcar como confiável | Telas do sistema |
| T5 | Teste do cartão: explicação | O que vai acontecer e o que será mostrado | T6 |
| T6 | Teste do cartão: leitura e resultado | Animação "aproxime o cartão", depois bandeira, final do número, validade e mensagem educativa | T2 |
| T7 | Emergência | Lista marcável de passos com atalhos | Telas do sistema |
| T8 | Configurações | Vigia, intervalo, apps confiáveis, privacidade, versão | T9 |
| T9 | Histórico de alertas | Alertas emitidos, do mais recente para o mais antigo | T4 |

**Estados obrigatórios em toda tela com dados**

- Carregando, vazio, conteúdo e erro.
- T2 sem varredura anterior mostra "Ainda não verificamos seu aparelho".
- T6 trata: sem NFC, NFC desligado (atalho para as configurações), cartão não suportado e leitura interrompida.

**Textos dos níveis**

- Verde: "Nada suspeito encontrado."
- Amarelo: "Encontramos apps que merecem atenção."
- Vermelho: "Encontramos um app com perfil de golpe. Veja o que fazer."

**Notificações**

- App de risco: "Um app instalado há pouco tem perfil de golpe. Toque para ver."
- Pagamento padrão: "O app de pagamento por aproximação do seu celular mudou. Foi você?"

## 11. Estratégia de testes

Os testes não usam malware real. O alvo é um app isca próprio, inofensivo, que reproduz o perfil de um app de golpe.

**App isca (`decoy-app`)**

- Declara a permissão de NFC e um serviço HCE vazio, que não responde a nenhum comando.
- Não tem permissão de internet e não lê nada. A única tela diz "App de teste do Tap Guard".
- Variantes de build para cobrir combinações de sinais (product flavors; cada uma com sufixo no applicationId, para ficarem instaladas juntas; ADR-024):
  - `nfcOnly` ("Teste Tap Guard NFC", `io.github.valossa515.tapguard.decoy.nfconly`): só a permissão de NFC. Esperado: S1, S2 e S6 (instalada há menos de 7 dias), vermelha (60), o perfil mínimo do golpe tipo NGate (SPEC-023). Depois de 7 dias, S1 e S2, amarela (45) (SPEC-020).
  - `hce` ("Teste Tap Guard HCE", `io.github.valossa515.tapguard.decoy.hce`): NFC e serviço HCE exportado, com `BIND_NFC_SERVICE` e um só AID proprietário (`F05441504755415244484345`, `F0` seguido de `TAPGUARDHCE` em ASCII), na categoria `other`, sem PPSE nem AID de bandeira; o serviço devolve `null` para todo comando, não registra log e não guarda nada. Esperado: S1, S2 e S3, vermelha (SPEC-020).
  - `full` ("Teste Tap Guard Completo", `io.github.valossa515.tapguard.decoy.full`): NFC, o serviço HCE da `hce`, um serviço de acessibilidade que não faz nada (não pede eventos nem o conteúdo das janelas, não age, não registra log e não guarda nada), e sobreposição (`SYSTEM_ALERT_WINDOW`) e SMS (`READ_SMS`, `RECEIVE_SMS`) só declarados, nunca pedidos; telefonia não obrigatória. Esperado: S1, S2, S3, S5 e S8, vermelha; com a acessibilidade ligada à mão, também S4 (SPEC-021).
  - `lookalike` ("Banco Tap Guard Teste", `io.github.valossa515.tapguard.decoy.lookalike`): só a permissão de NFC e um nome parecido com o do banco fictício "Tap Guard Teste" (pacote `io.github.valossa515.tapguard.testbank`, que não existe). Só o build de debug do Tap Guard conhece esse banco, e só no S9; o CI confere que o APK de release não o contém. O nome não imita nenhum banco real. Esperado: no debug do Tap Guard, S1, S2, S6 e S9, vermelha; no release, S1, S2 e S6, também vermelha (60), sem o S9 (SPEC-021; SPEC-023).
  - `hceDisabled` ("Teste Tap Guard HCE Off", `io.github.valossa515.tapguard.decoy.hcedisabled`): o mesmo da `hce`, com o serviço de HCE desligado no manifesto (`android:enabled="false"`), para a SPEC-022 conferir que serviço desligado conta para o S3. Esperado: S1, S2 e S3, vermelha; nunca S7 (SPEC-021; comentário da #16).
- A tela mostra "App de teste do Tap Guard" e, embaixo, o nome da variante. O ícone (um frasco de laboratório) não lembra banco nem carteira.
- Instalado por `adb install`, o que simula a origem fora da loja. Logo depois de instalar, o S6 (instalação recente) também aparece. Ele muda o nível só da `nfcOnly` e da `lookalike` no release, que passam a vermelhas (SPEC-023). O CI publica um APK de debug por variante; a isca não vai para loja nenhuma.

**Níveis de teste**

| Nível | Alvo | Ferramenta |
| --- | --- | --- |
| Unitário | Motor de score, regras de ajuste, parser TLV, comparação entre varreduras | JUnit 5, MockK |
| Integração | Coletores com `PackageManager` simulado, repositórios Room em memória | Robolectric (JUnit 4) |
| Interface | Estados de cada tela e navegação | Testes do Compose |
| Ponta a ponta | Instalar a isca, rodar a varredura, conferir nível e notificação | Emulador no CI e aparelho físico |
| Manual | Leitura de cartão real por aproximação | Aparelho físico com NFC |

**Teste ponta a ponta do núcleo (SPEC-022, concluída em 2026-12-06)**

- **Testes instrumentados no `app` (build de debug):** o `ScanDevice` real acha cada isca instalada por `adb install` e confere sinais, nível, score e instalador. Também cobrem:
  - os casos de serviço de HCE desligado (no manifesto, em tempo de execução e com o app inteiro desligado);
  - o S4 da `full` pela chave de acessibilidade, devolvida no fim.

  Eles rodam no job "Ponta a ponta" do CI, nos emuladores das APIs 26, 31 e 34, sem NFC, e no aparelho.
- **Sem isca amarela (SPEC-023):** no CI e no aparelho as iscas são sempre recém-instaladas, então todas ficam vermelhas. O amarelo de um app de fora da loja só com NFC (S1 e S2, 45) e o do app que só foi atualizado (S1, S2 e S5, 55) são cobertos pelos testes de unidade do motor e do coletor do S6.
- **No aparelho** (Samsung Galaxy A54, Android 17), testes próprios e um roteiro manual no runbook:
  - bancos e carteiras da loja ficaram verdes;
  - os rótulos reais dos bancos instalados casam com a lista do S9;
  - a primeira varredura levou 1,1 s com 109 apps;
  - o sistema NFC registra o serviço da `hce`, o NFC desligado não quebra a varredura, e o Play Protect não sinalizou as iscas.

  A `full` nunca é instalada em aparelho pessoal.
- **A notificação** fica para a vigia (Etapa 5).
- **Não conferidos, com o motivo:** 300 apps em aparelho, Android 8, 12 e 14 com NFC e a tela de acessibilidade da `full`. A matriz completa está no plano da SPEC-022. A `lookalike` no release (C-10) foi conferida na SPEC-031, no emulador da API 37: sem o S9, como esperado (o nível não é conferido).

**Tela de início (SPEC-030, concluída em 2026-12-10)**

- **Interface sem Hilt (Robolectric):** a T2 é testada pelo `HomeContent` sem estado, nos quatro estados, com o semáforo, as contagens (zero, um e vários), o modo escuro e a descrição para o leitor de tela. O `HomeViewModel` é testado sozinho, com falsos escritos à mão. A navegação usa uma T2 falsa, e nenhum teste de tela ou de navegação roda varredura.
- **Ponta a ponta:** um teste instrumentado abre o app com o grafo real, espera a varredura da abertura e confere a T2 com "hoje" na data e o semáforo não verde com as iscas instaladas; "Ver apps" leva à T3. Roda no job "Ponta a ponta" do CI, junto com os testes da SPEC-022.
- **Conferência por mutação:** cada batch mudou o código de propósito para provar que os testes pegam o erro (o plano de testes da SPEC-030 lista cada mutação).

**Tela de resultado (SPEC-031, concluída em 2026-12-15)**

- **Domínio e leitura:** a ordem (alertas por score, verdes em ordem alfabética, desempate sem caixa e sem acento) tem testes de unidade no `core-domain`; a leitura da última varredura numa transação, com a mesma varredura da T2, tem testes no Room.
- **Interface sem Hilt (Robolectric):** a T3 é testada pelo `ScanResultContent` sem estado: a linha (selo, motivos com um, dois e três sinais e os nove rótulos), os estados, a lista recolhida dos verdes com a seta, a restauração e 300 itens (só uma janela composta, a rolagem até o fim, a mesma linha no mesmo lugar numa nova emissão e os ícones pedidos só para as linhas à vista). O `ScanResultViewModel` é testado sozinho, e a navegação usa uma T3 falsa.
- **T2 sem deslocamento:** os botões ficam no mesmo lugar com e sem varredura.
- **Ponta a ponta:** o teste instrumentado da T2 também abre a T3 e confere cada isca entre os alertas, com "Perfil de golpe", a `lookalike` com "nome parecido com o de um banco" e o toque abrindo a T4 com o pacote. Roda no job "Ponta a ponta" do CI.
- **No A54 (só o app de debug):** a T3 aparece em ~0,8 s depois de "Ver apps", com 113 apps; ao rolar até o fim, 2,28% de quadros lentos, e os ícones carregam (runbook).
- **C-10 (no emulador da API 37):** o release assinado só na máquina, com a `lookalike`, mostra a isca sem "nome parecido com o de um banco". O APK assinado não sai da máquina e é apagado no fim (runbook).
- **Conferência por mutação:** o plano de testes da SPEC-031 lista cada mutação.

**Casos fixos do motor de score**

- Os exemplos da seção 5 viram testes unitários com o resultado esperado. Os perfis da SPEC-023 têm teste com nome próprio: golpe tipo NGate recém-instalado em 60, vermelho; app de casa inteligente só atualizado em 55, amarelo; o mesmo app na semana da instalação em 70, vermelho, como limitação registrada (ADR-026).
- Vetores de teste do parser TLV usam respostas sintéticas, com número de cartão de teste, nunca dados reais.

**Verificações de privacidade automatizadas**

- Teste que falha se o manifesto final declarar `INTERNET`.
- Teste que procura o número completo do cartão sintético em banco, preferências e logs depois de uma leitura.

## 12. Plano de desenvolvimento por etapas

São 8 etapas e 38 specs. Cada spec é uma issue com o ID no título, entregável, critérios de aceite em checklist e dependências. As etapas são as milestones do repositório.

**Convenções para todas as specs**

- Toda spec entrega código, testes e atualização da documentação do módulo.
- Toda spec passa em ktlint, detekt e na suíte de testes antes de ser dada como concluída.
- Uma branch e um pull request por spec, com o ID no título. O pull request fecha a issue.
- Nada de lógica de score fora do `core-domain`. Nada de API do Android dentro do `core-domain`.

| Etapa | Objetivo | Specs (issues) |
| --- | --- | --- |
| 0. Fundação | Repositório que compila, testa e publica artefato de debug no CI | SPEC-000 a SPEC-004 (#1 a #5) |
| 1. Núcleo de detecção | Lista de apps com sinais, score e nível, sem interface | SPEC-010 a SPEC-018 (#6 a #14) |
| 2. App isca | Alvo de teste reproduzível antes da interface | SPEC-020 a SPEC-022 (#15 a #17) |
| 3. Varredura na interface (F1) | O usuário entende em segundos se há risco | SPEC-030 a SPEC-033 (#18 a #21) |
| 4. Teste do cartão (F2) | Demonstrar o risco sem guardar nada | SPEC-040 a SPEC-043 (#22 a #25) |
| 5. Vigia em segundo plano (F3) | Avisar sem o usuário abrir o app | SPEC-050 a SPEC-054 (#26 a #30) |
| 6. Emergência e onboarding (F4) | Orientar quem caiu no golpe e apresentar o app | SPEC-060 a SPEC-062 (#31 a #33) |
| 7. Qualidade e lançamento | Versão 1.0 instalável e documentada | SPEC-070 a SPEC-074 (#34 a #38) |

**Ordem e paralelismo**

- Caminho crítico: Etapa 0, Etapa 1, Etapa 3, Etapa 5, Etapa 7.
- A Etapa 2 pode andar junto com a Etapa 1 a partir da SPEC-001.
- A Etapa 4 só depende do domínio e pode andar em paralelo com as Etapas 3 e 5.
- A SPEC-060 pode ser feita a qualquer momento depois da SPEC-003.

**Primeiro marco demonstrável**

Ao fim da SPEC-032 já existe um app que instala, varre o aparelho e mostra a isca em vermelho com a explicação. É o ponto para gravar a primeira demonstração.

## 13. Riscos e decisões em aberto

| Risco | Impacto | Mitigação |
| --- | --- | --- |
| A Play Store recusar `QUERY_ALL_PACKAGES` | Sem publicação na loja | Declarar como app de segurança; distribuir por GitHub enquanto isso. O usuário precisará instalar por APK, o que o próprio app ensina a desconfiar: explicar isso no README |
| O SDD ainda não ter skills de Android | Specs geradas com padrões de Spring ou .NET | SPEC-000 antes de qualquer outra |
| Falsos positivos em apps legítimos instalados por APK | Usuário perde a confiança | Teto amarelo sem sinal de cartão nem acompanhante do S2, S6 só pela instalação, opção "confiável", pesos calibráveis |
| Falsos negativos: golpe que não declara HCE nem pede acessibilidade | App malicioso fica amarelo | Texto do amarelo já orienta atenção; revisar pesos com amostras públicas de relatórios de segurança |
| API de pagamento padrão mudar entre versões do Android | S7 e RF-303 falham em versões novas | API do Android 15+ confirmada nas fontes do AOSP (ADR-021, SPEC-016): `isDefaultServiceForCategory` responde pelo papel de carteira. Consulta isolada numa etapa do inventário; degrada sem erro (menos a falta da permissão `NFC`); testar em Android 8, 12, 14 e na versão mais recente na SPEC-022 |
| Fabricantes matarem tarefas em segundo plano | Vigia atrasa | Varredura também ao abrir o app; orientar sobre economia de bateria nas configurações |
| O teste do cartão ser visto como ferramenta de leitura de cartão | Rejeição na loja ou mau uso | Mostrar só os quatro últimos dígitos, não exportar nada, não guardar nada |

**Decisões em aberto**

- Nome de exibição do app em português e identificador do pacote.
- Licença do código.
- Lista inicial de bancos e carteiras: quantos entram na versão 1.0.
- Publicar na Play Store já na 1.0 ou só depois de validar com usuários.

## 14. Evolução futura

O SDK para bancos reaproveita `core-domain` e `core-detection` sem mudança de lógica, por isso esses módulos não podem depender do `app`.

- **SDK para bancos:** publicar os dois módulos como biblioteca. O app do banco consulta o risco do aparelho antes de aprovar uma transação e envia o resultado ao próprio antifraude.
- **Como testar sem banco real:** um app "banco de demonstração" no mesmo repositório integra o SDK, do mesmo jeito que a isca serve de alvo.
- **Alerta em tempo real:** avisar quando um app de risco está em primeiro plano, usando acesso a uso de apps, com consentimento explícito.
- **Lista de ameaças atualizável:** arquivo assinado com pacotes e nomes de golpes conhecidos, baixado sob demanda. Exige rever o RNF-01.
- **Outros idiomas:** espanhol primeiro, pelo perfil parecido do golpe na América Latina.
