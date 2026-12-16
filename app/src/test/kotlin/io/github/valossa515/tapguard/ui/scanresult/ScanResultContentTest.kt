package io.github.valossa515.tapguard.ui.scanresult

import android.graphics.Bitmap
import android.graphics.Bitmap.Config.ARGB_8888
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.APP_ICON_PLACEHOLDER_TAG
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.theme.TapGuardTheme
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class ScanResultContentTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val clicks = mutableListOf<String>()
    private var retries = 0
    private val state = mutableStateOf<ScanResultUiState>(ScanResultUiState.Loading)

    @Test
    fun `reasons with one two and three labels and the nine labels in signal order`() {
        show(
            app("one", RiskLevel.YELLOW, Signal.NFC_PERMISSION),
            app("two", RiskLevel.YELLOW, Signal.RECENTLY_INSTALLED, Signal.UNTRUSTED_INSTALL_SOURCE),
            app(
                "three",
                RiskLevel.RED,
                Signal.SMS_PERMISSION,
                Signal.CARD_EMULATION_SERVICE,
                Signal.OVERLAY_PERMISSION,
            ),
            app("nine", RiskLevel.RED, *Signal.entries.reversed().toTypedArray()),
        )

        assertExists(
            "Pode usar NFC",
            "Instalado fora da loja e instalado há poucos dias",
            "Pode se passar por cartão, pode aparecer por cima de outros apps e pode ler ou receber SMS",
            ALL_NINE_REASONS,
        )
    }

    @Test
    fun `lookalike reasons follow the signal order with the bank name label`() {
        show(
            app(
                "lookalike",
                RiskLevel.RED,
                Signal.BANK_LOOKALIKE,
                Signal.RECENTLY_INSTALLED,
                Signal.NFC_PERMISSION,
                Signal.UNTRUSTED_INSTALL_SOURCE,
                label = "Banco Tap Guard Teste",
            ),
        )

        assertExists(
            "Banco Tap Guard Teste",
            "Perfil de golpe",
            "Instalado fora da loja, pode usar NFC, instalado há poucos dias e nome parecido com o de um banco",
        )
    }

    @Test
    fun `green row has the name and the badge and no reasons`() {
        show(app("wallet", RiskLevel.GREEN, Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION, score = 70))

        assertExists("App wallet", "Nada suspeito")
        listOf("fora da loja", "NFC").forEach {
            compose.onNodeWithText(it, substring = true, ignoreCase = true).assertDoesNotExist()
        }
    }

    @Test
    fun `each row is one node with the name the badge text and the reasons and no icon description`() {
        show(
            app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE),
            app("yellow", RiskLevel.YELLOW, Signal.SMS_PERMISSION),
            app("green", RiskLevel.GREEN, Signal.NFC_PERMISSION),
        )

        compose.onAllNodes(hasClickAction()).assertCountEquals(3)
        assertRowNode("App red", "Perfil de golpe", "Nome parecido com o de um banco")
        assertRowNode("App yellow", "Merece atenção", "Pode ler ou receber SMS")
        assertRowNode("App green", "Nada suspeito")
    }

    @Test
    fun `clicking each row passes its package for each level`() {
        show(
            app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE),
            app("yellow", RiskLevel.YELLOW, Signal.SMS_PERMISSION),
            app("green", RiskLevel.GREEN),
        )

        listOf("App red", "App yellow", "App green").forEach {
            compose
                .onNodeWithText(it)
                .performScrollTo()
                .performClick()
        }

        assertEquals(listOf("com.example.red", "com.example.yellow", "com.example.green"), clicks)
    }

    @Test
    fun `row shows the neutral placeholder when the loader returns null`() {
        val requested = mutableListOf<String>()
        val loader =
            AppIconLoader { packageName, _ ->
                requested += packageName
                if (packageName == "com.example.red") Bitmap.createBitmap(40, 40, ARGB_8888).asImageBitmap() else null
            }
        show(app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE), app("green", RiskLevel.GREEN), iconLoader = loader)

        compose
            .onAllNodesWithTag(APP_ICON_PLACEHOLDER_TAG, useUnmergedTree = true)
            .assertCountEquals(1)[0]
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(40.dp)
        assertEquals(setOf("com.example.red", "com.example.green"), requested.toSet())
    }

    @Test
    @Config(qualifiers = "h800dp")
    fun `only a window of the 300 rows is composed with the greens open`() {
        showContent(threeHundred)
        assertClickableCountAtMost(MAX_COMPOSED_ROWS)

        openGreens()

        assertClickableCountAtMost(MAX_COMPOSED_ROWS)
    }

    @Test
    fun `scrolling reaches the last of the 300 rows`() {
        showContent(threeHundred)
        openGreens()

        compose.onNode(hasScrollAction()).performScrollToIndex(LAST_INDEX)

        compose.onNodeWithText("App g149").assertIsDisplayed()
    }

    @Test
    fun `key keeps the same row in the same place on a new emission`() {
        val alerts = (0 until 300).map { red("a%03d".format(it)) }
        showContent(content(*alerts.toTypedArray()))
        compose.onNode(hasScrollAction()).performScrollToIndex(100)
        val before = compose.onNodeWithText("App a100").getUnclippedBoundsInRoot()

        state.value = content(*alerts.toTypedArray(), red("new", score = 100))

        assertEquals(before, compose.onNodeWithText("App a100").getUnclippedBoundsInRoot())
        compose.onNodeWithText("App new").assertDoesNotExist()
    }

    @Test
    fun `icons are requested only for composed rows with the placeholder while loading`() {
        val requested = mutableListOf<String>()
        val loader =
            AppIconLoader { packageName, _ ->
                requested += packageName
                awaitCancellation()
            }
        showContent(content(*(0 until 300).map { red("a%03d".format(it)) }.toTypedArray()), loader)

        val composedRows = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size
        assertEquals(composedRows, placeholderCount())
        assertTrue("$requested", requested.toSet().size in 1..MAX_COMPOSED_ROWS)
        assertTrue("$requested", "com.example.a000" in requested)
        assertFalse("$requested", "com.example.a299" in requested)
        compose.onNode(hasScrollAction()).performScrollToIndex(299)
        compose.onNodeWithText("App a299").assertIsDisplayed()
        compose.waitForIdle()

        assertTrue("$requested", "com.example.a299" in requested)
        assertTrue("$requested", requested.toSet().size < 300)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `greens header arrow points down collapsed and up expanded with no description`() {
        showContent(withGreens)
        assertArrow(R.drawable.ic_expand_more)
        val collapsed = arrowPixels()

        compose.onNodeWithText(HEADER).performClick()

        assertArrow(R.drawable.ic_expand_less)
        val expanded = arrowPixels()
        assertEquals(collapsed.size, expanded.size)
        assertFalse("a seta desenhada não mudou com o estado", collapsed.contentEquals(expanded))
    }

    @Test
    fun `loading shows only the described progress under the title`() {
        showContent(ScanResultUiState.Loading)

        compose
            .onNode(hasContentDescription(LOADING) and hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertExists()
        assertExists(TITLE)
        assertDoesNotExist(FIRST_TIME, ERROR, RETRY)
    }

    @Test
    fun `empty shows the first time message without progress`() {
        showContent(ScanResultUiState.Empty)

        assertExists(FIRST_TIME)
        assertProgressCount(0)
        assertDoesNotExist(ERROR, RETRY)
    }

    @Test
    fun `error shows the message and retry calls the lambda`() {
        showContent(ScanResultUiState.Error)

        assertExists(ERROR)
        compose.onNodeWithText(RETRY).performClick()

        assertEquals(1, retries)
        assertProgressCount(0)
    }

    @Test
    fun `only greens shows nothing suspicious and the collapsed header`() {
        showContent(content(app("a-green", RiskLevel.GREEN), app("b-green", RiskLevel.GREEN)))

        assertExists(NOTHING_SUSPICIOUS, "2 apps sem nada suspeito")
        assertDoesNotExist("App a-green", "App b-green")
    }

    @Test
    @Config(qualifiers = "h800dp")
    fun `alerts come first in the given order with badge texts and greens only below the header`() {
        showContent(withGreens)

        assertClickableOrder("App red", "App yellow", HEADER)
        assertRowNode("App red", "Perfil de golpe", "Nome parecido com o de um banco")
        assertRowNode("App yellow", "Merece atenção", "Pode ler ou receber SMS")
        compose.onNodeWithText(HEADER).performClick()

        assertClickableOrder("App red", "App yellow", HEADER, "App a-green", "App b-green")
        assertDoesNotExist(NOTHING_SUSPICIOUS)
    }

    @Test
    fun `greens start collapsed open and close by the header button and the header goes away without greens`() {
        showContent(content(app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE), app("a-green", RiskLevel.GREEN)))

        assertHeader("1 app sem nada suspeito", COLLAPSED)
        assertDoesNotExist("App a-green")
        compose.onNodeWithText("1 app sem nada suspeito").performClick()
        assertHeader("1 app sem nada suspeito", EXPANDED)
        assertExists("App a-green")
        compose.onNodeWithText("1 app sem nada suspeito").performClick()
        assertHeader("1 app sem nada suspeito", COLLAPSED)
        assertDoesNotExist("App a-green")

        state.value = content(app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE))

        compose.onNodeWithText("sem nada suspeito", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "h800dp")
    fun `expanded greens survive state restoration`() {
        val restore = showRestorable(withGreens)
        compose.onNodeWithText(HEADER).performClick()

        restore()

        assertHeader(HEADER, EXPANDED)
        assertExists("App a-green", "App b-green")
    }

    @Test
    @Config(qualifiers = "h800dp")
    fun `clicking an alert and an open green in the content passes their packages`() {
        showContent(withGreens)

        compose.onNodeWithText("App yellow").performClick()
        compose.onNodeWithText(HEADER).performClick()
        compose.onNodeWithText("App b-green").performClick()

        assertEquals(listOf("com.example.yellow", "com.example.b-green"), clicks)
    }

    private fun show(
        vararg apps: ResultApp,
        iconLoader: AppIconLoader = NO_ICONS,
    ) {
        setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                apps.forEach { app ->
                    ScanResultRow(app = app, iconLoader = iconLoader, onAppClick = { clicks += it })
                }
            }
        }
    }

    private fun showContent(
        uiState: ScanResultUiState,
        iconLoader: AppIconLoader = NO_ICONS,
    ) {
        state.value = uiState
        setContent {
            ScanResultContent(
                state.value,
                onAppClick = { clicks += it },
                onRetryClick = { retries++ },
                iconLoader = iconLoader,
            )
        }
    }

    private fun openGreens() {
        compose.onNode(hasScrollAction()).performScrollToKey("header:greens")
        compose.onNodeWithText("150 apps sem nada suspeito").performClick()
    }

    private fun assertClickableCountAtMost(max: Int) {
        val count = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size
        assertTrue("$count linhas compostas", count in 1..max)
    }

    private fun placeholderCount() = placeholders().fetchSemanticsNodes().size

    private fun placeholders() = compose.onAllNodesWithTag(APP_ICON_PLACEHOLDER_TAG, useUnmergedTree = true)

    /**
     * Os pixels da seta como ela foi desenhada, para conferir a pintura e não só a chave de semântica
     * (a chave e o `painterResource` poderiam ler valores diferentes).
     */
    private fun arrowPixels(): IntArray {
        val image =
            compose
                .onNode(SemanticsMatcher.keyIsDefined(ArrowDrawableKey), useUnmergedTree = true)
                .captureToImage()
        return IntArray(image.width * image.height).also { image.readPixels(it) }
    }

    private fun assertArrow(drawable: Int) {
        val config = compose.onNodeWithText(HEADER).fetchSemanticsNode().config
        assertEquals(drawable, config[ArrowDrawableKey])
        assertNull(config.getOrNull(SemanticsProperties.ContentDescription))
    }

    private fun red(
        name: String,
        score: Int = 80,
    ) = app(name, RiskLevel.RED, Signal.BANK_LOOKALIKE, score = score)

    /**
     * Como o `StateRestorationTester`, que pede o `ui-test-manifest`: guarda o estado pelo registro,
     * descarta o conteúdo e o compõe de novo com os valores guardados.
     */
    private fun showRestorable(uiState: ScanResultUiState): () -> Unit {
        var emit by mutableStateOf(true)
        var saved: Map<String, List<Any?>>? = null
        var registry: SaveableStateRegistry? = null
        setContent {
            if (emit) {
                val restored = remember { SaveableStateRegistry(saved) { true } }
                registry = restored
                CompositionLocalProvider(LocalSaveableStateRegistry provides restored) {
                    ScanResultContent(uiState, onAppClick = {}, onRetryClick = {}, iconLoader = NO_ICONS)
                }
            }
        }
        return {
            saved = registry!!.performSave()
            emit = false
            compose.waitForIdle()
            emit = true
            compose.waitForIdle()
        }
    }

    private fun setContent(content: @Composable () -> Unit) {
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()
            .setContent { TapGuardTheme(content = content) }
    }

    private fun assertDoesNotExist(vararg texts: String) {
        texts.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    private fun assertProgressCount(count: Int) {
        compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertCountEquals(count)
    }

    private fun assertClickableOrder(vararg firstTexts: String) {
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertEquals(firstTexts.toList(), nodes.map { it.config[SemanticsProperties.Text].first().text })
    }

    private fun assertHeader(
        text: String,
        stateDescription: String,
    ) {
        val config = compose.onNodeWithText(text).fetchSemanticsNode().config
        assertEquals(stateDescription, config[SemanticsProperties.StateDescription])
        assertEquals(Role.Button, config[SemanticsProperties.Role])
    }

    private fun content(vararg apps: ResultApp) = ScanResultUiState.Content(ScanResult(apps.toList()))

    private fun assertExists(vararg texts: String) {
        texts.forEach { compose.onNodeWithText(it).assertExists() }
    }

    private fun assertRowNode(
        label: String,
        vararg texts: String,
    ) {
        val config = compose.onNode(hasClickAction() and hasText(label)).fetchSemanticsNode().config
        assertEquals(listOf(label, *texts), config[SemanticsProperties.Text].map { it.text })
        assertNull(config.getOrNull(SemanticsProperties.ContentDescription))
    }

    private fun app(
        name: String,
        level: RiskLevel,
        vararg signals: Signal,
        label: String = "App $name",
        score: Int = if (level == RiskLevel.GREEN) 0 else 80,
    ) = ResultApp(
        packageName = "com.example.$name",
        label = label,
        risk = aRiskResult(score = score, level = level, signals = linkedSetOf(*signals)),
    )

    private val withGreens =
        content(
            app("b-green", RiskLevel.GREEN),
            app("yellow", RiskLevel.YELLOW, Signal.SMS_PERMISSION, score = 45),
            app("a-green", RiskLevel.GREEN),
            app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE),
        )

    private val threeHundred =
        content(
            *(0 until 150).map { red("a%03d".format(it)) }.toTypedArray(),
            *(0 until 150).map { app("g%03d".format(it), RiskLevel.GREEN) }.toTypedArray(),
        )

    private companion object {
        val NO_ICONS = AppIconLoader { _, _ -> null }

        // 150 alertas, o cabeçalho e 150 verdes: o último índice é 300.
        const val LAST_INDEX = 300
        const val MAX_COMPOSED_ROWS = 40

        // Textos exatos da tabela de textos do plano e da seção 10 da especificação.
        const val TITLE = "Resultado"
        const val LOADING = "Carregando"
        const val FIRST_TIME = "Ainda não verificamos seu aparelho"
        const val ERROR = "Não conseguimos mostrar a lista agora. Tente de novo."
        const val RETRY = "Tentar de novo"
        const val NOTHING_SUSPICIOUS = "Nada suspeito encontrado."
        const val HEADER = "2 apps sem nada suspeito"
        const val COLLAPSED = "recolhida"
        const val EXPANDED = "aberta"

        // Os nove rótulos da tabela de textos do plano, na ordem de S1 a S9.
        const val ALL_NINE_REASONS =
            "Instalado fora da loja, pode usar NFC, pode se passar por cartão, tem acessibilidade ligada, " +
                "pode aparecer por cima de outros apps, instalado há poucos dias, " +
                "é o app de pagamento por aproximação, pode ler ou receber SMS e nome parecido com o de um banco"
    }
}
