package io.github.valossa515.tapguard.ui.components

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class RiskLevelUiTest {
    @Test
    fun `maps each domain level to the same interface level`() {
        val expected =
            mapOf(
                RiskLevel.GREEN to RiskLevelUi.GREEN,
                RiskLevel.YELLOW to RiskLevelUi.YELLOW,
                RiskLevel.RED to RiskLevelUi.RED,
            )

        assertEquals(expected, RiskLevel.entries.associateWith { it.toUi() })
    }
}
