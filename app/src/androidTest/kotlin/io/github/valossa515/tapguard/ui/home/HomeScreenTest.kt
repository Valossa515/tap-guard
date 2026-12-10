package io.github.valossa515.tapguard.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.MainActivity
import io.github.valossa515.tapguard.scan.decoysArgument
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A T2 com o grafo real do Hilt (SPEC-030): a `MainActivity`, o `hiltViewModel()` da `HomeScreen` e a
 * varredura real da abertura, com as iscas instaladas por `.github/scripts/ponta-a-ponta.sh rodar`.
 *
 * As iscas esperadas vêm do argumento `decoys`; sem ele, as cinco são esperadas, como no `DecoyScanTest`.
 * Toda isca é pelo menos amarela, então o semáforo nunca pode ser verde aqui. O banco pode ter varreduras
 * de outros testes: a espera é pelo fim da varredura da abertura.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsContentFromAppOpenScanAndIsNotGreenWithDecoys() {
        openHomeAfterAppOpenScan()

        compose.onNodeWithText(TODAY_PREFIX, substring = true).assertExists()
        compose.onNodeWithText(GREEN_TEXT).assertDoesNotExist()
        compose.onNodeWithContentDescription(GREEN_ICON).assertDoesNotExist()
        val notGreen = compose.onAllNodes(hasText(RED_TEXT) or hasText(YELLOW_TEXT)).fetchSemanticsNodes()
        assertEquals("Semáforo não vermelho nem amarelo com as iscas ${decoysArgument()}", 1, notGreen.size)
    }

    @Test
    fun seeAppsOpensScanResult() {
        openHomeAfterAppOpenScan()

        compose
            .onNodeWithText(SEE_APPS)
            .performScrollTo()
            .performClick()

        compose.onNodeWithText(SCAN_RESULT_TITLE).assertIsDisplayed()
    }

    private fun openHomeAfterAppOpenScan() {
        compose.onNodeWithText(CONTINUE).performClick()
        compose.waitUntil(timeoutMillis = SCAN_TIMEOUT_MILLIS) {
            compose.onAllNodes(hasText(SCANNING)).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodes(hasText(SEE_APPS)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        // A varredura a frio no A54 levou 1,1 s; a margem cobre o emulador lento do CI (API 26).
        const val SCAN_TIMEOUT_MILLIS = 60_000L

        // Textos exatos da seção 10 da especificação e da tabela D7 do plano, escritos à mão.
        const val CONTINUE = "Começar"
        const val SCANNING = "Verificando seu aparelho…"
        const val SEE_APPS = "Ver apps"
        const val TODAY_PREFIX = "Última verificação: hoje às "
        const val SCAN_RESULT_TITLE = "Resultado"
        const val GREEN_TEXT = "Nada suspeito encontrado."
        const val YELLOW_TEXT = "Encontramos apps que merecem atenção."
        const val RED_TEXT = "Encontramos um app com perfil de golpe. Veja o que fazer."
        const val GREEN_ICON = "Nível verde"
    }
}
