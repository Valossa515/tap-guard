package io.github.valossa515.tapguard.ui.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** O pedido de varredura deixado pela T4 na T2 (SPEC-032), atendido uma vez pelo [ScanRequestEffect]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScanRequestEffectTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val events = mutableListOf<String>()
    private val request = mutableStateOf(HomeScanRequest.None)
    private val recompositions = mutableIntStateOf(0)

    @Test
    fun `pending request scans once then marks handled`() {
        show(pendingRequest())

        assertEquals(listOf(SCANNED, HANDLED), events)
    }

    @Test
    fun `recomposition does not scan twice`() {
        show(pendingRequest())

        request.value = pendingRequest()
        recompositions.intValue++
        compose.waitForIdle()

        assertEquals(listOf(SCANNED, HANDLED), events)
    }

    @Test
    fun `no pending request does not scan`() {
        show(HomeScanRequest.None)

        assertEquals(emptyList<String>(), events)
    }

    private fun pendingRequest() = HomeScanRequest(pending = true) { events += HANDLED }

    private fun show(initial: HomeScanRequest) {
        request.value = initial
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()
            .setContent {
                // Lido aqui para a recomposição do teste passar pelo efeito com o pedido atual.
                recompositions.intValue
                ScanRequestEffect(request = request.value, onScanNow = { events += SCANNED })
            }
        compose.waitForIdle()
    }

    private companion object {
        const val SCANNED = "varreu"
        const val HANDLED = "atendido"
    }
}
