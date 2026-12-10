package io.github.valossa515.tapguard.ui.components

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel

/** Nível de risco como a interface o mostra. Não tem lógica de score: o nível vem do domínio por [toUi]. */
enum class RiskLevelUi {
    GREEN,
    YELLOW,
    RED,
}

/** O nível do domínio como a interface o mostra, um para um (SPEC-030). */
fun RiskLevel.toUi(): RiskLevelUi =
    when (this) {
        RiskLevel.GREEN -> RiskLevelUi.GREEN
        RiskLevel.YELLOW -> RiskLevelUi.YELLOW
        RiskLevel.RED -> RiskLevelUi.RED
    }
