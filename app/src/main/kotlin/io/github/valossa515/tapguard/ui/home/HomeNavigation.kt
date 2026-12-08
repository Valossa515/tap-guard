package io.github.valossa515.tapguard.ui.home

/**
 * As saídas da T2, cada uma só navega: cartão (T5), emergência (T7), configurações (T8) e
 * "Ver apps" (T3, só no estado de conteúdo). Quem monta é o `TapGuardNavHost`.
 */
data class HomeNavigation(
    val onTestCardClick: () -> Unit,
    val onEmergencyClick: () -> Unit,
    val onSettingsClick: () -> Unit,
    val onSeeAppsClick: () -> Unit,
)
