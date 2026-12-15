package io.github.valossa515.tapguard.ui.scanresult

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.valossa515.tapguard.core.data.repository.ScanResultRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.components.CachedAppIconLoader
import io.github.valossa515.tapguard.ui.isExpectedFailure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Estado da T3: os apps da última varredura terminada, observados pelo [ScanResultRepository] (a mesma
 * varredura que a T2 resume, ADR-027).
 *
 * - **Só leitura:** a T3 não varre. Ela se atualiza quando uma varredura da T2 grava.
 * - **Erro:** só as falhas conhecidas da leitura viram [ScanResultUiState.Error], pelo mesmo predicado
 *   da T2 (`isExpectedFailure`). O cancelamento é relançado, e qualquer outra exceção também. Sem log.
 * - **Tentar de novo:** o fluxo da leitura termina quando falha, então [onRetryClick] assina a leitura
 *   de novo.
 * - **Ícones:** [icons] guarda os ícones em bytes (4 MiB) e vive com este ViewModel. Na ida à T4, a T3
 *   fica na pilha com o cache; na volta à T2, o ViewModel e o cache são descartados.
 */
@HiltViewModel
class ScanResultViewModel
    @Inject
    constructor(
        private val results: ScanResultRepository,
        iconLoader: AppIconLoader,
    ) : ViewModel() {
        private val readAttempts = MutableStateFlow(0)

        val icons: AppIconLoader = CachedAppIconLoader(iconLoader)

        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<ScanResultUiState> =
            readAttempts
                .flatMapLatest { read() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ScanResultUiState.Loading)

        fun onRetryClick() {
            readAttempts.update { it + 1 }
        }

        private fun read(): Flow<ScanResultUiState> =
            results
                .observeLatestResult()
                .map<ScanResult?, ScanResultUiState> { result ->
                    if (result == null) ScanResultUiState.Empty else ScanResultUiState.Content(result)
                }.catch { error -> if (error.isExpectedFailure()) emit(ScanResultUiState.Error) else throw error }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
