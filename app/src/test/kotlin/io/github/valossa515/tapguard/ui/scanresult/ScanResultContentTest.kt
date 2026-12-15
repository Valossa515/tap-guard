package io.github.valossa515.tapguard.ui.scanresult

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.APP_ICON_PLACEHOLDER_TAG
import io.github.valossa515.tapguard.ui.theme.TapGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScanResultContentTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val clicks = mutableListOf<String>()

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
    fun `row without icon shows the neutral placeholder`() {
        show(app("red", RiskLevel.RED, Signal.BANK_LOOKALIKE), app("green", RiskLevel.GREEN))

        val placeholders = compose.onAllNodesWithTag(APP_ICON_PLACEHOLDER_TAG, useUnmergedTree = true)
        placeholders.assertCountEquals(2)
        repeat(2) {
            placeholders[it].assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
        }
    }

    private fun show(vararg apps: ResultApp) {
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()
            .setContent {
                TapGuardTheme {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        apps.forEach { ScanResultRow(app = it, onAppClick = { packageName -> clicks += packageName }) }
                    }
                }
            }
    }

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

    private companion object {
        // Os nove rótulos da tabela de textos do plano, na ordem de S1 a S9.
        const val ALL_NINE_REASONS =
            "Instalado fora da loja, pode usar NFC, pode se passar por cartão, tem acessibilidade ligada, " +
                "pode aparecer por cima de outros apps, instalado há poucos dias, " +
                "é o app de pagamento por aproximação, pode ler ou receber SMS e nome parecido com o de um banco"
    }
}
