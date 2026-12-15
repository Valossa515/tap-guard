package io.github.valossa515.tapguard.ui.scanresult

import io.github.valossa515.tapguard.core.domain.scan.ScanResult

/** Os quatro estados da T3 (§10): carregando, vazio, conteúdo e erro. */
sealed interface ScanResultUiState {
    /** Antes da primeira leitura do banco. */
    data object Loading : ScanResultUiState

    /** Nenhuma varredura salva. */
    data object Empty : ScanResultUiState

    /**
     * Os apps da última varredura, já separados e ordenados pelo domínio. Sem alertas, a tela mostra
     * "Nada suspeito encontrado." e os verdes na lista recolhida.
     */
    data class Content(
        val result: ScanResult,
    ) : ScanResultUiState

    /** A leitura falhou. A T3 não varre, então não há resultado anterior para mostrar junto. */
    data object Error : ScanResultUiState
}
