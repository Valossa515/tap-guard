# Architecture: SPEC-023 Calibrar a regra 4

> Entrada: `.agent/plans/spec-023-calibrar-regra-4.md`, `.agent/specs/features/spec-023-calibrar-regra-4.spec.toon` (FT-023 v1.0), `.agent/specs/acceptance/spec-023-calibrar-regra-4.acceptance.toon` (v1.0)
> Contrato: `.agent/specs/contracts/spec-023-calibrar-regra-4.contract.toon` (v1.0) · 2026-12-11
> Decisões do usuário que valem aqui: alternativa B; S6 renomeado para "instalado recentemente" com o mesmo identificador e o mesmo bit; amarelos só com S1 na #96.

## Summary
Mudança pequena em três módulos, sem arquivo novo de produção, sem dependência nova e sem `@Suppress`:

| Módulo | Arquivo | Mudança |
|---|---|---|
| `core-domain` | `Signal.kt` | `RECENTLY_INSTALLED_OR_UPDATED` → `RECENTLY_INSTALLED`, `bit = 5` (sem mudança), KDoc |
| `core-domain` | `RiskScoreConfig.kt` | `RECENTLY_INSTALLED_OR_UPDATED_WEIGHT = 10` → `RECENTLY_INSTALLED_WEIGHT = 15`; KDoc do S6 e do teto da regra 4 |
| `core-domain` | `WeightedRiskScorer.kt` | Regra 4: `canBeRed` com dois conjuntos privados (sinais de cartão S3 e S7; acompanhantes do S2: S4, S6 e S9); KDoc |
| `core-detection` | `RecentInstallOrUpdateCollector.kt` → `RecentInstallCollector.kt` (`git mv`) | Lê só `firstInstallTime`; KDoc |
| `app` | `DetectionModule.kt` | Nome do coletor |

O score continua `min(soma, 100)` com os tetos 29 e 59 (tetos que comutam). Só muda o conjunto de sinais que permite passar de 59.

## Pattern Analysis
- **Padrões existentes:**
  - **Regras como conjuntos privados no companion do motor:** `TRUSTED_STORE_EXCEPTIONS` e `NFC_SIGNALS` no `WeightedRiskScorer` (SPEC-017). A regra 4 nova continua assim: são regras da §5, não números para calibrar (ADR-022).
  - **Peso como `const val` nomeado pelo sinal**, com `weightOf` exaustivo: os nove `*_WEIGHT` do `RiskScoreConfig`.
  - **Um coletor por sinal, nomeado pelo que detecta, sem `android.*` e com `Clock` injetado:** `RecentInstallOrUpdateCollector(clock)`, `OverlayPermissionCollector`, `SmsPermissionCollector` (SPEC-014, ADR-019).
  - **Tabela escrita à mão, sem ler a configuração:** `WeightedRiskScorerTableTest` (`Case` com id descritivo e mapa `S1..S9`) e `WeightedRiskScorerExamplesTest` (um `@Test` por exemplo, `RiskResult` inteiro no `assertEquals`).
  - **Valores das iscas escritos à mão no ponta a ponta:** `DecoyVariant` (`expected`, `forbidden`, `baseScore`, `level`) e `DecoyScan.assertDecoy` (`baseScore + RECENT_WEIGHT` com S6).
- **Padrão seguido:** os mesmos arquivos, as mesmas formas. Nada novo.

## Revisão do plano (architect)

| Ponto | Plano | Decisão do architect | Muda comportamento? |
|---|---|---|---|
| Identificadores do S6 | "o architect fixa o identificador" | Enum `RECENTLY_INSTALLED` (bit 5), peso `RECENTLY_INSTALLED_WEIGHT`, coletor `RecentInstallCollector`, teste `RecentInstallCollectorTest`. Arquivos renomeados com `git mv`, para o histórico seguir. O nome segue o dos outros sinais (`OVERLAY_PERMISSION` ↔ `OverlayPermissionCollector`) | Não |
| Máscara gravada | Bit 5 continua | `Signal.bit` do S6 = 5; `toBitMask`/`signalsFromBitMask` e o `1.json` não mudam. O `SignalTest` só troca o nome da entrada. O ADR-026 registra que o bit 5 das varreduras anteriores quer dizer "instalado ou atualizado" e some com a retenção de 10 | Não |
| Forma da regra 4 | "S1 e (S3 ou S7, ou S2 e um de S4, S6, S9)" | No `WeightedRiskScorer`: `CARD_SIGNALS = {S3, S7}` substitui `NFC_SIGNALS`, mais `NFC_PERMISSION_COMPANIONS = {S4, S6, S9}`. `canBeRed = S1 ∈ s && (s ∩ CARD_SIGNALS ≠ ∅ \|\| (S2 ∈ s && s ∩ NFC_PERMISSION_COMPANIONS ≠ ∅))`. Uma função privada, sem `when`; complexidade abaixo do limite do detekt | Não (é a regra decidida) |
| Nome do teto da regra 4 | — | `NO_NFC_SIGNAL_CAP` **mantém o nome** (ADR-022 e o `README` o citam). A KDoc passa a dizer "teto da regra 4: sem S1 junto com S3 ou S7, ou com S2 e um de S4, S6 ou S9". Renomear mexeria em três documentos sem mudar nada | Não |
| Coletor | Só `firstInstallTime` | `!app.firstInstallTime.isBefore(clock.instant().minus(WINDOW))`. `WINDOW` e o conjunto `DETECTED` continuam privados; inclusivo e futuro contam (ADR-019) | Não |
| Testes com nome próprio | Quatro e o exemplo 7 | No `WeightedRiskScorerExamplesTest`, junto dos cinco exemplos (que não mudam de resultado). Nomes no contrato. O teste da semana da instalação tem KDoc dizendo que registra uma limitação do ADR-026, não um comportamento desejado | Não |
| Tabela | Linhas com S6 refeitas e linhas novas | Linhas exatas no contrato. **C14** ("S2 alone is enough", S1 S2 S5 S8, 65 vermelho) é a linha que **inverte**: vira "S2 needs a companion", 59 amarelo. Os limites perdidos com o peso 15 voltam com outras combinações: C06 "S9 S5" = 30, C12 "S1 S3 S5" = 60, C15 "S1 S5 S9" = 59 (soma 60 sem sinal de cartão nem S2). Seis linhas novas, C20 a C25 | Não |
| `NFC_ONLY` no ponta a ponta | Vermelha, 60, S6 exigido | `expected` passa a ter `RECENTLY_INSTALLED`, `level = RED`, `baseScore = 45` (sem mudança). A conta `baseScore + RECENT_WEIGHT` dá 60. As outras quatro variantes ficam com o S6 aceito, e só o peso muda (`RECENT_WEIGHT = 15`). O teste vira `nfcOnlyIsRedWithS1S2AndRecentInstall`. Exigir o S6 só na `nfcOnly` é deliberado: é a única variante cujo nível depende dele | Não |
| `adb install -r` no A54 | Gap 7 | Aceito como está: o runbook manda desinstalar as iscas no mesmo dia, e no CI o emulador começa limpo. Uma isca velha derruba o teste da `nfcOnly` com a mensagem "sem [RECENTLY_INSTALLED]" em vez de passar calada | Não |
| Documentos históricos | C-10 no plano da SPEC-022 | Além da linha C-10 de `spec-022-ponta-a-ponta.md`, a linha do `nfcOnlyIsYellowWithS1AndS2` em `spec-022-ponta-a-ponta-tests.md` ganha nota "renomeado na SPEC-023". Os planos fechados da SPEC-010, 014, 016 e 018 citam o nome antigo e **não** são reescritos: são registro do que foi feito | Não |
| ADRs | ADR-026 e consequências | ADR-026 novo. Notas de "Emenda SPEC-023" no ADR-019 (S6 só por instalação e peso 15; os exemplos de "horário no futuro" refeitos; relógio atrasado continua dando S6 a todos), no ADR-022 (regra 4 substituída pelo ADR-026; `NFC_SIGNALS` → `CARD_SIGNALS` + acompanhantes) e no ADR-024 (`nfcOnly` esperada vermelha) | Não |
| Estimativa | 300 (60 código, 170 testes, 70 margem) | Pelos arquivos do contrato: **~40 de código e ~115 de testes = ~155**. A spec mantém 300 (margem larga, abaixo de 500): um PR | Não |

**Conclusão:** nenhuma decisão de comportamento muda em relação ao plano aprovado. Inconsistências do plano corrigidas no contrato: a tabela citava C15 "continua 59" sem dizer que o limite exato some; o contrato repõe o limite com outra linha.

## Layer Decisions

| Camada | Decisão | Justificativa |
|---|---|---|
| `core-domain` (`risk`, `signal`) | Peso, regra 4 e nome do sinal | Toda a lógica de score fica no `core-domain` (SKILLS.md, ADR-022) |
| `core-detection` (`signal`) | Coletor do S6 lê só `firstInstallTime` | Coletor puro, sem `android.*` (ADR-017, ADR-019) |
| `app` (`di`, `androidTest`) | Nome do coletor no Hilt; valores das iscas | O grafo monta os coletores (ADR-023); o ponta a ponta tem os valores à mão (SPEC-022) |
| `core-data`, `decoy-app` | Sem mudança | Máscara pelo bit; iscas iguais |

## Dependencies
- **Reusando:** `WeightedRiskScorer`, `RiskScoreConfig`, `Signal`, `SignalCollector`, `InstalledApp.firstInstallTime` (desde a SPEC-011), `anInstalledApp` (testFixtures), `DecoyVariant`/`DecoyScan` (SPEC-022).
- **Novas:** nenhuma. Nenhuma API do Android nova (`firstInstallTime` já vem do `PackageInfo` no inventário, API 1).

## Database Changes
Nenhuma. O S6 continua no bit 5 de `app_snapshot.signals`; o `1.json` não muda (a etapa "Schema do Room commitado" do CI confirma).

## Test Strategy Rationale
- **Motor (JUnit 5):** os testes com nome próprio guardam os quatro perfis da decisão (NGate mínimo em 60, casa inteligente em 55, a semana da instalação em 70 como limitação, S1 S2 S5 S8 em 59). A tabela cobre cada acompanhante e cada caminho da regra 4. Nenhum teste lê o `RiskScoreConfig`: mudar o peso do S6 derruba casos.
- **Coletor (JUnit 4, sem Robolectric):** os dois testes de atualização (recente e no futuro) invertem para "não dá S6" e mudam de nome; os de instalação continuam.
- **Ponta a ponta (instrumentado):** muda o `DecoyScanTest` da `nfcOnly` e o peso em `DecoyScan`. Roda no job "Ponta a ponta" (APIs 26, 31 e 34). Sem isca amarela; o amarelo fica na unidade.
- **Conferência por mutação** (local, desfeita sem commit): oito mutações no contrato, cada uma com os testes que têm de cair.
- **Fora:** `core-data` (sem mudança), `decoy-app` (sem mudança), interface (a T2 só mostra contagens).

## Trade-offs & Alternatives Considered
- **Renomear `NO_NFC_SIGNAL_CAP`:** rejeitado (só nome, três documentos a mais).
- **Exigir o S6 em todas as variantes do ponta a ponta:** rejeitado. Só a `nfcOnly` depende dele para o nível; nas outras, exigir o S6 só acrescentaria um modo de falhar.
- **Nível da `nfcOnly` calculado pela presença do S6 (amarela sem, vermelha com):** rejeitado pelo usuário. O ponta a ponta fica explicitamente sem isca amarela.
- **Acompanhantes como dado no `RiskScoreConfig`:** rejeitado. O ADR-022 deixa as regras no motor e só os números na configuração.

## Risks
- **NGate mínimo no limite (60):** guardado pelo teste com nome próprio e pela linha C22; a mutação 5 (peso 10) prova que ele cai.
- **Ponta a ponta sem amarelo:** uma regressão que deixe S1 S2 vermelho sem S6 só aparece na unidade (C10, exemplo 7). Mutação 1 prova que a unidade pega a volta da regra antiga.
- **Isca esquecida no A54 por mais de 7 dias:** o teste da `nfcOnly` cai com mensagem clara. O runbook já manda desinstalar no mesmo dia.
