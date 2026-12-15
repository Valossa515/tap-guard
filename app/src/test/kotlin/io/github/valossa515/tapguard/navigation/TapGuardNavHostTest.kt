package io.github.valossa515.tapguard.navigation

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.home.HomeContent
import io.github.valossa515.tapguard.ui.home.HomeSummary
import io.github.valossa515.tapguard.ui.home.HomeUiState
import io.github.valossa515.tapguard.ui.home.LastScanLabel
import io.github.valossa515.tapguard.ui.scanresult.ScanResultContent
import io.github.valossa515.tapguard.ui.scanresult.ScanResultUiState
import io.github.valossa515.tapguard.ui.theme.TapGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Navegação sem Hilt (SPEC-030 e SPEC-031): uma `ComponentActivity` simples com uma T2 e uma T3 falsas,
 * o [HomeContent] e o [ScanResultContent] com resultados fixos, sem ViewModel e sem varredura. Se o
 * `NavHost` ignorasse o `homeScreen` ou o `scanResultScreen`, o `hiltViewModel()` do padrão quebraria
 * nesta Activity.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TapGuardNavHostTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var activity: ComponentActivity
    private var scanClicks = 0

    @Before
    fun setUp() {
        activity =
            Robolectric
                .buildActivity(ComponentActivity::class.java)
                .setup()
                .get()
        activity.setContent {
            TapGuardTheme {
                TapGuardNavHost(
                    homeScreen = { navigation ->
                        HomeContent(FAKE_HOME, onScanNowClick = { scanClicks++ }, navigation = navigation)
                    },
                    scanResultScreen = { onAppClick ->
                        ScanResultContent(
                            FAKE_RESULT,
                            onAppClick = onAppClick,
                            onRetryClick = {},
                            iconLoader = { _, _ -> null },
                        )
                    },
                )
            }
        }
    }

    @Test
    fun `app starts on onboarding`() {
        assertShown(R.string.onboarding_title)
    }

    @Test
    fun `onboarding goes to the fake home`() {
        click(R.string.onboarding_continue)

        assertShown(R.string.home_title)
        compose.onNodeWithText(FAKE_HOME_DATE).assertExists()
    }

    @Test
    fun `home goes to card test intro`() {
        goToHome()

        clickOnHome(R.string.home_test_card)

        assertShown(R.string.card_test_intro_title)
    }

    @Test
    fun `home goes to emergency`() {
        goToHome()

        clickOnHome(R.string.home_emergency)

        assertShown(R.string.emergency_title)
    }

    @Test
    fun `home goes to settings`() {
        goToHome()

        clickOnHome(R.string.home_settings)

        assertShown(R.string.settings_title)
        compose.onNodeWithText(text(R.string.settings_alert_history)).assertIsDisplayed()
    }

    @Test
    fun `see apps goes to the fake scan result`() {
        goToHome()

        clickOnHome(R.string.home_see_apps)

        assertShown(R.string.scan_result_title)
        compose.onNodeWithText(FAKE_APP_LABEL).assertIsDisplayed()
    }

    @Test
    fun `scan now stays on home and only calls the fake scan`() {
        goToHome()

        clickOnHome(R.string.home_scan_now)

        assertShown(R.string.home_title)
        compose.onNodeWithText(text(R.string.scan_result_title)).assertDoesNotExist()
        assertEquals(1, scanClicks)
    }

    @Test
    fun `scan result row goes to app detail with its package`() {
        goToHome()
        clickOnHome(R.string.home_see_apps)

        compose.onNodeWithText(FAKE_APP_LABEL).performClick()
        compose.waitForIdle()

        assertShown(R.string.app_detail_title)
        compose.onNodeWithText("Pacote: com.example.fake").assertIsDisplayed()
    }

    @Test
    fun `card test intro goes to card test reading`() {
        goToHome()
        clickOnHome(R.string.home_test_card)

        click(R.string.card_test_intro_continue)

        assertShown(R.string.card_test_reading_title)
    }

    @Test
    fun `settings goes to alert history then app detail with provisional package name`() {
        goToHome()
        clickOnHome(R.string.home_settings)

        click(R.string.settings_alert_history)
        assertShown(R.string.alert_history_title)
        click(R.string.alert_history_provisional_alert)

        assertShown(R.string.app_detail_title)
        compose.onNodeWithText(PROVISIONAL_PACKAGE_TEXT).assertIsDisplayed()
    }

    @Test
    fun `back on home after onboarding closes the app`() {
        goToHome()

        pressBack()

        assertTrue(activity.isFinishing)
    }

    @Test
    fun `card test reading returns to existing home and back closes the app`() {
        goToHome()
        clickOnHome(R.string.home_test_card)
        click(R.string.card_test_intro_continue)

        click(R.string.card_test_reading_done)
        // A T2 volta rolada até "Testar meu cartão": com o lugar do aviso da varredura sempre ocupado
        // (SPEC-031), ela passa da altura padrão do Robolectric (470 dp).
        compose.onNodeWithText(text(R.string.home_title)).performScrollTo().assertIsDisplayed()
        pressBack()

        assertTrue(activity.isFinishing)
    }

    private fun goToHome() {
        click(R.string.onboarding_continue)
        assertShown(R.string.home_title)
    }

    private fun click(
        @StringRes label: Int,
    ) {
        compose.onNodeWithText(text(label)).performClick()
        compose.waitForIdle()
    }

    /** A coluna da T2 rola: o botão pode estar abaixo da tela do Robolectric. */
    private fun clickOnHome(
        @StringRes label: Int,
    ) {
        compose
            .onNodeWithText(text(label))
            .performScrollTo()
            .performClick()
        compose.waitForIdle()
    }

    private fun assertShown(
        @StringRes title: Int,
    ) {
        compose.onNodeWithText(text(title)).assertIsDisplayed()
    }

    private fun pressBack() {
        activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
    }

    private fun text(
        @StringRes id: Int,
    ): String = activity.getString(id)

    private companion object {
        const val PROVISIONAL_PACKAGE_TEXT = "Pacote: io.github.valossa515.tapguard.decoy"
        const val FAKE_HOME_DATE = "Última verificação: hoje às 14:32"
        const val FAKE_APP_LABEL = "App falso"
        val FAKE_RESULT =
            ScanResultUiState.Content(
                ScanResult(
                    listOf(
                        ResultApp(
                            packageName = "com.example.fake",
                            label = FAKE_APP_LABEL,
                            risk =
                                aRiskResult(score = 80, level = RiskLevel.RED, signals = setOf(Signal.BANK_LOOKALIKE)),
                        ),
                    ),
                ),
            )
        val FAKE_HOME =
            HomeUiState.Content(
                HomeSummary(
                    level = RiskLevel.YELLOW,
                    redCount = 0,
                    yellowCount = 1,
                    greenCount = 4,
                    lastScan = LastScanLabel.Today("14:32"),
                ),
                isScanning = false,
            )
    }
}
