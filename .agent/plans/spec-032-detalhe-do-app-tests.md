# Test Plan: SPEC-032 — Detalhe do app (T4)

Segue o contrato FT-032 (`test-strategy` e `mutations`, versão 1.1). Há uma seção por batch, registrada antes de escrever os testes desse batch.

## BATCH-01 — Frases e plataforma

### Escopo

- **`Signal.explanationRes()`:** nove recursos distintos, nenhum igual ao rótulo curto, cada um com duas frases.
- **`PackageManagerInstalledPackageChecker`:** pacote instalado dá `true`; ausente dá `false` sem exceção; a leitura passa pelo dispatcher de IO.
- **`InstalledPackageModule`:** o `InstalledPackageChecker` do grafo é o `PackageManagerInstalledPackageChecker`.
- **`SystemScreens.kt`:**
  - o intent de desinstalar (`ACTION_DELETE`, `package:<pacote>`) e o das informações do app (`ACTION_APPLICATION_DETAILS_SETTINGS`, `package:<pacote>`);
  - o `startSystemScreen` inicia o intent;
  - sem a tela do sistema, aparece "Não foi possível abrir essa tela neste celular." e a atividade não fecha (emenda 1.1).
- **`MergedManifestTest`:** a `REQUEST_DELETE_PACKAGES` entra na lista e passa a ser exigida; o resto da lista continua.

**Fica de fora:**
- **O tipo `InstalledPackageChecker`:** uma `fun interface` sem lógica.
- **Os textos exatos das nove frases:** ficam no `AppDetailContentTest` do BATCH-03 (AC-010) e no instrumentado do BATCH-04. Aqui, a estrutura.
- **Outra exceção subindo no verificador:** a captura ampliada (`RuntimeException`, `Exception` ou `Throwable`) é recusada pelo detekt (`allowedExceptionNameRegex: '^$'`, SPEC-031 BATCH-03). Não há um tipo mais largo que `IllegalArgumentException` que o detekt aceite.

### Infraestrutura

- **Base:** Robolectric `@Config(sdk = [36])` e JUnit 4, como os outros testes do `app`.
- **Frases:** lidas pelo `Context` do `ApplicationProvider`, sinal por sinal, em `Signal.entries`, com o rótulo curto ao lado. "Duas frases" quer dizer:
  - termina em "." e tem exatamente um ". " no meio;
  - a primeira letra de cada frase é maiúscula;
  - nenhuma das nove tem outro ponto.
- **Pacote instalado:** `shadowOf(packageManager).installPackage(PackageInfo)` com um `ApplicationInfo`. No Robolectric 4.18, o `getApplicationEnabledSetting` lança `IllegalArgumentException` para um pacote fora de `packageInfos`, como a documentação do Android (conferido por `javap` na revisão do architect).
- **Dispatcher de IO:** um `CoroutineDispatcher` que conta os `dispatch` e repassa a um `StandardTestDispatcher`, como o `CountingDispatcher` do `PackageManagerAppInventoryTest`. O `UnconfinedTestDispatcher` recusa ser repassado (`dispatch` só pelo `yield`). Sem o `withContext`, a contagem fica em zero.
- **Intents:**
  - a ação e o `data` são comparados com `Uri.fromParts("package", pacote, null)` escrito no teste;
  - o lançamento roda numa `ComponentActivity` do `Robolectric.buildActivity`, conferido por `shadowOf(activity).nextStartedActivity`;
  - **tela ausente:** `shadowOf(application).checkActivities(true)` faz o `startActivity` lançar `ActivityNotFoundException` para um intent sem atividade. O texto do aviso vem do `ShadowToast.getTextOfLatestToast()`, escrito à mão no teste, e a atividade não pode estar `isFinishing`.
- **Grafo:** `@HiltAndroidTest` com o `HiltTestApplication`, como o `AppIconModuleTest`. Até o BATCH-02 nada injeta o verificador, e o Dagger só valida as ligações alcançadas.

### Unitários — `SignalExplanationTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | As nove explicações e os nove rótulos | Nove recursos distintos e nove textos distintos; nenhum texto igual ao rótulo do mesmo sinal nem a qualquer rótulo | AC-001 |
| 2 | Cada explicação | Duas frases: um ". " no meio, "." no fim, maiúscula no começo de cada frase | AC-001 |

### Integração — `PackageManagerInstalledPackageCheckerTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | Pacote instalado pelo `ShadowPackageManager` | `true` | AC-003 |
| 2 | Pacote nunca instalado | `false`, sem exceção | AC-003 |
| 3 | Dispatcher que conta | Pelo menos um `dispatch` no dispatcher de IO, e a resposta certa | AC-003 |

### Grafo — `InstalledPackageModuleTest`

O `InstalledPackageChecker` injetado é o `PackageManagerInstalledPackageChecker` (AC-003).

### Unitários — `SystemScreensTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | `uninstallIntent("com.example.app")` | Ação `android.intent.action.DELETE`; `data` = `package:com.example.app` | AC-004 |
| 2 | `appInfoIntent("com.example.app")` | Ação `android.settings.APPLICATION_DETAILS_SETTINGS`; `data` = `package:com.example.app` | AC-004 |
| 3 | `startSystemScreen` numa atividade | O próximo intent iniciado é o mesmo; nenhum aviso | AC-004 |
| 4 | `startSystemScreen` com `checkActivities(true)` e nenhuma atividade para o intent | Nenhuma exceção; o aviso "Não foi possível abrir essa tela neste celular."; a atividade não fecha | AC-004 |

### Manifesto — `MergedManifestTest`

| # | Cenário | Esperado | Aceite |
| --- | --- | --- | --- |
| 1 | A lista de permissões (caso existente) | `REQUEST_DELETE_PACKAGES` aceita; `INTERNET` e qualquer outra fora da lista continuam recusadas | AC-004, AC-017 |
| 2 | Novo: `REQUEST_DELETE_PACKAGES` declarada | Presente no manifesto mesclado | AC-004 |

### Conferência por mutação planejada (nenhuma commitada)

As mutações M1 a M15 do bloco `mutations` do contrato. A M16 (`ON_START` no lugar de `ON_RESUME`) é do BATCH-04.

| # | Mutação | Deve ser pega por |
| --- | --- | --- |
| M1 | `explanationRes` do S2 devolve o recurso do S3 | frases 1 |
| M2 | `explanationRes` do S1 devolve `labelRes` do S1 | frases 1 |
| M3 | O texto do S8 perde a segunda frase | frases 2 |
| M4 | O `catch` do verificador devolve `true` | verificador 2 |
| M5 | Verificador sem `withContext(ioDispatcher)` | verificador 3 |
| M6 | Verificador captura `PackageManager.NameNotFoundException` | verificador 2 |
| M7 | `uninstallIntent` com `Intent.ACTION_UNINSTALL_PACKAGE` | intents 1 |
| M8 | `uninstallIntent` com `Uri.parse(packageName)` | intents 1 |
| M9 | `appInfoIntent` com `Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS` | intents 2 |
| M10 | `startSystemScreen` captura sem o aviso | intents 4 |
| M11 | `startSystemScreen` sem a captura | intents 4 |
| M12 | `startSystemScreen` sem o `startActivity` | intents 3 |
| M13 | `REQUEST_DELETE_PACKAGES` fora do manifesto | manifesto 2 |
| M14 | `INTERNET` no manifesto | manifesto 1 |
| M15 | O módulo fornece `InstalledPackageChecker { true }` por `@Provides`, no lugar do `@Binds` | grafo |
