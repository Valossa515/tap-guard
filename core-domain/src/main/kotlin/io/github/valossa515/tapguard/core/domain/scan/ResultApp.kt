package io.github.valossa515.tapguard.core.domain.scan

import io.github.valossa515.tapguard.core.domain.risk.RiskResult

/**
 * Um app da última varredura como a tela de resultado o mostra (SPEC-031): o pacote, o nome gravado
 * na varredura (no idioma que o aparelho tinha naquela hora) e o risco.
 */
data class ResultApp(
    val packageName: String,
    val label: String,
    val risk: RiskResult,
)
