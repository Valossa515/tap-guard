package io.github.valossa515.tapguard.ui.home

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.valossa515.tapguard.core.data.repository.ScanSummaryRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanSummary
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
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
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Provider
import kotlin.coroutines.cancellation.CancellationException

/**
 * Estado da T2: a última varredura salva, observada pelo [ScanSummaryRepository], junto com o
 * andamento da varredura.
 *
 * - **Abertura:** uma varredura `APP_OPEN` na criação, uma vez por ViewModel (não na rotação).
 * - **Botão:** [onScanNowClick] roda uma `MANUAL`. Uma varredura por vez: o toque com outra em
 *   andamento é ignorado.
 * - **Erro:** a falha da varredura mostra [HomeUiState.Error] com o último resultado salvo; a da
 *   leitura, sem ele. Só as falhas conhecidas viram erro (`SecurityException`,
 *   `android.database.SQLException`, `IllegalStateException`, `IllegalArgumentException`); o
 *   cancelamento é sempre relançado, e qualquer outra exceção também. Sem log.
 * - **Fim da varredura:** o estado sai de "verificando" num `finally`, sempre, inclusive quando a
 *   varredura é cancelada ou lança uma exceção fora da lista; o indicador nunca fica preso.
 * - **Nova leitura:** o fluxo de leitura termina quando falha, então a leitura é assinada de novo no
 *   fim de cada varredura, quando a linha nova já está gravada. Com a leitura sã, a nova assinatura
 *   emite o mesmo resumo.
 * - **Data:** [lastScanLabel] com o [clock] e o fuso lido de [zone] a cada estado.
 */
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val scanDevice: ScanDevice,
        private val summaries: ScanSummaryRepository,
        private val clock: Clock,
        private val zone: Provider<ZoneId>,
    ) : ViewModel() {
        private val scan = MutableStateFlow(ScanStatus.IDLE)
        private val readAttempts = MutableStateFlow(0)
        private var scanJob: Job? = null

        @OptIn(ExperimentalCoroutinesApi::class)
        private val read: Flow<Read> =
            readAttempts.flatMapLatest {
                summaries
                    .observeLatest()
                    .map<ScanSummary?, Read> { Read.Loaded(it) }
                    .catch { error -> if (error.isExpectedFailure()) emit(Read.Failed) else throw error }
            }

        val uiState: StateFlow<HomeUiState> =
            combine(read, scan) { read, status -> toUiState(read, status) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HomeUiState.Loading)

        init {
            startScan(ScanTrigger.APP_OPEN)
        }

        fun onScanNowClick() {
            startScan(ScanTrigger.MANUAL)
        }

        private fun startScan(trigger: ScanTrigger) {
            if (scanJob?.isActive == true) return
            scanJob =
                viewModelScope.launch {
                    scan.value = ScanStatus.RUNNING
                    var finalStatus = ScanStatus.IDLE
                    try {
                        if (runScan(trigger) == ScanOutcome.FAILED) finalStatus = ScanStatus.FAILED
                        readAttempts.update { it + 1 }
                    } finally {
                        scan.value = finalStatus
                    }
                }
        }

        private suspend fun runScan(trigger: ScanTrigger): ScanOutcome =
            runCatching { scanDevice(trigger) }
                .fold(
                    onSuccess = { ScanOutcome.FINISHED },
                    onFailure = { error -> if (error.isExpectedFailure()) ScanOutcome.FAILED else throw error },
                )

        private fun toUiState(
            read: Read,
            status: ScanStatus,
        ): HomeUiState =
            when (read) {
                Read.Failed -> HomeUiState.Error(previous = null)
                is Read.Loaded -> loadedState(read.summary?.toHomeSummary(), status)
            }

        private fun loadedState(
            summary: HomeSummary?,
            status: ScanStatus,
        ): HomeUiState {
            val isScanning = status == ScanStatus.RUNNING
            return when {
                status == ScanStatus.FAILED -> HomeUiState.Error(previous = summary)
                summary == null -> HomeUiState.Empty(isScanning = isScanning)
                else -> HomeUiState.Content(summary = summary, isScanning = isScanning)
            }
        }

        private fun ScanSummary.toHomeSummary(): HomeSummary =
            HomeSummary(
                level = worstLevel,
                redCount = redCount,
                yellowCount = yellowCount,
                greenCount = greenCount,
                lastScan = lastScanLabel(finishedAt = finishedAt, now = clock.instant(), zone = zone.get()),
            )

        private enum class ScanStatus { IDLE, RUNNING, FAILED }

        private enum class ScanOutcome { FINISHED, FAILED }

        private sealed interface Read {
            data class Loaded(
                val summary: ScanSummary?,
            ) : Read

            data object Failed : Read
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }

/**
 * Falha conhecida da varredura ou da leitura. O cancelamento é testado primeiro, porque
 * `CancellationException` estende `IllegalStateException` e não pode virar erro. `SQLException` é
 * `android.database.SQLException`, mãe da `SQLiteException` que o Room lança.
 */
private fun Throwable.isExpectedFailure(): Boolean =
    this !is CancellationException &&
        (
            this is SecurityException ||
                this is SQLException ||
                this is IllegalStateException ||
                this is IllegalArgumentException
        )
