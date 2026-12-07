package io.github.valossa515.tapguard.core.domain.scan

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import java.time.Instant

/**
 * Resumo de uma varredura terminada, como a tela inicial o mostra (RF-104): quando terminou e
 * quantos apps ficaram em cada nível. As contagens são pelo nível final, então um app confiável já
 * conta como verde. Uma contagem negativa lança [IllegalArgumentException].
 */
data class ScanSummary(
    val finishedAt: Instant,
    val greenCount: Int,
    val yellowCount: Int,
    val redCount: Int,
) {
    init {
        require(greenCount >= 0 && yellowCount >= 0 && redCount >= 0) { NEGATIVE_COUNT_MESSAGE }
    }

    /**
     * Pior nível encontrado: vermelho se houver algum vermelho, senão amarelo se houver algum
     * amarelo, senão verde (inclusive numa varredura sem apps).
     */
    val worstLevel: RiskLevel
        get() =
            when {
                redCount > 0 -> RiskLevel.RED
                yellowCount > 0 -> RiskLevel.YELLOW
                else -> RiskLevel.GREEN
            }

    private companion object {
        const val NEGATIVE_COUNT_MESSAGE = "Contagem negativa no resumo da varredura"
    }
}
