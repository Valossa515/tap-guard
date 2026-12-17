package io.github.valossa515.tapguard.ui.appdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.valossa515.tapguard.core.data.repository.ScanResultRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.isExpectedFailure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado da T4: o app de [packageName] na última varredura terminada, observada pelo
 * [ScanResultRepository] (a mesma da T2 e da T3, ADR-028), junto com a conferência de "ainda instalado".
 *
 * - **Pacote:** entra por injeção assistida ([Factory]), não pelo `SavedStateHandle`. É procurado nos
 *   alertas e nos verdes; sem varredura ou sem o pacote, [AppDetailUiState.NotInLastScan].
 * - **Só leitura:** a T4 não varre. "Verificar agora" volta para a T2, que varre.
 * - **Instalado:** [onScreenResumed] confere a cada volta ao primeiro plano, porque o diálogo de
 *   desinstalar não devolve resultado. Desinstalado tem prioridade sobre a varredura; "ainda não
 *   conferido" mostra a varredura.
 * - **Erro:** só as falhas conhecidas da leitura viram [AppDetailUiState.Error] (`isExpectedFailure`).
 *   O cancelamento é relançado, e qualquer outra exceção também. Sem log.
 * - **Tentar de novo:** a leitura termina quando falha, então [onRetryClick] assina de novo.
 * - **Ícone:** [icons] é o carregador do grafo, sem cache: a T4 mostra um ícone só.
 */
@HiltViewModel(assistedFactory = AppDetailViewModel.Factory::class)
class AppDetailViewModel
    @AssistedInject
    constructor(
        @Assisted private val packageName: String,
        private val results: ScanResultRepository,
        private val installed: InstalledPackageChecker,
        iconLoader: AppIconLoader,
    ) : ViewModel() {
        private val readAttempts = MutableStateFlow(0)
        private val isInstalled = MutableStateFlow<Boolean?>(null)

        val icons: AppIconLoader = iconLoader

        @OptIn(ExperimentalCoroutinesApi::class)
        val uiState: StateFlow<AppDetailUiState> =
            combine(readAttempts.flatMapLatest { read() }, isInstalled) { read, installed ->
                if (installed == false && read != AppDetailUiState.Error) AppDetailUiState.Uninstalled else read
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppDetailUiState.Loading)

        fun onScreenResumed() {
            viewModelScope.launch { isInstalled.value = installed.isInstalled(packageName) }
        }

        fun onRetryClick() {
            readAttempts.update { it + 1 }
        }

        private fun read(): Flow<AppDetailUiState> =
            results
                .observeLatestResult()
                .map<ScanResult?, AppDetailUiState> { result ->
                    result?.appOrNull()?.let(AppDetailUiState::Content) ?: AppDetailUiState.NotInLastScan
                }.catch { error -> if (error.isExpectedFailure()) emit(AppDetailUiState.Error) else throw error }

        private fun ScanResult.appOrNull() = (alerts + greens).firstOrNull { it.packageName == packageName }

        /** Cria o ViewModel com o pacote da rota (`hiltViewModel(creationCallback)` na tela com estado). */
        @AssistedFactory
        interface Factory {
            fun create(packageName: String): AppDetailViewModel
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
