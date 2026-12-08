package io.github.valossa515.tapguard.ui.home

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel

/** Os quatro estados da T2 (§10): carregando, vazio, conteúdo e erro. */
sealed interface HomeUiState {
    /** Antes da primeira leitura do banco. */
    data object Loading : HomeUiState

    /** Nenhuma varredura salva; [isScanning] com a primeira em andamento. */
    data class Empty(
        val isScanning: Boolean,
    ) : HomeUiState

    /** A última varredura salva; [isScanning] com uma nova em andamento. */
    data class Content(
        val summary: HomeSummary,
        val isScanning: Boolean,
    ) : HomeUiState

    /**
     * A varredura ou a leitura falhou. [previous] é a última varredura salva quando só a varredura
     * falhou, e `null` quando a leitura falhou ou não havia nenhuma.
     */
    data class Error(
        val previous: HomeSummary?,
    ) : HomeUiState
}

/** A última varredura como a T2 a mostra: o pior nível (do domínio), as contagens e a data. */
data class HomeSummary(
    val level: RiskLevel,
    val redCount: Int,
    val yellowCount: Int,
    val greenCount: Int,
    val lastScan: LastScanLabel,
)
