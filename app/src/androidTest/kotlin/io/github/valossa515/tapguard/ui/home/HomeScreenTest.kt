package io.github.valossa515.tapguard.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.MainActivity
import io.github.valossa515.tapguard.scan.DecoyVariant
import io.github.valossa515.tapguard.scan.decoysArgument
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A T2 e a T3 com o grafo real do Hilt (SPEC-030 e SPEC-031): a `MainActivity`, o `hiltViewModel()` da `HomeScreen` e a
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

    /**
     * A T3 com o grafo real (SPEC-031). A lista dos verdes fica recolhida, então uma isca só é achada se
     * estiver entre os alertas, por cima do cabeçalho dos verdes: nenhuma isca depois de um verde.
     */
    @Test
    fun seeAppsListsDecoysAsScamProfileAndOpensDetail() {
        openHomeAfterAppOpenScan()
        compose
            .onNodeWithText(SEE_APPS)
            .performScrollTo()
            .performClick()
        val decoys = decoysArgument().sortedBy { it.ordinal }

        decoys.forEach { decoy ->
            val row = hasText(label(decoy)) and hasText(RED_BADGE)
            compose.onNode(hasScrollAction()).performScrollToNode(row)
            compose.onNode(row).assertIsDisplayed()
        }
        if (DecoyVariant.LOOKALIKE in decoys) {
            compose
                .onNode(hasText(label(DecoyVariant.LOOKALIKE)) and hasText(BANK_REASON, substring = true))
                .assertExists()
        }
        val first = decoys.first()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(label(first)))
        compose.onNodeWithText(label(first)).performClick()

        compose.onNodeWithText(APP_DETAIL_TITLE).assertIsDisplayed()
        compose.onNodeWithText("Pacote: ${first.packageName}").assertIsDisplayed()
    }

    private fun label(decoy: DecoyVariant) =
        when (decoy) {
            DecoyVariant.NFC_ONLY -> "Teste Tap Guard NFC"
            DecoyVariant.HCE -> "Teste Tap Guard HCE"
            DecoyVariant.HCE_DISABLED -> "Teste Tap Guard HCE Off"
            DecoyVariant.FULL -> "Teste Tap Guard Completo"
            DecoyVariant.LOOKALIKE -> "Banco Tap Guard Teste"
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

        // Textos da T3 e da T4 (SPEC-031), também escritos à mão; os rótulos das iscas estão em label().
        const val RED_BADGE = "Perfil de golpe"
        const val BANK_REASON = "nome parecido com o de um banco"
        const val APP_DETAIL_TITLE = "Detalhe do app"
    }
}
