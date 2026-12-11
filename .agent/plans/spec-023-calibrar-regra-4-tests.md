# Test Plan: SPEC-023 Calibrar a regra 4

> Fonte: `test-strategy` de `.agent/specs/contracts/spec-023-calibrar-regra-4.contract.toon` (versão 1.0) e critérios de `.agent/specs/acceptance/spec-023-calibrar-regra-4.acceptance.toon` (versão 1.0) · 2026-12-11
> Alvos: o motor no `core-domain` (JUnit 5: exemplos e perfis com nome próprio, tabela), o coletor do S6 no `core-detection` (JUnit 4, sem Robolectric) e as iscas no ponta a ponta (`app/src/androidTest`). Nenhuma dependência nova, nenhum utilitário novo.

## Scope
- **Perfis com nome próprio** (AC-001 a AC-005): NGate mínimo em 60, o mesmo 8 dias depois em 45, casa inteligente só atualizada em 55, casa inteligente na semana da instalação em 70 (limitação registrada), S1 S2 S5 S8 em 59.
- **Exemplos da §5** (AC-009): os cinco com o mesmo resultado; o exemplo 2 passa a somar 105 e fica em 100.
- **Tabela** (AC-005 a AC-008): a regra 4 nova em cada caminho (sinal de cartão, S2 com cada acompanhante, S2 sem acompanhante, acompanhantes sem S1) e os limites 30, 59 e 60 refeitos com o peso 15.
- **Coletor do S6** (AC-010): só a instalação conta; as duas atualizações (recente e no futuro) deixam de dar o sinal.
- **Ponta a ponta** (AC-012, AC-013): a `nfcOnly` vermelha em 60 com o S6 exigido; as outras com o score base + 15. Roda no job "Ponta a ponta" do CI e no emulador da API 37 (passo 7 do fluxo).
- **Fora (contrato, `excluded`):** `core-data` (máscara pelo bit, sem mudança), `decoy-app` (iscas iguais), interface.

## Padrões seguidos (pattern analysis)
- **`WeightedRiskScorerExamplesTest`:** um `@Test` por exemplo, nome entre crases em inglês, `RiskResult` inteiro no `assertEquals`, `anInstalledApp(packageName = "com.example.app")`.
- **`WeightedRiskScorerTableTest`:** `Case` com id e descrição, sinais escritos como na §5 e mapa escrito à mão; nunca lê o `RiskScoreConfig`.
- **`RecentInstallCollectorTest`** (antes `RecentInstallOrUpdateCollectorTest`): `Clock.fixed`, `appInstalledAt` com as duas datas iguais e `anInstalledApp` com datas diferentes, `runTest`.
- **`DecoyVariant` e `DecoyScan.assertDecoy`:** valores das iscas escritos à mão, regra "contém e nunca", score `min(100, baseScore + peso do S6)`.

## Unit tests

### Motor: perfis e exemplos — `core-domain/src/test/.../risk/WeightedRiskScorerExamplesTest.kt`
| # | Scenario | Expected result | AC |
|---|----------|-----------------|----|
| 1–5 | os cinco exemplos da §5 | 65 RED; 100 RED; 29 GREEN; 30 YELLOW; 59 YELLOW (sem mudança) | AC-009 |
| 6 | minimal NGate profile just installed is exactly 60 red | S1 S2 S6 → 60, RED | AC-001 |
| 7 | minimal NGate profile eight days later is 45 yellow | S1 S2 → 45, YELLOW | AC-002 |
| 8 | smart home app only updated is 55 yellow | S1 S2 S5 → 55, YELLOW | AC-003 |
| 9 | smart home app in its install week is 70 red as a known limitation | S1 S2 S5 S6 → 70, RED (KDoc: limitação do ADR-026) | AC-004 |
| 10 | NFC permission with overlay and SMS is capped at 59 yellow | S1 S2 S5 S8 → 59, YELLOW | AC-005 |

### Motor: tabela — `core-domain/src/test/.../risk/WeightedRiskScorerTableTest.kt`
Linhas que mudam (as outras ficam iguais):

| Linha | Antes | Depois |
|---|---|---|
| P6 | S6 → 10 GREEN | S6 → 15 GREEN |
| C06 | S9 exception reaches 30: S9 S6 → 30 | S9 exception reaches 30: **S9 S5** → 30 YELLOW |
| C12 | exactly 60 with NFC: S1 S3 S6 → 60 RED | exactly 60 with S3: **S1 S3 S5** → 60 RED |
| C14 | S2 alone is enough: S1 S2 S5 S8 → 65 RED | **S2 needs a companion**: S1 S2 S5 S8 → **59 YELLOW** |
| C15 | exactly 60 without NFC: S1 S5 S6 S8 → 59 | exactly 60 without card signal or S2: **S1 S5 S9** → 59 YELLOW |
| C20 | — | S2 without companion below cap: S1 S2 S5 → 55 YELLOW |
| C21 | — | S2 companion S4: S1 S2 S4 → 70 RED |
| C22 | — | S2 companion S6 exactly 60: S1 S2 S6 → 60 RED |
| C23 | — | companions with overlay and SMS: S1 S2 S5 S8 S6 → 80 RED |
| C24 | — | companions need S1: S2 S4 S9 → 59 YELLOW |
| C25 | — | card signal needs no companion: S1 S3 S5 S8 → 70 RED |

### Coletor — `core-detection/src/test/.../signal/RecentInstallCollectorTest.kt`
| # | Scenario | Expected result | AC |
|---|----------|-----------------|----|
| 1 | install one day ago yields s6 | S6 | AC-010 |
| 2 | install thirty days ago yields nothing | vazio | AC-010 |
| 3 | old install with update two days ago yields nothing (**invertido**) | vazio | AC-010 |
| 4 | install exactly seven days ago yields s6 | S6 | AC-010 |
| 5 | install seven days and one milli ago yields nothing | vazio | AC-010 |
| 6 | install in the future yields s6 | S6 | AC-010 |
| 7 | old install with update in the future yields nothing (**invertido**) | vazio | AC-010 |
| 8 | same app against two clocks | S6 e vazio | AC-010 |
| 9 | yields only s6 for app with all batch signals | S6 | AC-010 |

## Integration tests

### Ponta a ponta — `app/src/androidTest/.../scan/` (job "Ponta a ponta", APIs 26, 31 e 34; emulador da API 37)
| # | Test | Expected result | AC |
|---|------|-----------------|----|
| 1 | `DecoyScanTest.nfcOnlyIsRedWithS1S2AndRecentInstall` (antes `nfcOnlyIsYellowWithS1AndS2`) | contém S1 S2 S6; nunca S3 S4 S5 S7 S8 S9; 60 RED | AC-012 |
| 2 | `hceIsRedWithS1S2AndS3AndNeverS7`, `hceDisabledIsRedWithS3FromTheDisabledService`, `fullIsRedWithS1S2S3S5AndS8WithoutS4`, `lookalikeIsRedWithS9InTheDebugBuild` | RED; com S6, 80, 80, 100 e 80 | AC-013 |
| 3 | `HceCasesTest` (os dois casos) | RED, 80 (só o peso muda em `DecoyScan`) | AC-013 |
| 4 | `FullAccessibilityScanTest`, `HomeScreenTest` | sem mudança (100; não verde) | AC-013 |

Arquivos de apoio: `DecoyVariant` (`NFC_ONLY` com `RECENTLY_INSTALLED` em `expected`, `level = RED`, KDoc) e `DecoyScan` (`RECENT_WEIGHT = 15`, KDoc). **O ponta a ponta fica sem isca amarela**; o amarelo de S1 S2 está nos testes 7, 8 e 10 do motor, na C10 e na C20, e nos testes 3 e 7 do coletor.

## Edge cases
- NGate mínimo no limite exato (60): exemplo 6 e C22.
- Soma acima do teto com S2 sem acompanhante (C14, exemplo 10) e acompanhantes sem S1 (C24).
- Atualização no futuro com instalação antiga (coletor 7).

## Test data & fixtures
- `anInstalledApp(packageName = "com.example.app")`, `ScoringContext(emptySet())`; `Clock.fixed(NOW, UTC)`.

## Infrastructure
- Motor e coletor: JVM, sem Robolectric. Ponta a ponta: emulador (CI e API 37 local) com as iscas por `adb install`; nunca a `full` no A54.

## Mutation Check
Controle sem mutação primeiro. Uma mutação por vez, substituição exata (com o fim de linha do arquivo), resultados anteriores apagados, só valem os XML mais novos que o início da rodada, e o arquivo é restaurado em `finally`. Script em Python fora do repositório; nenhuma mutação é commitada, e o `git status` ficou limpo no fim. Rodada em 2026-12-11: **8 de 8 pegas**, nenhuma sobreviveu, nenhuma parou na compilação.

| # | Mutação (produção) | Têm de cair | Resultado |
|---|---|---|---|
| 0 | Controle, sem mutação | nada | `core-domain` 93 testes e coletor 9, nenhum caiu |
| 1 | Regra 4 antiga: S1 com S2, S3 ou S7 | C14; NFC permission with overlay and SMS | **Pega:** caíram os 2 previstos; C20 (55) e C24 (sem S1) passaram, como previsto |
| 2 | Sem `RECENTLY_INSTALLED` nos acompanhantes | minimal NGate; C22; C23; smart home in its install week | **Pega:** caíram os 4 previstos |
| 3 | Sem `ACCESSIBILITY_SERVICE_ENABLED` nos acompanhantes | C21 | **Pega:** caiu C21 |
| 4 | Sem `BANK_LOOKALIKE` nos acompanhantes | C18 | **Pega:** caiu C18 |
| 5 | `RECENTLY_INSTALLED_WEIGHT = 10` | P6; minimal NGate; C22; smart home in its install week | **Pega:** caíram os 4 previstos e C23 (75 contra 80). A semana da instalação cai pelo score (65 contra 70), com o mesmo nível |
| 6 | Coletor com `maxOf(firstInstallTime, lastUpdateTime)` | old install with update two days ago; old install with update in the future | **Pega:** caíram os 2 previstos (rodada só do `RecentInstallCollectorTest`) |
| 7 | `OVERLAY_PERMISSION` nos acompanhantes | C14; NFC permission with overlay and SMS | **Pega:** caíram os 2 previstos |
| 8 | Acompanhante exigido também para S3 e S7 | C12; C13; C25 | **Pega:** caíram os 3 previstos, mais o exemplo 1 e T1, T7 e T8 (S1 S2 S3, sem acompanhante) |
| 9 (opcional) | `RECENT_WEIGHT = 10` no `DecoyScan`, emulador API 37 | `nfcOnlyIsRedWithS1S2AndRecentInstall` (e as outras com S6) | **Pega (2026-12-11):** caíram os cinco do `DecoyScanTest`, cada um esperando 5 a menos (`nfcOnly` 55 contra 60; `hce`, `hceDisabled` e `lookalike` 75 contra 80; `full` 95 contra 100) |

## Ponta a ponta no emulador (2026-12-11)

`Medium_Phone_API_37.0` (API 37), sozinho no adb (o A54 com a depuração sem fio desligada), `bash .github/scripts/ponta-a-ponta.sh rodar` com as cinco iscas: **10 de 10 verdes** (`DecoyScanTest` 5, `HceCasesTest` 2, `FullAccessibilityScanTest` 1, `HomeScreenTest` 2), instalador `null` em todas.

| Isca | Sinais | Score | Nível |
| --- | --- | --- | --- |
| `nfcOnly` | S1 S2 S6 | 60 | RED |
| `hce` | S1 S2 S3 S6 | 80 | RED |
| `hceDisabled` | S1 S2 S3 S6 | 80 | RED |
| `lookalike` (debug) | S1 S2 S6 S9 | 80 | RED |
| `full` | S1 S2 S3 S5 S6 S8 | 100 | RED |
| `full` com a acessibilidade na chave | S1 S2 S3 S4 S5 S6 S8 | 100 | RED |

No fim, as iscas foram desinstaladas e o emulador desligado.
