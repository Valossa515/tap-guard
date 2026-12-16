# Domain Glossary

> Fonte: `docs/especificacao.md`. A coluna "Source" aponta para a seção da especificação e, quando já existe, para a spec que criou o tipo. Os modelos do domínio existem desde a SPEC-010 (`core-domain`).

## Entities
| Term | Definition | Source |
|------|-----------|--------|
| **InstalledApp** | App instalado que não é do sistema, vindo do inventário (`AppInventory`): pacote, nome, versão, instalador, datas, permissões pedidas, serviços declarados, serviços de HCE (`cardEmulationServices`), serviços de acessibilidade ligados (`enabledAccessibilityServices`) e serviços padrão de pagamento (`defaultPaymentServices`) | §7, SPEC-010, SPEC-013, SPEC-014, SPEC-016 |
| **Signal** | Característica estática de um app que indica perfil de golpe (S1–S9); enum com o bit de cada sinal na máscara | §5, §7, SPEC-010 |
| **RiskLevel** | Nível de risco: `GREEN`, `YELLOW`, `RED`, em ordem de gravidade | §5, SPEC-010 |
| **RiskResult** | Resultado do `RiskScorer`: score (0 a 100), nível e sinais de um app | §7, SPEC-010 |
| **ScoringContext** | Contexto passado ao `RiskScorer`: os pacotes marcados como confiáveis pelo usuário (`trustedPackages`) | §7, SPEC-010 |
| **WeightedRiskScorer** | Implementação do `RiskScorer`: soma dos pesos limitada a 100 e regras de ajuste 2 a 4 | §5, SPEC-017 |
| **RiskScoreConfig** | Único arquivo de configuração do motor: pesos, tetos (100, 29, 59) e faixas (`internal`) | §5, SPEC-017 |
| **ScannedApp** | Um app avaliado numa varredura: o `InstalledApp` e o seu `RiskResult` | SPEC-010 |
| **ScanReport** | Resultado de uma varredura (`ScanDevice`): gatilho, início, fim e apps avaliados | §7, SPEC-010 |
| **ScanSummary** | Resumo de uma varredura terminada para a tela de início: quando terminou, quantos apps em cada nível e o pior nível encontrado (vermelho, senão amarelo, senão verde) | SPEC-030, ADR-025 |
| **ScanSummaryRepository** | Porta do `core-data` que observa o resumo da última varredura terminada, pela ordem de gravação | SPEC-030, ADR-025 |
| **ScanResult** | Os apps da última varredura para a tela de resultado: os alertas (amarelos e vermelhos, por score) e os verdes (em ordem alfabética) | SPEC-031, ADR-027 |
| **Alerta** (na T3) | App amarelo ou vermelho da lista principal da tela de resultado | SPEC-031, ADR-027 |
| **Lista recolhida** | Os verdes da tela de resultado, escondidos até o usuário tocar no cabeçalho (RF-105) | SPEC-031, ADR-027 |
| **Motivo** | O rótulo curto de um sinal encontrado, mostrado na linha de um alerta ("pode usar NFC"); a explicação completa é da T4 | SPEC-031, ADR-027 |
| **Explicação do sinal** | As duas frases de um sinal na T4: o que o app pode fazer (ou o fato) e por que isso importa num golpe. Nunca diz que o app é um golpe | SPEC-032, ADR-028 |
| **Semáforo do aparelho** | O pior nível da última varredura na T2, com cor, ícone e a frase da §10, mais a contagem por nível (RF-104) | §10, SPEC-030 |
| **CardReadResult** | Resultado da leitura do cartão (`CardReader`): `Success`, `UnsupportedCard` ou `ReadInterrupted` | §7, SPEC-010 |
| **LastFourDigits** | Os quatro últimos dígitos do cartão, único dado numérico do cartão que sai do `core-nfc` | RF-203, ADR-008, SPEC-010 |
| **NfcTagHandle** | Marcador opaco do cartão aproximado entregue ao `CardReader`; o `core-nfc` embrulha a `Tag` do Android | §7, SPEC-010 |
| **scan_run** | Uma varredura gravada | §9 (planned) |
| **app_snapshot** | Estado de um app em uma varredura (chave `scanId` + `packageName`) | §9 (planned) |
| **user_decision** | Decisão do usuário sobre um app (hoje só "confiável") | §9 (planned) |
| **alert_event** | Alerta emitido; também controla duplicidade | §9 (planned) |
| **TrustedAppRepository** | Porta dos apps confiáveis: devolve os pacotes de `user_decision` com `TRUSTED`, que viram o `ScoringContext.trustedPackages` | SPEC-018, ADR-023 |
| **Retenção** | Limpeza do histórico: ficam as 10 varreduras mais recentes pela ordem de gravação (`id`), na mesma transação que grava a nova; alertas por 90 dias (SPEC-053) | §9, SPEC-018, ADR-023 |

## Enum Values / Status Codes
| Enum | Values | Used in |
|------|--------|---------|
| Gatilho (`ScanTrigger`) | `MANUAL`, `APP_OPEN`, `PERIODIC` | `scan_run.trigger` |
| Decisão | `TRUSTED` | `user_decision.decision` |
| Tipo de alerta | `RISKY_APP`, `DEFAULT_PAYMENT_CHANGED` | `alert_event.type` |
| Nível | verde (0–29), amarelo (30–59), vermelho (60+) | `app_snapshot.level`, `alert_event.level` |
| Variante do app isca | `nfcOnly`, `hce`, `hceDisabled`, `full`, `lookalike` | `decoy-app` |

## Signals
| ID | Significado | Peso | `Signal` (bit) |
|----|-------------|------|----------------|
| S1 | Instalado fora de loja confiável, salvo banco conhecido copiado por clonador conhecido | 30 | `UNTRUSTED_INSTALL_SOURCE` (0) |
| S2 | Declara a permissão de NFC | 15 | `NFC_PERMISSION` (1) |
| S3 | Declara serviço de emulação de cartão (HCE) | 20 | `CARD_EMULATION_SERVICE` (2) |
| S4 | Tem serviço de acessibilidade ativo | 25 | `ACCESSIBILITY_SERVICE_ENABLED` (3) |
| S5 | Pede permissão de sobreposição de tela | 10 | `OVERLAY_PERMISSION` (4) |
| S6 | Instalado nos últimos 7 dias (a atualização não conta; SPEC-023) | 15 | `RECENTLY_INSTALLED` (5) |
| S7 | É o app de pagamento padrão e não está na lista de carteiras conhecidas | 30 | `UNKNOWN_DEFAULT_PAYMENT_APP` (6) |
| S8 | Pede leitura ou recebimento de SMS | 10 | `SMS_PERMISSION` (7) |
| S9 | Nome parecido com o de um banco conhecido, mas pacote diferente do oficial | 20 | `BANK_LOOKALIKE` (8) |

Os pesos não ficam no enum: ficam no arquivo de configuração do motor de score, `RiskScoreConfig` (`core-domain`, SPEC-017, ADR-022).

"Sinal de cartão" = S3 ou S7. "Acompanhante do S2" = S4, S6 ou S9. Na regra 4, S1 com um sinal de cartão, ou com S2 e um acompanhante, pode passar de 59 (SPEC-023, ADR-026). Até a SPEC-023 a regra usava "sinal de NFC" = S2, S3 ou S7; a constante `NO_NFC_SIGNAL_CAP` manteve esse nome.

## Business Terms
- **Golpe de retransmissão (relay) de cartão por NFC:** app malicioso lê o cartão da vítima por aproximação e retransmite os comandos pela internet para o celular de um comparsa, que emula o cartão.
- **HCE (Host Card Emulation):** emulação de cartão pelo celular. Termo técnico: não aparece na interface.
- **Serviço de HCE:** serviço que responde à ação `android.nfc.cardemulation.action.HOST_APDU_SERVICE` e exige a permissão `android.permission.BIND_NFC_SERVICE`, inclusive desligado. Fica em `InstalledApp.cardEmulationServices` e gera S3. Off-host e NFC-F não são serviços de HCE para o Tap Guard (ADR-018).
- **Serviço de acessibilidade ligado:** serviço de acessibilidade que o usuário ligou nas configurações, listado em `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`, inclusive um que caiu e ainda vai reconectar. Fica em `InstalledApp.enabledAccessibilityServices` e gera S4. Serviço só declarado não conta (ADR-019).
- **Janela de recência:** os 7 dias (168 horas corridas, sem fuso) antes do agora do `Clock`, com o limite incluído. Um app cuja instalação cai nela, ou no futuro, gera S6 (ADR-019). A atualização não conta desde a SPEC-023 (ADR-026).
- **APDU:** comando trocado com o cartão. Termo técnico: não aparece na interface.
- **EMV:** padrão dos cartões de pagamento lidos no F2.
- **PPSE:** ambiente de pagamento por aproximação selecionado no início da leitura EMV.
- **TLV:** formato dos dados devolvidos pelo cartão; o parser TLV extrai nome da aplicação, número e validade.
- **Loja confiável:** instalador cujo pacote está na lista `TrustedStores` (SPEC-012): Google Play, Galaxy Store, Xiaomi GetApps (dois pacotes), OPPO App Market (dois pacotes), vivo V-Appstore, HONOR App Market, Palm Store, Huawei AppGallery, Amazon Appstore. Instalador nulo gera S1; fora das lojas, só banco conhecido com clonador conhecido recebe a exceção da SPEC-019. Pacotes e motivos no ADR-017.
- **Carteira conhecida:** app cujo pacote está em `KnownWallets` (SPEC-015): Carteira do Google, Samsung Wallet e os apps de banco que fazem Pix por aproximação no próprio app (Nubank, Itaú, Banco do Brasil e Inter). Pode ser o app de pagamento padrão sem gerar S7. Pacotes e critério no ADR-020.
- **Clonador conhecido (S1):** instalador em `KnownCloneApps.packageNames`; só dispensa S1 junto com pacote em bancos. ShareMe (`com.xiaomi.midrop`), SHAREit (`com.lenovo.anyshare.gps`), SHAREit Lite (`shareit.lite`) e MIUI Backup (`com.miui.backup`) ficam fora. Fonte e limitações no ADR-017.
- **Banco conhecido (S9 e exceção de S1):** entrada `KnownBankApp` de `KnownBanks` (SPEC-015): nome de exibição e pacote oficial de um app, ou de um apelido de app, das 14 instituições com mais clientes no ranking do Banco Central. Um pacote pode ter mais de um nome, e uma instituição, mais de um app. Lista e critério no ADR-020.
- **Esqueleto do nome (S9):** forma do nome que o S9 compara (`bankNameSkeleton`, SPEC-015): cortado no primeiro separador, sem acentos, em minúsculas, com letras parecidas trocadas por uma só (`0→o`, `l→i`, cirílico e grego) e só com `a-z` e `0-9`. "Itáú | Token" e "1taú" dão `itau`. Rótulo e nomes da lista passam pelo mesmo esqueleto, e também os prefixos e sufixos que a comparação tira. Detalhes no ADR-020.
- **App de pagamento padrão:** app que o sistema usa para pagamento por aproximação (categoria de pagamento; no Android 15+, papel de carteira). O Tap Guard o descobre perguntando `CardEmulation.isDefaultServiceForCategory(componente, CATEGORY_PAYMENT)` para cada serviço de HCE ligado e exportado dos apps de usuário; os que respondem `true` ficam em `InstalledApp.defaultPaymentServices` (ADR-021).
- **Papel de carteira:** `RoleManager.ROLE_WALLET` (API 35). Com ele ligado, o sistema NFC trata como padrão de pagamento todo serviço registrado do app dono do papel, sem olhar a categoria (ADR-021).
- **App confiável:** app que o usuário marcou como confiável; fica sempre verde, sai dos alertas e aparece em lista própria, com opção de desfazer. A marcação muda só o nível, não o score: o score continua passando pelas regras 3 e 4 (ADR-022).
- **App isca (`decoy-app`):** app próprio, inofensivo, com o perfil de um app de golpe, usado como alvo de testes.
- **Banco fictício (`TestBanks`):** "Tap Guard Teste" (pacote `io.github.valossa515.tapguard.testbank`, que não existe), somado aos bancos conhecidos só no S9 e só no build de debug do `app` (SPEC-021). É o banco que a isca `lookalike` ("Banco Tap Guard Teste") imita; o release não o contém (passo do CI no dex). Detalhes no ADR-020.
- **Varredura:** análise de todos os apps instalados que não são do sistema.
- **Vigia:** varredura periódica em segundo plano com notificação.
- **Semáforo do aparelho:** resumo em T2 com o pior nível encontrado.
- **Teste do cartão:** demonstração F2 com o cartão do próprio usuário.
- **Emergência:** passo a passo F4 para quem suspeita que caiu no golpe.
- **Spec / Etapa:** unidade de trabalho (issue `SPEC-0xx`) e milestone do repositório.

## Disambiguation
- **Score vs nível:** score é o número de 0 a 100 após as regras de ajuste; nível é a faixa (verde/amarelo/vermelho) derivada do score, salvo no app confiável, que fica verde com qualquer score (regra 2).
- **Varredura vs vigia:** varredura é uma execução; vigia é o agendamento periódico que dispara varreduras e notificações.
- **App confiável vs loja confiável:** o primeiro é decisão do usuário sobre um app; o segundo é a origem da instalação (S1).
- **Carteira conhecida vs banco conhecido:** a lista de carteiras alimenta S7; a lista de bancos alimenta S9.
