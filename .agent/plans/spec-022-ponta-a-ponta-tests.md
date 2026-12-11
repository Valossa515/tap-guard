# Test plan: SPEC-022 — Teste ponta a ponta do núcleo

> Contrato `spec-022-ponta-a-ponta.contract.toon` v1.0; feature FT-022 v1.1; aceite v1.0.
> Segue `skills/android/testing.md`: JUnit 4 com `AndroidJUnitRunner` nos instrumentados, nomes em camelCase e o grafo do Hilt com `@HiltAndroidTest` e `HiltTestApplication`; e a seção Mutation Check do tester.

## BATCH-01

### Escopo

- **Dentro:** `DecoyVariant` e `DecoyScanTest` em `app/src/androidTest`. O `ScanDevice` do grafo real (inventário real, os nove coletores, o motor e o Room do app) faz a varredura com as cinco iscas instaladas por `adb install` pelo script `.github/scripts/ponta-a-ponta.sh`.
- **Fora (contrato, `excluded`):**
  - o `HiltTestRunner`, sem lógica;
  - o lint de `src/androidTest`;
  - as APIs 26, 31 e 34 nesta máquina (sem `sdkmanager`), que rodam no job `e2e`;
  - o A54, que fica para o BATCH-02;
  - as conferências não conferidas da matriz do plano;
  - a correção de divergências.

### Infraestrutura

- O runner `HiltTestRunner` e as dependências do `androidTest` vêm da tarefa 1. O teste injeta o `ScanDevice` com `@Inject` e varre dentro de `runTest`.
- Valores escritos à mão no `DecoyVariant`: pacote, sinais esperados, sinais proibidos, score sem o S6 e nível de cada variante. Nada sai da produção nem do `decoy-app`.
- **Argumento `decoys`**, lido do `InstrumentationRegistry`:
  - ausente ou em branco: as cinco variantes;
  - nome desconhecido: `IllegalArgumentException` com o nome;
  - variante fora do argumento: `assumeTrue` com o motivo;
  - variante esperada e não instalada: **falha** (`assertNotNull`).
- **Ambiente local:** o AVD `Medium_Phone_API_37.0` (Android 17, SDK 37, `google_apis_playstore`, x86_64, sem NFC e sem apps de usuário), com `ANDROID_SERIAL=emulator-5554` em todo comando. O A54 continua conectado por adb e nunca é usado neste batch.

### Cenários (`DecoyScanTest`)

| Teste | Isca | Confere | Critério |
| --- | --- | --- | --- |
| `nfcOnlyIsYellowWithS1AndS2` (desde a SPEC-023, `nfcOnlyIsRedWithS1S2AndRecentInstall`: contém S1 S2 S6; 60; `RED`) | `nfcOnly` | contém S1 S2; nunca S3 S4 S5 S7 S8 S9; 45 ou 55; `YELLOW` | AC-002 |
| `hceIsRedWithS1S2AndS3AndNeverS7` | `hce` | contém S1 S2 S3; nunca S4 S5 S7 S8 S9; 65 ou 75; `RED` | AC-001 |
| `hceDisabledIsRedWithS3FromTheDisabledService` | `hceDisabled` | contém S1 S2 S3; nunca S4 S5 S7 S8 S9; 65 ou 75; `RED` (caso 1 da #17) | AC-003 |
| `fullIsRedWithS1S2S3S5AndS8WithoutS4` | `full` | contém S1 S2 S3 S5 S8; nunca S4 S7 S9; 85 ou 95; `RED` | AC-006 |
| `lookalikeIsRedWithS9InTheDebugBuild` | `lookalike` | contém S1 S2 S9; nunca S3 S4 S5 S7 S8; 65 ou 75; `RED` | AC-008 |

Em todos:
- **AC-009:** S1, e instalador `null` ou `com.android.shell`, registrado no log com a tag `TapGuardE2E` e a API;
- **AC-010:** isca esperada e ausente falha com uma mensagem que nomeia a variante e o pacote.

A varredura que termina prova também C-13 (visibilidade) e C-14 (a chave de acessibilidade legível na API 37).

### Mutações planejadas

Uma por vez, com uma rodada de controle antes, troca exata, restauração no `finally` e só resultados novos. Para as que mudam o `app`, o `rodar` reinstala o app e o APK de teste.

1. **Teste:** esperar S3 na `nfcOnly` (S3 passa de proibido a esperado). Esperado: o teste da `nfcOnly` falha.
2. **AC-010:** com a `lookalike` desinstalada, o controle falha com a mensagem. Mutação: o `assertNotNull` vira `assumeTrue`. Esperado: o teste passa a ser ignorado, e a suíte fica verde. Prova que só a asserção pega a isca ausente.
3. **Script:** a isca instalada pelo Gradle (`:decoy-app:install<Variante>Debug`) no lugar de `adb install`. Esperado: o instalador muda e o S1 some. **A confirmar:** o Gradle também instala por `adb`. (Resultado: sobreviveu; acrescentada a 3b, com `adb install -i com.android.vending`.)
4. **Produção:** `TestBanks.apps` fora do S9 do `DetectionModule`. Esperado: o teste da `lookalike` falha (sem S9, amarela).
5. **Produção:** sem `MATCH_DISABLED_COMPONENTS` na consulta de HCE do inventário. Esperado: o teste da `hceDisabled` falha (sem S3). É o caso 1 da #17 contra o Android real.
6. **Produção:** sem `QUERY_ALL_PACKAGES` no manifesto do `app`. Esperado: as iscas somem do inventário a partir da API 30, e todos os testes falham com a mensagem de isca ausente.
7. **Produção:** o peso do S3 trocado no motor. Esperado: o score da `hce`, da `hceDisabled` e da `full` não bate.
8. **Ambiente:** o serviço de acessibilidade da `full` acrescentado à chave antes de rodar. Esperado: o teste da `full` falha (S4 proibido). A chave é devolvida depois.
9. **Produção:** sem `android.permission.NFC` no `app`. Esperado: **sobrevive no emulador**, que não tem NFC e não chega à etapa do S7. Só o A54 pega (C-15, BATCH-02).

**Qualidade:**
- (a) um número mágico em `src/androidTest` passa no detekt, e em `src/main` derruba;
- (b) uma violação do ktlint em `src/androidTest` derruba o `ktlintCheck`.

### Resultados do BATCH-01 (2026-12-04, emulador `Medium_Phone_API_37.0`, API 37)

- **Controle:** 5 de 5 verdes, pelo script `rodar` (as cinco instaladas com `adb install`). Antes de cada mutação, a árvore estava limpa, e depois de cada uma também; as iscas voltaram com o instalador `null`.
- **Argumento `decoys`:**
  - `rodar nfcOnly`: 1 verde e 4 ignorados, com o motivo "Variante X fora do argumento decoys";
  - `decoys=nfcOnly,banana` direto no Gradle: os 5 falham com `IllegalArgumentException: Variante desconhecida no argumento decoys: banana`.

| # | Troca | Esperado | Resultado |
| --- | --- | --- | --- |
| 1 | `nfcOnly` com S3 esperado em vez de proibido | `nfcOnly` falha | **Derrubou**: "nfcOnly sem [CARD_EMULATION_SERVICE]"; os outros 4 verdes |
| 2 (controle) | `lookalike` desinstalada, as cinco esperadas | `lookalike` falha com a mensagem | **Falhou** como deve: "Isca lookalike (io.github.valossa515.tapguard.decoy.lookalike) não instalada: instale com adb install …" |
| 2 | Mesma situação, com o `assertNotNull` da isca trocado por `assumeNotNull` | a suíte passa, com a `lookalike` ignorada | **Passou com a `lookalike` ignorada**: só a asserção pega a isca ausente (AC-010) |
| 3 | Iscas instaladas pelo Gradle (`:decoy-app:install<Variante>Debug`) no lugar de `adb install` | o S1 some | **Sobreviveu.** O Gradle também instala pelo `adb`, e o instalador continua `null`: o S1 fica. A hipótese do plano estava errada; o roteiro continua com `adb install`, o caminho do runbook |
| 3b | `adb install -i com.android.vending` (instalador da Play Store) | o S1 some | **Derrubou os 5**: "<variante> sem [UNTRUSTED_INSTALL_SOURCE]". Com o teto das lojas confiáveis, `hce`, `hceDisabled` e `full` ficam com 29 (`GREEN`), a `lookalike` com 45 (`YELLOW`) e a `nfcOnly` com 25 (`GREEN`) |
| 4 | `TestBanks.apps` fora do S9 no `DetectionModule` | `lookalike` falha | **Derrubou**: "lookalike sem [BANK_LOOKALIKE]" (55, `YELLOW`) |
| 5 | Consulta de HCE sem `MATCH_DISABLED_COMPONENTS` no inventário | `hceDisabled` falha | **Derrubou só a `hceDisabled`**: sem S3, 55, `YELLOW`. É o caso 1 da #17 contra o `PackageManager` real |
| 6 | Sem `QUERY_ALL_PACKAGES` no manifesto do `app` | as iscas somem | **Derrubou os 5** com a mensagem de isca não instalada |
| 7 | Peso do S3 de 20 para 25 | score de `hce`, `hceDisabled` e `full` | **Derrubou os 3**: esperado 75 e veio 80; esperado 95 e veio 100 |
| 8 | Serviço da `full` acrescentado à chave `enabled_accessibility_services` (estava `null`) | `full` falha (S4 proibido) | **Derrubou**: "full com sinal proibido … [ACCESSIBILITY_SERVICE_ENABLED]" (100). A chave voltou a `null` |
| 9 | Sem `android.permission.NFC` no `app` | sobrevive no emulador | **Sobreviveu**, como previsto: o emulador não tem NFC e não chega ao `isDefaultServiceForCategory`. Ficam o `MergedManifestTest` (PR #87) e o A54 (C-15, BATCH-02) |

**Qualidade:**
- **(a) detekt:**
  - um número mágico em `src/androidTest` (`RECENT_WEIGHT` trocado por `10`) passa, com saída 0;
  - o mesmo número num arquivo novo em `src/main` derruba o detekt com `MagicNumber`;
  - o detekt lê o `androidTest`: o `MaxLineLength` pegou uma linha do `DecoyScanTest` durante a escrita.

  A isenção padrão de `**/androidTest/**` já basta, sem mudar o `app/detekt.yml`.
- **(b) ktlint:** `val flavor :String` no `DecoyVariant` derruba o `ktlintAndroidTestSourceSetCheck` e, com ele, o `ktlintCheck`.

Os roteiros estão fora do repositório, como nas specs anteriores.

## BATCH-02

### Escopo

- **Dentro** (contrato v1.1, emenda 1.1):
  - `HceCasesTest` (casos 2 e 3 da #17);
  - `FullAccessibilityScanTest` (S4 da `full` pela chave);
  - `DeviceScanTest` (só de aparelho);
  - o ajudante `DecoyScan.kt`, agora usado também pelo `DecoyScanTest`, sem mudar o que ele confere;
  - o filtro do script (`rodar [variantes] [testes]` e `INSTALAR=0`).
- **Fora:**
  - o roteiro manual, que é do runbook;
  - as APIs 26, 31 e 34 nesta máquina (sem `sdkmanager` nem as imagens), que rodam no job `e2e`;
  - a correção de divergências.

### Infraestrutura

- **Shell da instrumentação:** `UiAutomation.executeShellCommand`, com a saída lida até o fim. Ele não interpreta aspas, por isso a chave vazia é apagada (`settings delete`), como no runbook.
- **Caso 2 (decisão do usuário, BATCH-02):** o shell não muda o estado de componente de app que não é `testOnly`. No emulador da API 37, `pm disable` do serviço deu `SecurityException: Shell cannot change component state … to 2`. O teste chama `setComponentEnabledSetting` com `CHANGE_COMPONENT_ENABLED_STATE` adotada do shell (`adoptShellPermissionIdentity`, API 29+). Abaixo da 29, é ignorado com o motivo.
- **Estado devolvido:**
  - lido antes, pelo `PackageManager` ou pelo `Settings.Secure`;
  - devolvido no `finally`;
  - conferido depois com `assertEquals` (STATE_NOT_RESTORED).
- **Variante fora do argumento `decoys`:** `assumeTrue` antes de qualquer mudança. No A54, sem a `full`, a chave de acessibilidade nunca é tocada.

### Cenários

| Teste | Confere | Critério |
| --- | --- | --- |
| `HceCasesTest.hceServiceDisabledAtRuntimeKeepsS3AndIsRestored` | serviço da `hce` em `DISABLED` (controle); a `hce` com os sinais, o nível e o score do `DecoyVariant.HCE`; estado do componente igual ao de antes | AC-004 |
| `HceCasesTest.hceAppDisabledByPmDisableUserKeepsS3AndIsRestored` | app em `DISABLED_USER` (controle); a `hce` no relatório com S3 e `RED`; estado do app igual ao de antes | AC-005 |
| `FullAccessibilityScanTest.fullWithTheDecoyAppendedToTheAccessibilityKeyHasS4AndTheKeyIsRestored` | chave igual à lista de antes mais a isca; `full` com S1 S2 S3 S4 S5 S8, nunca S7 S9, score 100, `RED`; chave igual à de antes | AC-007 |
| `DeviceScanTest.storeBanksAndWalletsAreGreenOnTheDevice` | banco (`KnownBanks`) ou carteira (`KnownWallets`) com instalador em `TrustedStores`: todos `GREEN`; ignorado sem nenhum | AC-012 |
| `DeviceScanTest.imitatorWithEachRealBankLabelGetsS9` | imitador com pacote fictício e o rótulo real de cada banco instalado ganha S9 no `BankLookalikeCollector` do grafo; ignorado sem banco | AC-013 |
| `DeviceScanTest.firstScanOnTheDeviceTakesAtMostFiveSeconds` | primeira varredura até 5.000 ms; tempo, número de apps e tempo por app no log | AC-014 |

### Mutações planejadas

Mesma regra do BATCH-01: uma por vez, árvore limpa antes e depois e estado do emulador conferido depois de cada uma (chave, apps e componentes desligados).

10. **Teste (controle):** o caso 2 sem desligar o serviço. Esperado: a asserção de controle falha.
11. **Produção:** a consulta de HCE do inventário sem `MATCH_DISABLED_COMPONENTS`. Esperado: o caso 2 e a `hceDisabled` perdem o S3.
12. **Produção:** o inventário deixa de fora os apps desligados. Esperado: o caso 3 falha com a isca ausente.
13. **Teste:** o caso 3 sem a devolução. Esperado: STATE_NOT_RESTORED.
14. **Ambiente (controle):** a chave já com um serviço do sistema antes de rodar. Esperado: o teste passa, e a chave volta a esse serviço.
15. **Teste:** a `full` sem a devolução da chave. Esperado: STATE_NOT_RESTORED.
16. **Produção:** o `EnabledAccessibilityServiceCollector` nunca dá S4. Esperado: a `full` falha sem S4.
17. **Produção:** 1 s de espera por app num coletor. Esperado: o teste de tempo falha.
18. **Script:** sem o filtro do `DeviceScanTest`. Esperado: o `rodar` sem o argumento `testes` passa a rodar os testes de aparelho.
19. **Só no A54:** o S9 do grafo sem a `KnownBanks`. Esperado: o C-20 falha, com a marca e o rótulo de cada banco.
20. **Só no A54:** a `TrustedStores` do S1 vazia no grafo. Esperado: o C-21 falha.

### Resultados do BATCH-02 no emulador (2026-12-06, `Medium_Phone_API_37.0`, API 37)

- **Controle pelo script:**
  - `rodar` (as cinco instaladas): 8 de 8 verdes, com o `DeviceScanTest` fora;
  - `INSTALAR=0 … rodar "" DeviceScanTest`: o C-23 verde (6 apps em 64 ms, 10,7 ms por app), e o C-20 e o C-21 ignorados com o motivo (o emulador não tem banco nem carteira da loja).
- **Primeira tentativa do caso 2:** `pm disable` pelo shell falhou com `SecurityException` (acima). A mudança para a permissão adotada foi decidida pelo usuário.

| # | Troca | Esperado | Resultado |
| --- | --- | --- | --- |
| 10 | caso 2 sem desligar o serviço | controle falha | **Derrubou:** "O serviço da hce não ficou desligado expected:<2> but was:<0>" |
| 11 | consulta de HCE sem `MATCH_DISABLED_COMPONENTS` | caso 2 e `hceDisabled` sem S3 | **Derrubou os 3:** caso 2, `hceDisabled` **e caso 3** ("hce sem [CARD_EMULATION_SERVICE]"). Com o app desligado por `disable-user`, o serviço também só aparece com o flag. A `hce` ligada continuou verde |
| 12 | inventário sem os apps desligados (`applicationInfo.enabled`) | caso 3 falha | **Derrubou só o caso 3**, com a mensagem de isca não instalada |
| 13 | caso 3 sem a devolução | STATE_NOT_RESTORED | **Derrubou:** "A hce não voltou ao estado de antes expected:<0> but was:<3>". Devolvida à mão (`pm default-state`) |
| 14 | chave com o `AccessibilityMenuService` do sistema antes | passa, e a chave volta | **Passou:** S4 e score 100; a chave voltou ao serviço do sistema e foi apagada depois. Uma entrada falsa (serviço inexistente) não fica na chave: o sistema a tira na hora, por isso o controle usa um serviço real |
| 15 | `full` sem a devolução da chave | STATE_NOT_RESTORED | **Derrubou:** "A chave enabled_accessibility_services não voltou ao valor de antes expected:<null> but was:<…DecoyAccessibilityService>". Chave apagada à mão |
| 16 | S4 nunca detectado | `full` sem S4 | **Derrubou:** "full sem [ACCESSIBILITY_SERVICE_ENABLED]" |
| 17 | `Thread.sleep(1_000)` no `NfcPermissionCollector` | teste de tempo falha | **Derrubou:** "Varredura de 6 apps em 6189 ms; máximo 5000 ms" |
| 18 | `notClass` de outra classe | o `DeviceScanTest` entra | **Entrou:** 11 testes em vez de 8. O C-23 passa, e o C-20 e o C-21 são ignorados. Só o filtro tira os testes de aparelho do CI |

Depois de cada mutação: chave `null`, nenhum pacote `tapguard` desligado e nenhum componente desligado na `hce`; a árvore ficou limpa.

### Resultados do BATCH-02 no A54 e no CI (2026-12-06)

- **CI do BATCH-01** (run da `main` depois do PR #88): `DecoyScanTest` com 5 de 5 verdes nas APIs 26, 31 e 34; instalador `null` em todas.
- **A54** (Android 17, SDK 37; roteiro do runbook, sempre com `INSTALAR=0` e as quatro iscas sem a `full`):
  - **Passo 6, a frio:** `DeviceScanTest#firstScanOnTheDeviceTakesAtMostFiveSeconds` verde, com 109 apps em 1.103 ms.
  - **Passo 7, primeira rodada:** 6 verdes (`DecoyScanTest` e `HceCasesTest`) e 2 ignorados (`full`). Depois, nada desligado e a chave de acessibilidade igual.
  - **Passo 7, segunda rodada:** `DeviceScanTest` com 3 de 3 verdes:
    - C-21: 5 de 5;
    - C-20: 3 de 3;
    - C-23: 268 ms, que não é a medida a frio.
  - **Passo 10:** com o NFC desligado, a `hce` verde, sem S7.

| # | Troca (só no A54) | Esperado | Resultado |
| --- | --- | --- | --- |
| 19 | S9 do `DetectionModule` só com o `TestBanks` (sem a `KnownBanks`) | C-20 falha | **Derrubou:** 0 de 3 rótulos casam, e a falha listou 3 divergências. A saída com as marcas ficou fora do repositório |
| 20 | `trustedInstallers = emptySet()` no S1 | C-21 falha | **Derrubou:** 0 de 5 bancos e carteiras verdes |

O `DetectionModule` voltou ao original depois de cada uma, e o Gradle tirou o Tap Guard alterado do aparelho.
