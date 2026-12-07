package io.github.valossa515.tapguard.core.domain.scan

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Instant

class ScanSummaryTest {
    @Test
    fun `fields are read back`() {
        val summary = aSummary(green = 40, yellow = 2, red = 1)

        assertEquals(FINISHED, summary.finishedAt)
        assertEquals(40, summary.greenCount)
        assertEquals(2, summary.yellowCount)
        assertEquals(1, summary.redCount)
    }

    @Test
    fun `only green apps is green`() {
        assertEquals(RiskLevel.GREEN, aSummary(green = 40).worstLevel)
    }

    @Test
    fun `one yellow app without red is yellow`() {
        assertEquals(RiskLevel.YELLOW, aSummary(green = 40, yellow = 1).worstLevel)
    }

    @Test
    fun `one red app with yellow apps is red`() {
        assertEquals(RiskLevel.RED, aSummary(green = 40, yellow = 2, red = 1).worstLevel)
    }

    @Test
    fun `one red app without yellow is red`() {
        assertEquals(RiskLevel.RED, aSummary(red = 1).worstLevel)
    }

    @Test
    fun `scan without apps is green`() {
        assertEquals(RiskLevel.GREEN, aSummary().worstLevel)
    }

    @Test
    fun `negative count in each field is rejected with a fixed message`() {
        val cases = listOf({ aSummary(green = -1) }, { aSummary(yellow = -1) }, { aSummary(red = -1) })

        cases.forEach { create ->
            val error = assertThrows(IllegalArgumentException::class.java) { create() }
            assertEquals("Contagem negativa no resumo da varredura", error.message)
        }
    }

    private fun aSummary(
        green: Int = 0,
        yellow: Int = 0,
        red: Int = 0,
    ) = ScanSummary(finishedAt = FINISHED, greenCount = green, yellowCount = yellow, redCount = red)

    private companion object {
        val FINISHED: Instant = Instant.parse("2026-12-07T17:32:00Z")
    }
}
