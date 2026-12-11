# Plan: SPEC-023 Calibrar a regra 4

> Issue #94 · Etapa 2 (App isca, milestone 3) · Depende de SPEC-030 (#18, fechada) · Especificação RF-103, §5 (S6, peso do S6, regra 4, exemplos), §11 (níveis das iscas) · ADR-017, ADR-018, ADR-019, ADR-022, ADR-024
> Spec: `.agent/specs/features/spec-023-calibrar-regra-4.spec.toon` (FT-023 v1.0, `interface: library`, `estimate-lines: 300`, um PR) · Aceite: `.agent/specs/acceptance/spec-023-calibrar-regra-4.acceptance.toon` (v1.0)
> Branch: `spec-023-calibrar-regra-4` (a partir da `main` em `c674fce`) · Planejado em 2026-12-11 · Um PR, com `Closes #94`
> Issue #94 renomeada para "SPEC-023 Calibrar a regra 4", posta na milestone "Etapa 2: App isca" e movida para "Em andamento" no Project 2 em 2026-12-11.
> **Decisões do usuário (2026-12-11):**
> - alternativa **B**;
> - S6 e coletor renomeados para "instalado recentemente" (o identificador S6 e o bit 5 continuam), com ADR explicando a mudança de sentido;
> - os 12 amarelos ficam fora desta spec: issue **#96** (Backlog, sem nomes de apps).

## Summary
A primeira varredura real (A54, SPEC-030 BATCH-05) deu vermelho a um app legítimo de casa inteligente: S1, S2, S5 e S6 (este por atualização), score 65. A restrição: o perfil do golpe tipo NGate continua vermelho.

A pesquisa achou um problema maior que o da issue: **hoje esse perfil já não fica vermelho.** O app da vítima no SuperCard X, no PhantomCard (Brasil) e no NGate de 2024 declara praticamente só a permissão de NFC. Ele tem S1, S2 e, logo depois de instalado, S6: 30 + 15 + 10 = **55, amarelo**. O app de casa inteligente fica acima dele (65) porque tem mais permissões.

O score só sobe quando entra sinal. Por isso, "S1 com S2 vermelho" e "S1, S2, S5 e S6 não vermelho" não cabem juntos. O que separa os dois casos é a **instalação recente** (o golpe é instalado na hora, guiado por telefone) contra a **atualização** (o app legítimo foi instalado há mais de um ano). **Decisão do usuário (2026-12-11):** o perfil NGate que precisa ficar vermelho é S1, S2 e instalação recente.

Alternativa escolhida pelo usuário (B):
- o S6 passa a contar **só a instalação** nos últimos 7 dias (a atualização deixa de contar), com peso 15;
- com S2 sem S3 nem S7, a regra 4 só libera o vermelho se houver também um sinal de golpe (S4, S6 ou S9).

O app do A54 cai para amarelo, o perfil NGate sobe para vermelho, os cinco exemplos da §5 ficam iguais e nenhum sinal novo é criado.

## Scope
- **Módulos afetados:** `core-domain` (peso, regra 4, nome do S6), `core-detection` (coletor do S6), `app` (montagem no Hilt e testes instrumentados das iscas) e documentação. `core-data` não muda: o S6 continua no bit 5 da máscara e o `1.json` fica igual. `decoy-app` não muda.
- **Arquivos modificados** (nomes finais com o architect):
  - `core-domain`: `RiskScoreConfig` (peso do S6 e KDoc), `WeightedRiskScorer` (regra 4), `Signal` (nome e KDoc do S6, mesmo bit);
  - `core-detection`: `RecentInstallOrUpdateCollector` (só `firstInstallTime`; o nome da classe pode mudar);
  - `app`: `DetectionModule` (se o coletor mudar de nome), `DecoyVariant` e `DecoyScan` no `androidTest` (o nível da `nfcOnly` passa a depender do S6);
  - testes: `WeightedRiskScorerTableTest`, `WeightedRiskScorerExamplesTest`, `RecentInstallOrUpdateCollectorTest`, `SignalTest` (se o nome mudar), `DetectionModuleTest` e `ScanDeviceEndToEndTest` (só se o nome do coletor mudar);
  - documentação: `docs/especificacao.md` (§5 e §11), `.agent/decisions.md` (ADR-026; consequências no ADR-019 e no ADR-022), `.agent/SKILLS.md`, `.agent/project-reference.md`, `.agent/backlog_rules.md`, `.agent/glossary.md`, `.agent/context.md`, `.agent/architecture.md`, `.agent/runbook.md` (registro antes e depois no A54), `core-domain/README.md` e `core-detection/README.md`.
- **Fora do escopo:**
  - amarelos com só S1 (8 dos 12 do A54): o exemplo 4 da §5 ("jogo por APK sem NFC: 30, amarelo") é intencional; mudar isso é outra decisão (pergunta 3 abaixo);
  - confiar no instalador pela assinatura ou por ser app do sistema (#57, #65);
  - `InstallSourceInfo` e `getPackageSource` (rejeitados abaixo, com fonte);
  - marcar como confiável (SPEC-033) e os textos de cada sinal na interface (SPEC-032).

## Pesquisa

### 1. O que os apps de relay de NFC têm no manifesto

| Família | App da vítima: permissões e componentes | Nome e ícone | Fonte |
|---|---|---|---|
| NGate (ESET, 2024, Tchéquia) | Lista não publicada. Usa o NFCGate; o aparelho da vítima "doesn't need to be rooted" | Imita apps de banco (Raiffeisenbank, ČSOB): ícones e nomes "mimic specific targeted banking apps"; pacote `rb.system.com` | [ESET](https://www.welivesecurity.com/en/eset-research/ngate-android-malware-relays-nfc-traffic-to-steal-cash/) |
| NGate com HandyPay (ESET, abr/2026, **Brasil**) | "HandyPay natively does not require any permissions, only to be made the default payment app." Pede para ser o app de pagamento padrão, então declara um serviço de HCE (dedução: a ESET não fala em HCE) | HandyPay adulterado, com os disfarces "Proteção Cartão" e "Rio de Prêmios"; o WhatsApp do golpista se passa pela Caixa | [ESET](https://www.eset.com/blog/en/research/new-ngate-variant-hides-in-a-trojanized-nfc-payment-app) |
| SuperCard X (Cleafy, abr/2025, Itália) | "predominantly declares only the essential android.permission.NFC permission", com "only standard, non-suspicious permissions". A lista completa só está numa figura. Sem sobreposição nem interceptação de SMS. Quem emula o cartão é o app do golpista (Tapper) | "Verifica Carta", "KingCard NFC"; ícone e nome "benign-looking" | [Cleafy](https://www.cleafy.com/cleafy-labs/supercardx-exposing-chinese-speaker-maas-for-nfc-relay-fraud-operation) |
| PhantomCard (ThreatFabric, ago/2025, **Brasil**) | "does not require any additional permissions to be explicitly given by the user"; lê o cartão no aparelho da vítima (manda o SELECT do PSE) | "Proteção Cartões" | [ThreatFabric](https://www.threatfabric.com/blogs/phantomcard-new-nfc-driven-android-malware-emerging-in-brazil) |
| Tap-and-Steal (Zimperium, out/2025, 760+ apps) | Uma parte registra serviço de HCE como pagamento padrão ("They prompt the user to set the app as the default NFC payment method"); sem divisão entre HCE e só NFC | Bancos e Google Pay, entre eles **Bradesco e Itaú** | [Zimperium](https://zimperium.com/blog/tap-and-steal-the-rise-of-nfc-relay-malware-on-mobile-devices) |
| RatOn (ThreatFabric, set/2025) | Acessibilidade e administrador do aparelho logo depois de instalar; sobreposição em WebView. O relay de NFC (NFSkate) é um terceiro estágio | Tema adulto ("TikTok18+") | [ThreatFabric](https://www.threatfabric.com/blogs/the-rise-of-raton-from-nfc-heists-to-remote-control-and-ats) |
| Ghost Tap (ThreatFabric, 2024) | Ferramenta do lado do golpista (NFCGate em dois aparelhos), não app da vítima | — | [ThreatFabric](https://www.threatfabric.com/blogs/ghost-tap-new-cash-out-tactic-with-nfc-relay) |

**Conclusões:**
- **O traço comum é o S2** (`android.permission.NFC`), e em várias famílias é quase o único. Sobreposição (S5) e SMS (S8) aparecem no RatOn, mas não no app de relay mínimo; a Cleafy diz que a falta deles é o que faz o SuperCard X passar pelos antivírus.
- **S9:** NGate e Tap-and-Steal imitam bancos, inclusive Bradesco e Itaú (Zimperium). Os disfarces brasileiros mais recentes ("Proteção Cartão(ões)") não têm nome de banco e escapam do S9.
- **S3/S7:** só nas famílias em que o app da vítima também é o que emula (Tap-and-Steal, HandyPay). No SuperCard X e no NGate de 2024, a emulação fica no aparelho do golpista.
- **S4:** só no RatOn.
- Nenhum relatório lista serviço em primeiro plano no app da vítima.

### 2. Como chegam ao aparelho e o que o instalador mostra
- **Nunca pela Play:** o NGate "was never available on the official Google Play store" (ESET 2024 e 2026). Os outros chegam por link de SMS ou WhatsApp, página falsa da Play (PhantomCard, HandyPay) ou outro app que instala (dropper do RatOn). O SuperCard X é instalado "guided by the TAs via phone" (Cleafy). No HandyPay, o navegador "automatically blocks the install and shows a prompt" (ESET 2026): é o caminho do instalador de pacotes do sistema.
- **`getInitiatingPackageName()` não separa navegador de instalador do sistema.** Quando um app abre o APK com `ACTION_VIEW`, quem cria a sessão é o instalador de pacotes do sistema, e ele vira instalador e iniciador. O app que baixou é o *originating*: "if a downloaded APK is installed via the Package Installer this could be the app that performed the download" ([InstallSourceInfo](https://developer.android.com/reference/android/content/pm/InstallSourceInfo)). O AOSP diz o mesmo: "if a 3P caller launched PIA with an ACTION_VIEW intent, the originatingUid is the 3P caller, but the "installer" in this case would be PIA" ([InstallStart.java](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/packages/PackageInstaller/src/com/android/packageinstaller/InstallStart.java)). Ler o *originating* exige `INSTALL_PACKAGES`, que o Tap Guard não tem. O app de casa inteligente do A54 e o golpe chegam com o mesmo instalador e o mesmo iniciador.
- **Loja ou instalador do sistema:** numa loja, quem cria a sessão é a própria loja (o instalador padrão é "the app that created the PackageInstaller object", [SessionParams](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams)). Isso o S1 já separa pelo instalador registrado. O iniciador só ajuda contra a troca de instalador por `setInstallerPackageName` ("the initiating package name remains unchanged"), que é a #57, não a #94.
- **`getPackageSource()`** (`PACKAGE_SOURCE_DOWNLOADED_FILE` = 4, `LOCAL_FILE` = 3, [PackageInstaller](https://developer.android.com/reference/android/content/pm/PackageInstaller)) é "informational" (SessionParams). O instalador do sistema só grava `DOWNLOADED_FILE` quando quem o abriu passa `EXTRA_REFERRER`; sem ele, grava `LOCAL_FILE` ([InstallRepository.kt](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/packages/PackageInstaller/src/com/android/packageinstaller/v2/model/InstallRepository.kt)). Depende do app que abriu o APK, então não serve de sinal. Nível de API: TODO confirmar na página (a leitura não mostrou "Added in API level"; pelo histórico da plataforma, 33).
- **API 26 a 29:** só existe `getInstallerPackageName` (depreciado na 30, [PackageManager](https://developer.android.com/reference/android/content/pm/PackageManager#getInstallerPackageName(java.lang.String))), sem iniciador nem origem. Um sinal baseado em `InstallSourceInfo` ficaria vazio em quatro dos onze níveis do projeto.
- **A54:** os 13 apps com S1 têm instalador nulo (4), app do sistema (7: os instaladores de pacote do sistema e outros apps do sistema fora da lista de lojas) e app de usuário (2). O de casa inteligente é do instalador de pacotes do sistema.

### 3. Instalação recente ou atualização recente
- `PackageInfo.firstInstallTime` é "The time at which the app was first installed" e `lastUpdateTime` é "The time at which the app was last updated" ([PackageInfo](https://developer.android.com/reference/android/content/pm/PackageInfo)). Os dois existem desde a API 1 e já estão no `InstalledApp` (SPEC-011). **Não precisa de API nova, e a API 26 funciona igual.**
- **O golpe é usado logo depois de instalado:** o SuperCard X é instalado durante a ligação, e em seguida vem "NFC Data Capture" (Cleafy). O PhantomCard, depois de instalado, "First, PhantomCard asks victim to present a card" (ThreatFabric). O NGate chega por SMS depois da ligação do falso funcionário do banco (ESET 2024). Nenhum relatório fala em atualização do app de golpe.
- **A54:** dos 52 apps com S6, 38 tinham só atualização e 14 instalação recente. **Nenhum dos 13 apps com S1 foi instalado nos últimos 7 dias**, e os 3 com S1 e S2 foram instalados há mais de um ano.
- **Conclusão:** o S6 deve separar instalação de atualização. Para o score, só a instalação importa.

### 4. INTERNET e modo leitor
- **INTERNET:** todo relay precisa dela (o SuperCard X fala com o servidor por HTTP com mTLS, segundo a Cleafy), mas os apps legítimos também pedem, inclusive o de casa inteligente. Pior: as iscas da §11 **não têm INTERNET** (ADR-024), então "vermelho exige INTERNET" deixaria as cinco iscas sem vermelho. **Rejeitada.**
- **Modo leitor:** `enableReaderMode` é chamado em tempo de execução, enquanto a Activity está na frente ([NfcAdapter](https://developer.android.com/reference/android/nfc/NfcAdapter#enableReaderMode(android.app.Activity,%20android.nfc.NfcAdapter.ReaderCallback,%20int,%20android.os.Bundle))). Não há declaração no manifesto, e a lista pública do `NfcAdapter` não tem chamada que diga se outro app usa o modo leitor. Só o despacho de tags por intent (`ACTION_TECH_DISCOVERED`) é declarado no manifesto ([advanced NFC](https://developer.android.com/guide/topics/connectivity/nfc/advanced-nfc)), e o relay não precisa dele. **Não dá para detectar sem rodar o app.**

### 5. Apps legítimos com NFC fora da loja
- **No A54:** 3 apps com S1 e S2, todos instalados há mais de um ano, nenhum com S9, S3, S4, S7 ou S8. O traço comum é a **idade da instalação**.
- **Assinatura de fabricante conhecido:** exigiria ler o certificado no inventário (`signingInfo` com `GET_SIGNING_CERTIFICATES` na API 28+, `signatures` abaixo; #65) e uma lista de SHA-256 por fabricante, com fonte para cada valor. Não foi achada fonte publicada para esses certificados. Fica como alternativa C, fora do MVP.
- **Ausência de nome de banco:** vale para os 3 do A54, mas também para os disfarces brasileiros recentes ("Proteção Cartão(ões)"). Não separa.

## Dados do A54 (sessão de 2026-12-11)
Só o Tap Guard de debug, sem isca, desinstalado no mesmo dia. O banco foi copiado para a pasta temporária da sessão, contado por um script que só imprime números, e apagado. Nenhum nome de app ou de pacote foi registrado. Antes: 111 apps de usuário, nenhum `tapguard`; depois, igual. Tela: **1 vermelho, 12 amarelos, 98 verdes** (111). O score recalculado pelo script bateu com o gravado nos 111.

| Combinação | Apps | Hoje | A | B | C |
|---|---|---|---|---|---|
| nenhum sinal | 20 | verde | verde | verde | verde |
| S6 (atualização) | 15 | verde | verde | verde | verde |
| S6 (instalação) | 13 | verde | verde | verde | verde |
| S5 | 12 | verde | verde | verde | verde |
| **S1** | **8** | amarelo | amarelo | amarelo | amarelo |
| S2 S5 | 7 | verde | verde | verde | verde |
| S2 S5 S6 (atualização) | 6 | verde | verde | verde | verde |
| S5 S6 (atualização) | 6 | verde | verde | verde | verde |
| S2 S6 (atualização) | 5 | verde | verde | verde | verde |
| S2 | 4 | verde | verde | verde | verde |
| **S1 S2** | **2** | amarelo | amarelo | amarelo | amarelo |
| S2 S6 S8 (atualização) | 2 | verde | verde | verde | verde |
| **S1 S2 S5 S6 (atualização)** | **1** | **vermelho** | amarelo | amarelo | amarelo |
| **S1 S5** | **1** | amarelo | amarelo | amarelo | amarelo |
| **S1 S6 (atualização)** | **1** | amarelo | amarelo | amarelo | amarelo |
| outras 8 combinações sem S1, um app cada (S2 S3 S5; S2 S3 S5 S6 atualização; S2 S3 S5 S8; S2 S3 S6 atualização; S2 S5 S6 instalação; S2 S5 S8; S2 S8; S8) | 8 | verde | verde | verde | verde |
| **Total** | **111** | **1 / 12 / 98** | **0 / 13 / 98** | **0 / 13 / 98** | **0 / 13 / 98** |

Os apps sem S1 ficam verdes pela regra 3 em todas as alternativas. As quatro mudam só o app de casa inteligente. Os 12 amarelos de hoje são **todos de apps com S1** (8 com só S1); nenhuma alternativa mexe neles (pergunta 3).

## Alternativas

Pesos de hoje: S1 30, S2 15, S3 20, S4 25, S5 10, S6 10, S7 30, S8 10, S9 20. "S6i" é a instalação nos últimos 7 dias e "S6u" é só a atualização.

- **A — Só o S6 e o peso.** O S6 conta só a instalação (`firstInstallTime`), com peso 15. A regra 4 não muda.
- **B — A + acompanhante para o S2 (recomendada).** O mesmo S6 de A. Regra 4: vermelho exige S1 junto com S3 ou S7, **ou** com S2 e pelo menos um de S4, S6 ou S9. Sem isso, teto 59. S5 e S8 nunca liberam o vermelho junto com só S2: nenhuma fonte os liga ao app de relay mínimo.
- **C — B + sinal novo de atualização.** O S6 vira dois sinais: S6 instalação (15) e S10 atualização recente (5, nunca acompanhante). Mantém a informação da atualização para explicar ao usuário (RF-106), mas cria o bit 9 da máscara, um coletor novo e muda a validação da máscara.
- **Rejeitadas:** tirar o S2 da regra 4 (o NGate mínimo nunca ficaria vermelho); só baixar o peso do S5 (o NGate continua em 55); vermelho exigindo INTERNET (as iscas não a têm); sinal pelo `InstallSourceInfo` (seção 2); assinatura de fabricante (seção 5, #65).

### Resultado por perfil

| Perfil | Sinais | Hoje | A | B | C |
|---|---|---|---|---|---|
| **NGate mínimo** (SuperCard X, PhantomCard), recém-instalado: **tem de ser vermelho** | S1 S2 S6i | 55 **amarelo** ✗ | 60 vermelho ✓ | 60 vermelho ✓ | 60 vermelho ✓ |
| NGate mínimo, 8 dias depois | S1 S2 | 45 amarelo | 45 amarelo | 45 amarelo | 45 amarelo |
| NGate com nome de banco da lista (Zimperium: Bradesco, Itaú) | S1 S2 S6i S9 | 75 vermelho | 80 vermelho | 80 vermelho | 80 vermelho |
| NGate com HandyPay (HCE deduzido) | S1 S2 S3 S6i | 75 vermelho | 80 vermelho | 80 vermelho | 80 vermelho |
| **Casa inteligente do A54: não pode ser vermelho** | S1 S2 S5 S6u | 65 **vermelho** ✗ | 55 amarelo ✓ | 55 amarelo ✓ | 59 amarelo ✓ (soma 60, teto) |
| Casa inteligente na semana em que foi instalado | S1 S2 S5 S6i | 65 vermelho | 70 vermelho | 70 vermelho | 70 vermelho |
| App legítimo antigo com sobreposição e SMS | S1 S2 S5 S8 | 65 vermelho | 65 vermelho | 59 amarelo | 59 amarelo |
| App legítimo antigo com sobreposição, SMS e atualização | S1 S2 S5 S8 S6u | 75 vermelho | 65 vermelho | 59 amarelo | 59 amarelo |

O falso positivo da semana da instalação (linha 6) sobra nas três alternativas. Com os sinais que existem, ele não se distingue do NGate mínimo. Ele dura 7 dias, o usuário acabou de instalar o app, e a SPEC-033 resolve o caso individual. No A54, nenhum app com S1 tinha sido instalado na semana.

### Iscas da §11 (instaladas por `adb install`, então com S6i nos primeiros 7 dias)

| Isca | Sinais | Hoje (sem S6 / com S6) | A e B (sem S6 / com S6i) | C (sem S6 / com S6i) |
|---|---|---|---|---|
| `nfcOnly` | S1 S2 | 45 amarela / 55 amarela | 45 amarela / **60 vermelha** | 45 amarela / **60 vermelha** |
| `hce` | S1 S2 S3 | 65 / 75 vermelha | 65 / 80 vermelha | 65 / 80 vermelha |
| `hceDisabled` | S1 S2 S3 | 65 / 75 vermelha | 65 / 80 vermelha | 65 / 80 vermelha |
| `full` | S1 S2 S3 S5 S8 | 85 / 95 vermelha | 85 / 100 vermelha | 85 / 100 vermelha |
| `lookalike` no debug | S1 S2 S9 | 65 / 75 vermelha | 65 / 80 vermelha | 65 / 80 vermelha |
| `lookalike` no release | S1 S2 | 45 / 55 amarela | 45 amarela / **60 vermelha** | 45 amarela / **60 vermelha** |

Muda só a `nfcOnly` (e a `lookalike` no release, que é a mesma combinação): ela é o perfil NGate mínimo e passa a vermelha na semana da instalação. **No emulador do CI e no roteiro do A54, as iscas são sempre recém-instaladas**, então só a coluna "com S6i" acontece. O ponta a ponta fica **sem isca amarela**, e o amarelo de S1 S2 fica coberto pelos testes de unidade (seção "Testes que mudam").

### Os exemplos da §5, antes e depois (B)

| Exemplo | Sinais | Antes | Depois (B) |
|---|---|---|---|
| 1. APK de fora da loja com NFC e HCE | S1 S2 S3 | 30 + 15 + 20 = 65, vermelho | 65, vermelho (igual) |
| 2. Mesmo app, instalado ontem e com acessibilidade | S1 S2 S3 S4 S6 | 30 + 15 + 20 + 25 + 10 = 100, vermelho | 30 + 15 + 20 + 25 + 15 = 105 → 100, vermelho (igual) |
| 3. App de banco da loja oficial com NFC e HCE | S2 S3 | 35 → 29, verde | 35 → 29, verde (igual) |
| 4. Jogo instalado por APK sem NFC | S1 | 30, amarelo | 30, amarelo (igual; issue #96) |
| 5. App de fora da loja com acessibilidade e SMS, sem NFC | S1 S4 S8 | 65 → 59, amarelo | 65 → 59, amarelo (igual) |
| 6 (novo). App de fora da loja só com NFC, instalado hoje (NGate mínimo) | S1 S2 S6 | 30 + 15 + 10 = 55, **amarelo** | 30 + 15 + 15 = **60, vermelho** |
| 7 (novo). Mesmo app oito dias depois | S1 S2 | 45, amarelo | 45, amarelo (igual) |
| 8 (novo). App de fora da loja com NFC e sobreposição, instalado há um ano e atualizado ontem (casa inteligente do A54) | S1 S2 S5 (+ S6 antes) | 30 + 15 + 10 + 10 = 65, **vermelho** | 30 + 15 + 10 = **55, amarelo** (a atualização não dá S6) |

Os cinco exemplos de hoje ficam iguais. O exemplo 2 muda a soma (105 em vez de 100) e continua 100 pelo teto.

### Comparação

| | A | B | C |
|---|---|---|---|
| NGate mínimo vermelho | sim, no limite (60) | sim, no limite (60) | sim, no limite (60) |
| App do A54 amarelo | sim | sim | sim |
| Robustez a outra permissão comum (S5, S8) num app antigo com S1 S2 | não: S1 S2 S5 S8 = 65, vermelho | **sim: teto 59 sem sinal de golpe** | sim |
| Sinal novo / bit novo / coletor novo | não | não | **sim** (bit 9, coletor, validação da máscara, dez coletores no Hilt) |
| Muda a regra 4 | não | sim | sim |
| Estimativa (código + testes + margem) | ~200 | **~300** | ~480 |

**Recomendação: B.**
- O vermelho com só S2 passa a depender de um marcador de golpe com fonte: instalação recente (Cleafy, ThreatFabric, ESET), acessibilidade (RatOn) ou nome de banco (ESET, Zimperium).
- Em A, qualquer app legítimo antigo com S1, S2 e duas permissões comuns volta a ser vermelho.
- C repete B no nível e só acrescenta o S10 para explicação, com custo perto de 500 linhas. O RF-106 pode explicar "atualizado recentemente" sem que isso seja um sinal do score.

Em B, o peso do S6 sobe de 10 para 15, porque sem isso o NGate mínimo fica em 55. Subir o S2 para 20 também daria 60 em B, mas:
- mudaria o score dos exemplos 1 e 3 da §5 e o score base das cinco iscas (todas têm S2);
- levaria todo app antigo com S1 e S2 de 45 a 50.

Com o S6 em 15, só muda o que tem instalação recente, que é o marcador do golpe.

## Decisões

| Item | Decisão |
|------|---------|
| Perfil NGate que tem de ser vermelho | **Decisão do usuário, 2026-12-11:** S1, S2 e instalação recente (S6 por instalação). Depois de 7 dias, S1 e S2 voltam a amarelo (45); a vigia (F3, RF-302) avisa na instalação |
| Alternativa da regra 4 e dos pesos | **Decisão do usuário, 2026-12-11: B** |
| Nome do S6 | **Decisão do usuário, 2026-12-11:** sinal e coletor renomeados para "instalado recentemente". O identificador S6 e o bit 5 continuam; o nome do enum não é gravado (só o bit). O ADR-026 explica a mudança de sentido e traz a frase pedida pelo usuário na aprovação (2026-12-11): as varreduras gravadas antes da SPEC-023 têm o bit 5 com o sentido antigo ("instalado ou atualizado"), e a SPEC-050, ao comparar varreduras, precisa saber disso. Hoje não afeta nada, porque o app não foi lançado e o banco guarda só as últimas 10 |
| Amarelos só com S1 | **Decisão do usuário, 2026-12-11:** fora desta spec, na issue #96 (Backlog) |
| Ponta a ponta sem isca amarela | No CI (e no roteiro do A54) as iscas são sempre recém-instaladas, então todas têm S6 por instalação, e a `nfcOnly` vira vermelha (60). **O ponta a ponta fica sem isca amarela.** O amarelo de S1 e S2 fica coberto só pelos testes de unidade do motor (S1 S2 = 45; casa inteligente = 55) e do coletor (atualização sem instalação não dá S6) |
| Sessão no A54 | **Liberada pelo usuário, 2026-12-11**, feita no mesmo dia, sem isca, app desinstalado e dados apagados |
| API nova do Android | Nenhuma nas três alternativas: `firstInstallTime` já está no `InstalledApp`. `InstallSourceInfo` (API 30) e `getPackageSource` foram estudados e rejeitados (seção 2). A API 26 funciona igual |
| Onde ficam as mudanças | Peso e regra no `core-domain` (`RiskScoreConfig`, `WeightedRiskScorer`); coletor no `core-detection`, sem `android.*` (como hoje) |
| §5 e §11 | Só neste plano por enquanto; a especificação muda na implementação |

## Gap analysis

| # | Categoria | Lacuna | Classificação | Resolução |
|---|-----------|--------|---------------|-----------|
| 1 | Regra | Qual perfil NGate tem de ser vermelho: S1 S2 está contido nos sinais do app do A54, e o score só sobe com sinais a mais | 🔴 Bloqueante | Decidido: S1, S2 e instalação recente |
| 2 | Regra | Alternativa A, B ou C | 🔴 Bloqueante | Decidido: B |
| 3 | Regra | S8 como acompanhante do S2 na regra 4 de B | 🟡 Não bloqueante | Fora: nenhuma fonte liga SMS ao app de relay mínimo (a Cleafy diz o contrário); o RatOn manda SMS pela acessibilidade, que já é o S4 (assumption) |
| 4 | Regra | Janela do S6 | 🟡 Não bloqueante | Continua 7 dias, inclusivo, horário no futuro conta (ADR-019) |
| 5 | Dados | Nome do sinal e do coletor (`RECENTLY_INSTALLED_OR_UPDATED`, `RecentInstallOrUpdateCollector`) | 🟡 Não bloqueante | Decidido: renomear para "instalado recentemente", mesmo identificador S6 e mesmo bit 5. O identificador exato no Kotlin fica com o architect (por exemplo, `RECENTLY_INSTALLED` e `RecentInstallCollector`) |
| 6 | Dados | Apps transferidos para um aparelho novo (Smart Switch) ganham `firstInstallTime` novo | 🟡 Não bloqueante | Limitação no ADR: um app com S1 e S2 copiado fica vermelho na primeira semana; os bancos copiados por clonador já não têm S1 (SPEC-019) |
| 7 | Testes | `adb install -r` mantém o `firstInstallTime` | 🟡 Não bloqueante | O script do ponta a ponta reinstala com `-r`. No CI, o emulador começa limpo. No A54, as iscas são desinstaladas no mesmo dia (runbook). Assim o S6 por instalação sempre aparece, e a `nfcOnly` passa a exigi-lo (seção "Testes que mudam"). Uma isca esquecida no aparelho por mais de 7 dias derruba o teste em vez de passar calada |
| 8 | Escopo | 12 amarelos (11% dos apps) | 🟡 Não bloqueante | Decidido: issue #96, fora desta spec |
| 9 | Testes | C-10 (`lookalike` no release, adiada para a SPEC-031) | 🟡 Não bloqueante | Com a B, a `lookalike` no release recém-instalada tem S1 S2 S6 = 60, **vermelha**: o nível deixa de provar que o release não tem o banco fictício. A C-10 da SPEC-031 tem de conferir a **ausência do S9** nos sinais, não o nível. Fica registrado no plano da SPEC-022 (linha C-10) e na issue da SPEC-031 na implementação |

## Algoritmo (alternativa B)

1. `soma = min(Σ peso(s), 100)`, com S6 = 15.
2. **Regra 2:** igual (só o nível).
3. **Regra 3:** igual (sem S1, sem S7 e sem S9: teto 29).
4. **Regra 4 (nova):** pode ser vermelho se `S1 ∈ signals` e (`S3` ou `S7` ∈ `signals`, ou `S2 ∈ signals` e algum de `S4`, `S6`, `S9` ∈ `signals`). Senão, teto 59.
5. **Nível:** igual.

As regras 3 e 4 continuam tetos que comutam. Um app sem S1 continua nunca vermelho.

**Coletor do S6:** devolve o sinal quando `firstInstallTime` não é anterior a `clock.instant() − 7 dias`. `lastUpdateTime` deixa de ser lido. O limite inclusivo e o futuro contando continuam.

## Testes com nome próprio (motor, `core-domain`)
São escritos à mão como os cinco exemplos de hoje, sem ler o `RiskScoreConfig`:
- **NGate mínimo:** S1, S2 e S6 (por instalação) dão **exatamente 60, vermelho**. Guarda o limite: mexer em qualquer um dos três pesos, ou tirar o S6 dos acompanhantes da regra 4, derruba o teste.
- **Casa inteligente do A54:** S1, S2 e S5 (o S6 só por atualização não entra) dão **55, amarelo**. No coletor, um teste com instalação há 400 dias e atualização há 2 dias não dá S6, então o mesmo app real não ganha o sinal.
- **Casa inteligente na semana da instalação (limitação registrada):** S1, S2, S5 e S6 (por instalação) dão **70, vermelho**. O teste não é um defeito a corrigir: ele registra que, com os sinais que existem, esse caso não se distingue do NGate mínimo (ADR-026). Se uma spec futura achar como separar, este teste muda de expectativa.
- **S2 com S1 e permissões comuns:** S1, S2, S5 e S8 dão **59, amarelo** (soma 65, teto da regra 4).

## Testes que mudam

**Unidade (`core-domain`, `core-detection`):**
- `WeightedRiskScorerExamplesTest`: os cinco exemplos ficam com o mesmo resultado; entram os quatro testes acima e o exemplo 7 (S1 S2 = 45, amarelo).
- `WeightedRiskScorerTableTest`: as linhas com S6 mudam de soma (P6: 10 → 15; C06 "S9 S6": 30 → 35; C12 "S1 S3 S6": 60 → 65; C15 "S1 S5 S6 S8": soma 65, continua 59). As linhas que existiam para testar o limite exato (C06 em 30, C12 em 60, C15 em 60) ganham outra combinação que volte a cair no limite. Entram as linhas da regra 4 nova: S1 S2 S5, S1 S2 S5 S8, S1 S2 S4, S1 S2 S6, S1 S2 S9 e S1 S2 S5 S8 S6.
- `RecentInstallOrUpdateCollectorTest` (renomeado com o coletor): "old install with update two days ago yields s6" e "old install with update in the future yields s6" passam a **não** dar S6. A instalação recente, o limite de 7 dias e o futuro continuam.
- `SignalTest`, `DetectionModuleTest` e `ScanDeviceEndToEndTest`: só o nome do sinal ou do coletor. Os nove sinais continuam dando 100 e vermelho.

**Instrumentados (`app/src/androidTest`, job "Ponta a ponta" do CI e roteiro do A54):**

| Teste | Hoje | Depois (B) |
|---|---|---|
| `DecoyScanTest.nfcOnlyIsYellowWithS1AndS2` | `NFC_ONLY` amarela, score 45 ou 55 (S6 aceito) | **Muda de nome e de expectativa**, por exemplo `nfcOnlyIsRedWithS1S2AndRecentInstall`. `NFC_ONLY` passa a exigir o S6 nos sinais esperados, com nível **vermelho** e score **60** |
| `DecoyScanTest.hceIsRedWithS1S2AndS3AndNeverS7`, `hceDisabledIsRedWithS3FromTheDisabledService`, `fullIsRedWithS1S2S3S5AndS8WithoutS4`, `lookalikeIsRedWithS9InTheDebugBuild` | vermelhas; score base + 10 com S6 | Mesmo nome e mesmo nível; com S6, score base + **15** (`hce` e `hceDisabled` 80, `full` 100, `lookalike` 80) |
| `HceCasesTest` (os dois casos) | usa a regra de `DecoyScan` com `HCE` | Muda só pelo peso do S6 em `DecoyScan` (80); mesmo nível |
| `FullAccessibilityScanTest` | S4 e score 100 | Igual (100 pelo teto) |
| `HomeScreenTest` | semáforo não verde com as iscas | Igual (passa a ser vermelho por mais iscas, e o teste pede só "não verde") |
| `DeviceScanTest` (só no aparelho) | bancos e carteiras da loja verdes | Igual (regra 3) |

Arquivos de apoio que mudam: `DecoyVariant` (`NFC_ONLY` com S6 esperado e nível vermelho; KDoc do S6) e `DecoyScan` (peso do S6 de 10 para 15 na conta do score esperado).

**O ponta a ponta fica sem isca amarela.** O amarelo de S1 e S2 fica coberto só pelos testes de unidade: S1 S2 = 45 e casa inteligente = 55 no motor, e atualização sem instalação não dando S6 no coletor. Isso vai para o ADR-026 e para a §11.

**C-10 (adiada para a SPEC-031):** a `lookalike` no release recém-instalada passa a **vermelha (60)**. A C-10 deixa de conferir o nível e passa a conferir a ausência do S9 nos sinais (gap 9).

## §5 e §11 propostas (entram na especificação na implementação)

**§5, tabela:**
- S6: "Instalado nos últimos 7 dias (atualização não conta)", peso **15**.

**§5, regra 4:**
- "Vermelho exige S1 junto com S3 ou S7, ou junto com S2 e pelo menos um de S4, S6 ou S9. Sem isso, o teto é amarelo (59)."

**§5, como as regras se combinam:**
- "S2 com S1 só chega ao vermelho com um sinal de golpe: instalação recente, acessibilidade ou nome de banco. Sobreposição e SMS sozinhos não bastam (ADR-026, SPEC-023)."

**§5, exemplos novos:**
- "App de fora da loja só com NFC, instalado hoje: 30 + 15 + 15 = 60, vermelho."
- "Mesmo app oito dias depois: 45, amarelo."
- "App de fora da loja com NFC e sobreposição, instalado há um ano e atualizado ontem: 55, amarelo."

**§11:**
- `nfcOnly`: "Esperado: S1, S2 e S6 (instalada há menos de 7 dias), vermelha (60), o perfil mínimo do golpe tipo NGate (SPEC-023). Depois de 7 dias, S1 e S2, amarela (45)."
- `lookalike`: "no debug do Tap Guard, S1, S2, S6 e S9, vermelha; no release, S1, S2 e S6, também vermelha (60), sem o S9."
- A frase "Logo depois de instalar, o S6 (recência) também aparece, sem mudar o nível" passa a: "Logo depois de instalar, o S6 (instalação recente) também aparece. Ele muda o nível só da `nfcOnly` e da `lookalike` no release, que passam a vermelhas."
- Parágrafo novo no ponta a ponta: "No CI e no aparelho as iscas são sempre recém-instaladas, então todas ficam vermelhas: **o ponta a ponta não tem isca amarela.** O amarelo de um app de fora da loja só com NFC (S1 e S2, 45) e o do app que só foi atualizado (S1, S2 e S5, 55) são cobertos pelos testes de unidade do motor e do coletor do S6."
- Na lista de não conferidos: a C-10 (SPEC-031) confere a ausência do S9 na `lookalike` do release, não o nível.

## Tasks (alternativa B)
1. [x] `core-domain`: peso do S6 para 15 e KDoc; regra 4 com o acompanhante; S6 renomeado para "instalado recentemente", mesmo bit 5 (o architect fixa o identificador).
2. [x] `core-domain` testes: os quatro testes com nome próprio, o exemplo 7, os cinco exemplos sem mudança de resultado e a tabela (seção "Testes que mudam"); conferir as mutações.
3. [x] `core-detection`: coletor renomeado, só com `firstInstallTime`; testes (instalação antiga com atualização recente ou no futuro não dá S6; instalação recente dá; limite de 7 dias; futuro).
4. [x] `app`: Hilt (nome do coletor); `DecoyVariant` (`NFC_ONLY` com S6 esperado, vermelha, 60) e `DecoyScan` (peso 15); `DecoyScanTest.nfcOnlyIsYellowWithS1AndS2` renomeado; rodar no CI (job "Ponta a ponta").
5. [x] Documentação: §5 (S6, regra 4, exemplos 6 a 8) e §11 (níveis da `nfcOnly` e da `lookalike` no release, ponta a ponta sem isca amarela, C-10); ADR-026 (fontes, mudança de sentido do S6, limitação da semana de instalação); consequências nos ADR-019, ADR-022 e ADR-024; linha C-10 no plano da SPEC-022; READMEs e contexto.
6. [x] A54: nova varredura só com o app (sem isca), contagem antes (1/12/98, desta sessão) e depois; registro no runbook.

## Estimativa
Alternativa B: cerca de 60 linhas de código (regra 4, peso, coletor, renomeação) e 170 de testes (tabela, exemplos, coletor, iscas), mais 70 de margem nos testes (a SPEC-017 estimou 380 e a SPEC-016 passou 20% da estimativa). Total: **~300 linhas, abaixo de 500: um PR, sem batches.** A: ~200. C: ~480, perto do limite, com risco de passar.

## Risks & open questions
- O NGate mínimo fica vermelho no limite exato (60). Um peso mexido depois (S1, S2 ou S6) o derruba: o teste com nome próprio guarda isso.
- Falso positivo na semana de instalação de um app legítimo com S1 e S2 (limitação com teste próprio), e em apps transferidos para aparelho novo.
- O ponta a ponta perde a única isca amarela; uma regressão que deixe S1 S2 vermelho sem S6 só é pega pelos testes de unidade.
- A dedução de que o HandyPay declara HCE não tem fonte direta; não muda o resultado (fica vermelho por S1 S2 S6i em B).
- TODO: confirmar o nível de API de `getPackageSource` na página da documentação (não muda a decisão: rejeitado).

## Acceptance criteria
- [x] Perfil NGate mínimo (S1 S2 S6 por instalação) exatamente em 60, vermelho, com teste de nome próprio
- [x] Perfil do app de casa inteligente (S1 S2 S5, S6 só por atualização) em 55, amarelo, com teste no motor e no coletor
- [x] O mesmo app na semana da instalação (S1 S2 S5 S6) em 70, vermelho, com teste de nome próprio que registra a limitação
- [x] Atualização recente sem instalação recente não gera S6
- [x] S2 com S1 e só S5 ou S8 fica com teto 59; com S4, S6 ou S9 pode ser vermelho
- [x] Os cinco exemplos da §5 com o mesmo resultado antes e depois; exemplos 6 a 8 novos
- [x] Ponta a ponta: `nfcOnlyIsYellowWithS1AndS2` renomeado e com expectativa vermelha (60, S6 exigido); as outras iscas vermelhas com score base + 15; sem isca amarela, registrado no ADR-026 e na §11; verde no emulador da API 37 (10 de 10); job "Ponta a ponta" do CI: a conferir no PR
- [x] C-10 (SPEC-031) passa a conferir a ausência do S9 na `lookalike` do release, registrado no plano da SPEC-022
- [x] ADR-026 com fonte para cada sinal e peso alterados; §5 e §11 atualizadas
- [x] Nova varredura no A54 com a contagem por nível antes (1/12/98) e depois
- [x] ktlint, detekt, Kover e testes passam

## Execução (2026-12-11)

- **Commits:** renomeação (`git mv` do coletor e do teste), regra 4 com o S6 em 15, coletor só pela instalação, testes de unidade com o plano de testes, iscas do ponta a ponta, documentação e o ajuste do review (glossário).
- **Testes:** `core-domain` 93 (exemplos 10, tabela 43), coletor 9; `./gradlew build koverVerify` verde, com ktlint, detekt, o lint de cada variante e a cobertura do `core-domain` em 97,1%.
- **Mutações:** 8 de 8 pegas, mais a opcional no emulador (`spec-023-calibrar-regra-4-tests.md`).
- **Emulador da API 37:** 10 de 10 verdes; `nfcOnly` S1 S2 S6, 60, RED; `hce`, `hceDisabled` e `lookalike` 80; `full` 100.
- **A54 (só o app de debug, sem isca, desinstalado no mesmo dia):** antes 1 / 12 / 98, depois **0 / 13 / 98**, como esperado. 111 apps; nenhum score diferente da regra nova. O antigo vermelho ficou S1 S2 S5, 55, amarelo (só atualizado na semana: sem S6). 38 apps atualizados na semana sem instalação na semana não ganharam S6. Amarelos: 9 só com S1, 2 com S1 S2 (45), 1 com S1 S5 (40), 1 com S1 S2 S5 (55); os só com S1 seguem na #96. Registro no runbook.
- **Tamanho:** diff dos `.kt` contra a `main` +182/−85; sem contar a renomeação do coletor (38 linhas que o Git mostra como apagadas e criadas), cerca de +160/−60, perto da estimativa do arquiteto (~155) e abaixo dos 300 da spec.
