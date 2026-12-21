package io.github.valossa515.tapguard.ui.appdetail

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.APP_ICON_PLACEHOLDER_TAG
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.theme.TapGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDetailContentTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private var scanNowClicks = 0
    private var retries = 0
    private val requestedIcons = mutableListOf<String>()
    private val uninstalls = mutableListOf<String>()
    private val settings = mutableListOf<String>()
    private val trusts = mutableListOf<String>()
    private val state = mutableStateOf<AppDetailUiState>(AppDetailUiState.Loading)

    @Test
    fun `loading shows described progress`() {
        show(AppDetailUiState.Loading)

        compose
            .onNode(hasContentDescription(LOADING) and hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertExists()
        assertExists(TITLE)
        assertDoesNotExist(NOT_IN_LAST_SCAN, UNINSTALLED, ERROR, SCAN_NOW, RETRY)
    }

    @Test
    fun `not in last scan shows message and scan now`() {
        show(AppDetailUiState.NotInLastScan)

        assertExists(NOT_IN_LAST_SCAN)
        assertDoesNotExist(UNINSTALLED, RETRY)
        compose.onNodeWithText(SCAN_NOW).performClick()

        assertClicks(scanNow = 1, retry = 0)
        assertProgressCount(0)
    }

    @Test
    fun `uninstalled shows message and scan now`() {
        show(AppDetailUiState.Uninstalled)

        assertExists(UNINSTALLED)
        assertDoesNotExist(NOT_IN_LAST_SCAN, RETRY)
        compose.onNodeWithText(SCAN_NOW).performClick()

        assertClicks(scanNow = 1, retry = 0)
        assertProgressCount(0)
    }

    @Test
    fun `error shows message and retry`() {
        show(AppDetailUiState.Error)

        assertExists(ERROR)
        assertDoesNotExist(SCAN_NOW)
        compose.onNodeWithText(RETRY).performClick()

        assertClicks(scanNow = 0, retry = 1)
        assertProgressCount(0)
    }

    @Test
    fun `header has icon placeholder name heading and badge text`() {
        show(content(RiskLevel.YELLOW, Signal.SMS_PERMISSION))

        compose
            .onAllNodesWithTag(APP_ICON_PLACEHOLDER_TAG, useUnmergedTree = true)
            .assertCountEquals(1)[0]
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(40.dp)
        assertEquals(listOf(PACKAGE), requestedIcons.distinct())
        compose.onAllNodes(isHeading()).assertCountEquals(1)
        compose.onNode(isHeading() and hasText(LABEL)).assertExists()
        assertExists("Merece atenção")
    }

    /** Só no modo gráfico `NATIVE` o Robolectric mede o texto, quebra as linhas e diz se a frase foi cortada. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `red with nine signals shows nine exact texts in s1 to s9 order`() {
        show(content(RiskLevel.RED, *Signal.entries.reversed().toTypedArray()))

        assertExists(INTRO, "Perfil de golpe")
        val tops = EXPLANATIONS.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        assertEquals("duas frases na mesma altura: $tops", tops.size, tops.distinct().size)
        EXPLANATIONS.forEach { assertFalse("frase cortada: $it", layoutOf(it).hasVisualOverflow) }
        compose
            .onNodeWithText(EXPLANATIONS.last())
            .performScrollTo()
            .assertIsDisplayed()
        assertDoesNotExist(*LABELS.toTypedArray())
    }

    @Test
    fun `yellow with one signal shows only its text and no short label`() {
        show(content(RiskLevel.YELLOW, Signal.SMS_PERMISSION))

        assertExists(INTRO, SMS_EXPLANATION)
        assertDoesNotExist(*(EXPLANATIONS - SMS_EXPLANATION).toTypedArray())
        assertDoesNotExist("pode ler ou receber SMS")
    }

    @Test
    fun `green with signals shows nothing suspicious and no text`() {
        show(content(RiskLevel.GREEN, Signal.NFC_PERMISSION, Signal.CARD_EMULATION_SERVICE))

        assertExists("Nada suspeito encontrado.", "Nada suspeito", LABEL)
        assertDoesNotExist(INTRO, EXPLANATIONS[1], EXPLANATIONS[2])
    }

    @Test
    fun `no package name on screen`() {
        show(AppDetailUiState.Loading)
        val states =
            listOf(
                AppDetailUiState.Loading,
                AppDetailUiState.NotInLastScan,
                AppDetailUiState.Uninstalled,
                AppDetailUiState.Error,
                content(RiskLevel.RED, *Signal.entries.toTypedArray()),
                content(RiskLevel.GREEN, Signal.NFC_PERMISSION),
            )

        states.forEach { uiState ->
            state.value = uiState
            compose.waitForIdle()

            listOf(PACKAGE, "Pacote").forEach {
                compose.onAllNodes(hasText(it, substring = true, ignoreCase = true)).assertCountEquals(0)
            }
        }
    }

    @Test
    fun `uninstall and settings buttons pass the package`() {
        show(content(RiskLevel.RED, *Signal.entries.toTypedArray()))

        click(UNINSTALL)
        assertEquals(listOf(PACKAGE), uninstalls)
        assertEquals(emptyList<String>(), settings)
        click(OPEN_SETTINGS)

        assertEquals(listOf(PACKAGE), uninstalls)
        assertEquals(listOf(PACKAGE), settings)
    }

    @Test
    fun `no trust action means no trust button`() {
        show(content(RiskLevel.RED, Signal.BANK_LOOKALIKE))

        assertExists(UNINSTALL, OPEN_SETTINGS)
        assertDoesNotExist(TRUST)
    }

    @Test
    fun `trust action shows button and passes the package`() {
        show(content(RiskLevel.YELLOW, Signal.SMS_PERMISSION), withTrust = true)

        click(TRUST)

        assertEquals(listOf(PACKAGE), trusts)
        assertEquals(emptyList<String>(), uninstalls + settings)
    }

    @Test
    fun `buttons only in content`() {
        show(AppDetailUiState.Loading, withTrust = true)
        val states =
            listOf(
                AppDetailUiState.Loading,
                AppDetailUiState.NotInLastScan,
                AppDetailUiState.Uninstalled,
                AppDetailUiState.Error,
            )

        states.forEach { uiState ->
            state.value = uiState
            compose.waitForIdle()

            assertDoesNotExist(UNINSTALL, OPEN_SETTINGS, TRUST)
        }
    }

    private fun show(
        uiState: AppDetailUiState,
        withTrust: Boolean = false,
    ) {
        state.value = uiState
        val actions =
            AppDetailActions(
                onUninstallClick = { uninstalls += it },
                onOpenSettingsClick = { settings += it },
                onScanNowClick = { scanNowClicks++ },
                onTrustClick = if (withTrust) ({ trusts += it }) else null,
            )
        val loader =
            AppIconLoader { packageName, _ ->
                requestedIcons += packageName
                null
            }
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()
            .setContent {
                TapGuardTheme {
                    AppDetailContent(state.value, actions, onRetryClick = { retries++ }, iconLoader = loader)
                }
            }
    }

    private fun content(
        level: RiskLevel,
        vararg signals: Signal,
    ) = AppDetailUiState.Content(
        ResultApp(
            packageName = PACKAGE,
            label = LABEL,
            risk =
                aRiskResult(
                    score = if (level == RiskLevel.GREEN) 0 else 80,
                    level = level,
                    signals = linkedSetOf(*signals),
                ),
        ),
    )

    private fun click(text: String) {
        compose
            .onNodeWithText(text)
            .performScrollTo()
            .performClick()
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val getLayout = compose.onNodeWithText(text).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
        assertTrue(getLayout.action!!.invoke(results))
        return results.single()
    }

    private fun assertClicks(
        scanNow: Int,
        retry: Int,
    ) {
        assertEquals(scanNow, scanNowClicks)
        assertEquals(retry, retries)
    }

    private fun assertProgressCount(count: Int) {
        compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertCountEquals(count)
    }

    private fun assertExists(vararg texts: String) {
        texts.forEach { compose.onNodeWithText(it).assertExists() }
    }

    private fun assertDoesNotExist(vararg texts: String) {
        texts.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    private companion object {
        const val PACKAGE = "com.example.target"
        const val LABEL = "App alvo"
        const val TITLE = "Detalhe do app"
        const val LOADING = "Carregando"
        const val NOT_IN_LAST_SCAN = "Este app não aparece na última verificação."
        const val UNINSTALLED = "Este app não está mais instalado."
        const val ERROR = "Não conseguimos mostrar este app agora. Tente de novo."
        const val SCAN_NOW = "Verificar agora"
        const val RETRY = "Tentar de novo"
        const val INTRO = "O que encontramos neste app:"
        const val UNINSTALL = "Desinstalar"
        const val OPEN_SETTINGS = "Ver nas configurações"
        const val TRUST = "Marcar como confiável"
        const val SMS_EXPLANATION =
            "Pode ler ou receber SMS. Golpes usam isso para pegar os códigos de confirmação que o banco manda por " +
                "mensagem."

        /** As nove frases aprovadas (D1), à mão e na ordem de S1 a S9: mudar uma no `strings.xml` derruba o teste. */
        val EXPLANATIONS =
            listOf(
                "Foi instalado fora de uma loja de apps confiável. Apps de golpe costumam chegar assim, por um link " +
                    "ou arquivo enviado por mensagem.",
                "Pode usar o NFC, a aproximação do celular. Apps de golpe usam isso para ler o cartão encostado no " +
                    "aparelho.",
                "Pode fazer o celular funcionar como um cartão na maquininha. Golpes usam isso para pagar com o " +
                    "cartão de outra pessoa.",
                "Tem a acessibilidade ligada, então pode ver o que aparece na tela e tocar por você. Apps de golpe " +
                    "usam isso para ler senhas e controlar o celular.",
                "Pode aparecer por cima de outros apps. Golpes usam isso para cobrir o app do banco com uma tela " +
                    "falsa que pede a sua senha.",
                "Foi instalado nos últimos 7 dias. No golpe por aproximação, o app costuma ser usado logo depois de " +
                    "instalado, a pedido de alguém que se passa pelo banco.",
                "É o app escolhido para pagar por aproximação neste celular, mas não é uma carteira conhecida. " +
                    "Alguns apps de golpe pedem para ocupar esse lugar.",
                SMS_EXPLANATION,
                "Tem o nome parecido com o de um banco, mas não é um dos apps oficiais que o Tap Guard conhece. " +
                    "Apps de golpe se disfarçam assim.",
            )

        /** Os rótulos curtos da T3, que nunca entram no lugar das frases. */
        val LABELS =
            listOf(
                "instalado fora da loja",
                "pode usar NFC",
                "pode se passar por cartão",
                "tem acessibilidade ligada",
                "pode aparecer por cima de outros apps",
                "instalado há poucos dias",
                "é o app de pagamento por aproximação",
                "pode ler ou receber SMS",
                "nome parecido com o de um banco",
            )
    }
}
