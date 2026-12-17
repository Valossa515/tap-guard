package io.github.valossa515.tapguard.ui.appdetail

import io.github.valossa515.tapguard.core.domain.scan.ResultApp

/**
 * Os cinco estados da T4 (§10). A prioridade é: [Loading] antes da primeira leitura, [Error] quando a
 * leitura falha, [Uninstalled] quando o pacote não está mais instalado (sobre a varredura antiga) e,
 * por fim, [NotInLastScan] ou [Content] pela última varredura.
 */
sealed interface AppDetailUiState {
    /** Antes da primeira leitura do banco. */
    data object Loading : AppDetailUiState

    /**
     * O app com o pacote da rota, como a última varredura o gravou: nome, nível, score e sinais. Também
     * enquanto a conferência de "instalado" não respondeu, para não piscar o carregando a cada volta.
     */
    data class Content(
        val app: ResultApp,
    ) : AppDetailUiState

    /** Nenhuma varredura salva, ou o pacote não está na última (link antigo, app instalado depois). */
    data object NotInLastScan : AppDetailUiState

    /** O pacote não está mais instalado, conferido na última volta da T4 ao primeiro plano. */
    data object Uninstalled : AppDetailUiState

    /** A leitura falhou com uma falha conhecida. A T4 não varre, então não há nada para mostrar junto. */
    data object Error : AppDetailUiState
}
