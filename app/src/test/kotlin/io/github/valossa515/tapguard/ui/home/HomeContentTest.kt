package io.github.valossa515.tapguard.ui.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.ui.components.RiskLevelUi
import io.github.valossa515.tapguard.ui.components.riskLevelColors
import io.github.valossa515.tapguard.ui.theme.TapGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeContentTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val clicks = mutableListOf<String>()
    private val state = mutableStateOf<HomeUiState>(HomeUiState.Loading)

    @Test
    fun `loading shows only the progress with card emergency and settings`() {
        show(HomeUiState.Loading)

        assertProgressCount(1)
        assertExists(TEST_CARD, EMERGENCY, SETTINGS)
        compose.onNodeWithText(SCAN_NOW).assertIsEnabled()
        assertDoesNotExist(FIRST_TIME, ERROR, SEE_APPS, SCANNING)
    }

    @Test
    fun `empty shows the first time message`() {
        show(HomeUiState.Empty(isScanning = false))

        assertExists(FIRST_TIME)
        compose.onNodeWithText(SCAN_NOW).assertIsEnabled()
        assertProgressCount(0)
        assertDoesNotExist(SCANNING, SEE_APPS)
    }

    @Test
    fun `empty while scanning shows the indicator with text and a disabled button`() {
        show(HomeUiState.Empty(isScanning = true))

        assertExists(FIRST_TIME, SCANNING)
        assertProgressCount(1)
        compose.onNodeWithText(SCAN_NOW).assertIsNotEnabled()
    }

    @Test
    fun `content shows the date the enabled button and see apps`() {
        show(HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = false))

        assertExists("Última verificação: hoje às 14:32", SEE_APPS)
        compose.onNodeWithText(SCAN_NOW).assertIsEnabled()
        assertDoesNotExist(SCANNING, FIRST_TIME, ERROR)
    }

    @Test
    fun `content while scanning keeps the previous date under the indicator`() {
        show(HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = true))

        assertExists("Última verificação: hoje às 14:32", SCANNING, SEE_APPS)
        compose.onNodeWithText(SCAN_NOW).assertIsNotEnabled()
    }

    @Test
    fun `clicking the disabled scan button does nothing`() {
        show(HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = true))

        click(SCAN_NOW)

        assertEquals(emptyList<String>(), clicks)
    }

    @Test
    fun `error with previous shows the message and the date without see apps`() {
        show(HomeUiState.Error(previous = summary(LastScanLabel.Yesterday("09:10"))))

        assertExists(ERROR, "Última verificação: ontem às 09:10")
        compose.onNodeWithText(SCAN_NOW).assertIsEnabled()
        assertDoesNotExist(SEE_APPS)
    }

    @Test
    fun `error without previous shows only the message with an enabled button`() {
        show(HomeUiState.Error(previous = null))

        assertExists(ERROR)
        compose.onNodeWithText(SCAN_NOW).assertIsEnabled()
        compose.onNodeWithText("Última verificação", substring = true).assertDoesNotExist()
        assertDoesNotExist(SEE_APPS)
    }

    @Test
    fun `date texts for yesterday and for a full date`() {
        show(HomeUiState.Content(summary(LastScanLabel.Yesterday("09:10")), isScanning = false))
        assertExists("Última verificação: ontem às 09:10")

        state.value = HomeUiState.Content(summary(LastScanLabel.OnDate("05/12/2026", "14:32")), isScanning = false)

        assertExists("Última verificação: em 05/12/2026 às 14:32")
    }

    @Test
    fun `clicks call the scan and each navigation lambda`() {
        show(HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = false))

        listOf(SCAN_NOW, TEST_CARD, EMERGENCY, SETTINGS, SEE_APPS).forEach(::click)

        assertEquals(listOf("scan", "card", "emergency", "settings", "seeApps"), clicks)
    }

    @Test
    fun `card and emergency in the four states and see apps only in content`() {
        show(HomeUiState.Loading)
        val states =
            listOf(
                HomeUiState.Loading,
                HomeUiState.Empty(isScanning = false),
                HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = false),
                HomeUiState.Error(previous = summary(LastScanLabel.Today("14:32"))),
            )

        states.forEach { uiState ->
            state.value = uiState

            assertExists(TEST_CARD, EMERGENCY)
            val seeApps = compose.onNodeWithText(SEE_APPS)
            if (uiState is HomeUiState.Content) seeApps.assertExists() else seeApps.assertDoesNotExist()
        }
    }

    @Test
    fun `loading has no light and no counts`() {
        show(HomeUiState.Loading)

        listOf(RED_ICON, YELLOW_ICON, GREEN_ICON).forEach {
            compose.onNodeWithContentDescription(it).assertDoesNotExist()
        }
        assertDoesNotExist(RED_TEXT, YELLOW_TEXT, GREEN_TEXT)
        listOf("perfil de golpe", "atenção", "sem nada suspeito").forEach(::assertNoTextContaining)
    }

    @Test
    fun `loading progress has a description for the screen reader`() {
        show(HomeUiState.Loading)

        compose
            .onNode(hasContentDescription(LOADING) and hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertExists()
    }

    @Test
    fun `content shows the light and the counts`() {
        show(content(RiskLevel.RED, red = 1, yellow = 2, green = 40))

        compose.onNodeWithContentDescription(RED_ICON).assertExists()
        assertExists(RED_TEXT, "1 app com perfil de golpe", "2 apps merecem atenção", "40 apps sem nada suspeito")
    }

    @Test
    fun `zero shows the red and yellow phrases and no green line`() {
        show(content(RiskLevel.GREEN, red = 0, yellow = 0, green = 0))

        assertExists(GREEN_TEXT, "Nenhum app com perfil de golpe", "Nenhum app merece atenção")
        assertNoTextContaining("sem nada suspeito")
        assertNoTextContaining("0 app")
    }

    @Test
    fun `one uses the singular`() {
        show(content(RiskLevel.RED, red = 1, yellow = 1, green = 1))

        assertExists("1 app com perfil de golpe", "1 app merece atenção", "1 app sem nada suspeito")
    }

    @Test
    fun `error with previous shows the previous light and counts`() {
        show(HomeUiState.Error(previous = summary(LastScanLabel.Today("14:32"))))

        compose.onNodeWithContentDescription(YELLOW_ICON).assertExists()
        assertExists(ERROR, YELLOW_TEXT, *SUMMARY_COUNTS)
        assertDoesNotExist(SEE_APPS)
    }

    @Test
    fun `light has an icon description and a phrase and each count is text while scanning`() {
        show(HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = true))

        compose.onNodeWithContentDescription(YELLOW_ICON).assertExists()
        assertExists(YELLOW_TEXT, *SUMMARY_COUNTS, SCANNING)
    }

    @Test
    @Config(qualifiers = "+night")
    fun `content in night mode uses the dark light colors`() {
        show(content(RiskLevel.RED, red = 1, yellow = 2, green = 40))

        assertEquals(riskLevelColors(RiskLevelUi.RED, darkTheme = true).content, textColor(RED_TEXT))
        assertExists("1 app com perfil de golpe", "2 apps merecem atenção", "40 apps sem nada suspeito")
    }

    @Test
    fun `buttons keep their place when the scan starts in empty and in content`() {
        show(HomeUiState.Empty(isScanning = false))
        val idle = buttonBounds()

        state.value = HomeUiState.Empty(isScanning = true)

        assertExists(SCANNING)
        assertEquals(idle, buttonBounds())
        state.value = HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = false)
        val contentIdle = buttonBounds()
        assertDoesNotExist(SCANNING)
        state.value = HomeUiState.Content(summary(LastScanLabel.Today("14:32")), isScanning = true)
        assertExists(SCANNING)
        assertEquals(contentIdle, buttonBounds())
    }

    private fun buttonBounds() = listOf(SCAN_NOW, EMERGENCY).map { bounds(it) }

    private fun bounds(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun show(uiState: HomeUiState) {
        state.value = uiState
        val navigation =
            HomeNavigation(
                onTestCardClick = { clicks += "card" },
                onEmergencyClick = { clicks += "emergency" },
                onSettingsClick = { clicks += "settings" },
                onSeeAppsClick = { clicks += "seeApps" },
            )
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()
            .setContent {
                TapGuardTheme { HomeContent(state.value, onScanNowClick = { clicks += "scan" }, navigation) }
            }
    }

    private fun click(text: String) {
        compose
            .onNodeWithText(text)
            .performScrollTo()
            .performClick()
    }

    private fun assertExists(vararg texts: String) {
        texts.forEach { compose.onNodeWithText(it).assertExists() }
    }

    private fun assertDoesNotExist(vararg texts: String) {
        texts.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    private fun assertNoTextContaining(text: String) {
        compose.onNodeWithText(text, substring = true).assertDoesNotExist()
    }

    private fun textColor(text: String): Color {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts
            .single()
            .layoutInput
            .style
            .color
    }

    private fun assertProgressCount(count: Int) {
        compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertCountEquals(count)
    }

    private fun summary(lastScan: LastScanLabel) =
        HomeSummary(RiskLevel.YELLOW, redCount = 0, yellowCount = 1, greenCount = 4, lastScan = lastScan)

    private fun content(
        level: RiskLevel,
        red: Int,
        yellow: Int,
        green: Int,
    ) = HomeUiState.Content(
        HomeSummary(level, red, yellow, green, LastScanLabel.Today("14:32")),
        isScanning = false,
    )

    private companion object {
        // Textos exatos da tabela D7 do plano e da seção 10 da especificação.
        const val SCAN_NOW = "Verificar agora"
        const val TEST_CARD = "Testar meu cartão"
        const val EMERGENCY = "Acho que caí em um golpe"
        const val SETTINGS = "Configurações"
        const val SEE_APPS = "Ver apps"
        const val FIRST_TIME = "Ainda não verificamos seu aparelho"
        const val SCANNING = "Verificando seu aparelho…"
        const val ERROR = "Não conseguimos verificar seu aparelho agora. Tente de novo."
        const val LOADING = "Carregando"
        const val RED_TEXT = "Encontramos um app com perfil de golpe. Veja o que fazer."
        const val YELLOW_TEXT = "Encontramos apps que merecem atenção."
        const val GREEN_TEXT = "Nada suspeito encontrado."
        const val RED_ICON = "Nível vermelho"
        const val YELLOW_ICON = "Nível amarelo"
        const val GREEN_ICON = "Nível verde"

        // As contagens do summary(): amarelo, com 0 vermelho, 1 amarelo e 4 verdes.
        val SUMMARY_COUNTS =
            arrayOf("Nenhum app com perfil de golpe", "1 app merece atenção", "4 apps sem nada suspeito")
    }
}
