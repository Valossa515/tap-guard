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
| `nfcOnlyIsYellowWithS1AndS2` | `nfcOnly` | contém S1 S2; nunca S3 S4 S5 S7 S8 S9; 45 ou 55; `YELLOW` | AC-002 |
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
3. **Script:** a isca instalada pelo Gradle (`:decoy-app:install<Variante>Debug`) no lugar de `adb install`. Esperado: o instalador muda e o S1 some. **A confirmar:** o Gradle também instala por `adb`.
4. **Produção:** `TestBanks.apps` fora do S9 do `DetectionModule`. Esperado: o teste da `lookalike` falha (sem S9, amarela).
5. **Produção:** sem `MATCH_DISABLED_COMPONENTS` na consulta de HCE do inventário. Esperado: o teste da `hceDisabled` falha (sem S3). É o caso 1 da #17 contra o Android real.
6. **Produção:** sem `QUERY_ALL_PACKAGES` no manifesto do `app`. Esperado: as iscas somem do inventário a partir da API 30, e todos os testes falham com a mensagem de isca ausente.
7. **Produção:** o peso do S3 trocado no motor. Esperado: o score da `hce`, da `hceDisabled` e da `full` não bate.
8. **Ambiente:** o serviço de acessibilidade da `full` acrescentado à chave antes de rodar. Esperado: o teste da `full` falha (S4 proibido). A chave é devolvida depois.
9. **Produção:** sem `android.permission.NFC` no `app`. Esperado: **sobrevive no emulador**, que não tem NFC e não chega à etapa do S7. Só o A54 pega (C-15, BATCH-02).

**Qualidade:**
- (a) um número mágico em `src/androidTest` passa no detekt, e em `src/main` derruba;
- (b) uma violação do ktlint em `src/androidTest` derruba o `ktlintCheck`.
