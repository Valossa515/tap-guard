package io.github.valossa515.tapguard.ui.home

import android.database.sqlite.SQLiteException
import io.github.valossa515.tapguard.core.data.repository.ScanSummaryRepository
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanReport
import io.github.valossa515.tapguard.core.domain.scan.ScanSummary
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val scanDevice = FakeScanDevice()
    private val summaries = FakeSummaries()
    private var zone: ZoneId = ZoneId.of("America/Sao_Paulo")

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `state is loading until the first read`() =
        runTest {
            val viewModel = collected()

            assertEquals(HomeUiState.Loading, viewModel.uiState.value)
        }

    @Test
    fun `no saved scan is empty while scanning and content after the app open scan`() =
        runTest {
            summaries.emit(null)
            scanDevice.onFinish = { summaries.emit(SECOND) }
            val viewModel = collected()

            assertEquals(HomeUiState.Empty(isScanning = true), viewModel.uiState.value)

            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(HomeUiState.Content(SECOND_HOME, isScanning = false), viewModel.uiState.value)
        }

    @Test
    fun `saved scan is content while scanning and the new result after the scan`() =
        runTest {
            summaries.emit(FIRST)
            scanDevice.onFinish = { summaries.emit(SECOND) }
            val viewModel = collected()

            assertEquals(HomeUiState.Content(FIRST_HOME, isScanning = true), viewModel.uiState.value)

            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(HomeUiState.Content(SECOND_HOME, isScanning = false), viewModel.uiState.value)
        }

    @Test
    fun `app open scan runs once when the view model is created even without a collector`() =
        runTest {
            viewModel()
            runCurrent()

            assertEquals(listOf(ScanTrigger.APP_OPEN), scanDevice.triggers)
        }

    @Test
    fun `collecting the state again does not scan again`() =
        runTest {
            summaries.emit(FIRST)
            val viewModel = viewModel()
            val firstCollector = collect(viewModel)
            runCurrent()
            scanDevice.finishCurrentScan()
            runCurrent()

            firstCollector.cancel()
            advanceTimeBy(10_000)
            collect(viewModel)
            runCurrent()

            assertEquals(listOf(ScanTrigger.APP_OPEN), scanDevice.triggers)
            assertEquals(HomeUiState.Content(FIRST_HOME, isScanning = false), viewModel.uiState.value)
        }

    @Test
    fun `scan now runs a manual scan`() =
        runTest {
            summaries.emit(FIRST)
            val viewModel = collected()
            scanDevice.finishCurrentScan()
            runCurrent()

            viewModel.onScanNowClick()
            runCurrent()

            assertEquals(listOf(ScanTrigger.APP_OPEN, ScanTrigger.MANUAL), scanDevice.triggers)
            assertEquals(HomeUiState.Content(FIRST_HOME, isScanning = true), viewModel.uiState.value)
        }

    @Test
    fun `taps during the app open scan and during the manual scan are ignored`() =
        runTest {
            summaries.emit(FIRST)
            val viewModel = collected()

            viewModel.onScanNowClick()
            runCurrent()
            assertEquals(listOf(ScanTrigger.APP_OPEN), scanDevice.triggers)

            scanDevice.finishCurrentScan()
            runCurrent()
            viewModel.onScanNowClick()
            runCurrent()
            viewModel.onScanNowClick()
            runCurrent()

            assertEquals(listOf(ScanTrigger.APP_OPEN, ScanTrigger.MANUAL), scanDevice.triggers)
        }

    @Test
    fun `expected scan failure keeps the last saved result`() =
        runTest {
            summaries.emit(FIRST)
            scanDevice.failure = SecurityException("sem permissão")
            val viewModel = collected()

            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(HomeUiState.Error(previous = FIRST_HOME), viewModel.uiState.value)
        }

    @Test
    fun `each expected failure type becomes an error with the last saved result`() =
        runTest {
            summaries.emit(FIRST)
            val failures =
                listOf(
                    SecurityException("sem permissão"),
                    SQLiteException("disco cheio"),
                    IllegalStateException("banco fechado"),
                    IllegalArgumentException("relatório inválido"),
                )

            failures.forEach { failure ->
                val device = FakeScanDevice().apply { this.failure = failure }
                val viewModel = collected(device)
                device.finishCurrentScan()
                runCurrent()

                assertEquals(failure.toString(), HomeUiState.Error(previous = FIRST_HOME), viewModel.uiState.value)
            }
        }

    @Test
    fun `scan failure without a saved scan is an error without previous`() =
        runTest {
            summaries.emit(null)
            scanDevice.failure = IllegalStateException("banco fechado")
            val viewModel = collected()

            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(HomeUiState.Error(previous = null), viewModel.uiState.value)
        }

    @Test
    fun `read failure is an error without previous even while scanning`() =
        runTest {
            summaries.fail(IllegalArgumentException("Contagem negativa no resumo da varredura"))
            val viewModel = collected()

            assertEquals(listOf(ScanTrigger.APP_OPEN), scanDevice.triggers)
            assertEquals(HomeUiState.Error(previous = null), viewModel.uiState.value)
        }

    @Test
    fun `after a read failure a successful scan brings the content back without a new view model`() =
        runTest {
            summaries.emit(FIRST)
            val viewModel = collected()
            scanDevice.finishCurrentScan()
            runCurrent()

            summaries.fail(IllegalArgumentException("Contagem negativa no resumo da varredura"))
            runCurrent()
            assertEquals(HomeUiState.Error(previous = null), viewModel.uiState.value)

            scanDevice.onFinish = { summaries.emit(SECOND) }
            viewModel.onScanNowClick()
            runCurrent()
            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(HomeUiState.Content(SECOND_HOME, isScanning = false), viewModel.uiState.value)
        }

    @Test
    fun `cancellation from the scan or the read never becomes an error and turns the indicator off`() =
        runTest {
            summaries.emit(FIRST)
            scanDevice.failure = CancellationException("cancelada")
            val scanCancelled = collected()
            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(HomeUiState.Content(FIRST_HOME, isScanning = false), scanCancelled.uiState.value)

            summaries.fail(CancellationException("cancelada"))
            val readCancelled = collected(FakeScanDevice())

            assertEquals(HomeUiState.Loading, readCancelled.uiState.value)
        }

    @Test
    fun `unexpected scan exception is not turned into an error`() {
        val thrown =
            assertThrows(UnsupportedOperationException::class.java) {
                runTest {
                    summaries.emit(FIRST)
                    scanDevice.failure = UnsupportedOperationException("defeito")
                    val viewModel = collected()
                    scanDevice.finishCurrentScan()
                    runCurrent()

                    assertFalse(viewModel.uiState.value is HomeUiState.Error)
                }
            }

        assertEquals("defeito", thrown.message)
    }

    @Test
    fun `level and counts come from the saved summary`() =
        runTest {
            summaries.emit(
                ScanSummary(Instant.parse("2026-12-07T13:32:00Z"), greenCount = 3, yellowCount = 2, redCount = 1),
            )
            val viewModel = collected()

            val expected =
                HomeSummary(RiskLevel.RED, redCount = 1, yellowCount = 2, greenCount = 3, LastScanLabel.Today("10:32"))
            assertEquals(HomeUiState.Content(expected, isScanning = true), viewModel.uiState.value)
        }

    @Test
    fun `last scan label uses the injected clock and zone`() =
        runTest {
            summaries.emit(EARLY_UTC)
            val viewModel = collected()

            assertEquals(LastScanLabel.Yesterday("22:30"), lastScan(viewModel))
        }

    @Test
    fun `zone change applies on the next state`() =
        runTest {
            summaries.emit(EARLY_UTC)
            val viewModel = collected()
            assertEquals(LastScanLabel.Yesterday("22:30"), lastScan(viewModel))

            zone = ZoneOffset.UTC
            scanDevice.finishCurrentScan()
            runCurrent()

            assertEquals(LastScanLabel.Today("01:30"), lastScan(viewModel))
        }

    private fun viewModel(device: FakeScanDevice = scanDevice) = HomeViewModel(device, summaries, CLOCK) { zone }

    private fun TestScope.collected(device: FakeScanDevice = scanDevice): HomeViewModel {
        val viewModel = viewModel(device)
        collect(viewModel)
        runCurrent()
        return viewModel
    }

    /** Mantém o `WhileSubscribed` ativo, como a tela aberta. */
    private fun TestScope.collect(viewModel: HomeViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    private fun lastScan(viewModel: HomeViewModel) = (viewModel.uiState.value as HomeUiState.Content).summary.lastScan

    private class FakeScanDevice : ScanDevice {
        val triggers = mutableListOf<ScanTrigger>()
        var failure: Throwable? = null
        var onFinish: () -> Unit = {}
        private var gate = CompletableDeferred<Unit>()

        fun finishCurrentScan() {
            val current = gate
            gate = CompletableDeferred()
            current.complete(Unit)
        }

        override suspend fun invoke(trigger: ScanTrigger): ScanReport {
            triggers += trigger
            gate.await()
            failure?.let { throw it }
            onFinish()
            return ScanReport(trigger, NOW, NOW, emptyList())
        }
    }

    /** Como o Room: a linha atual vale para cada assinatura nova, e uma assinatura que falhou termina. */
    private class FakeSummaries : ScanSummaryRepository {
        private val latest = MutableStateFlow<Result<ScanSummary?>?>(null)

        fun emit(summary: ScanSummary?) {
            latest.value = Result.success(summary)
        }

        fun fail(error: Throwable) {
            latest.value = Result.failure(error)
        }

        override fun observeLatest(): Flow<ScanSummary?> =
            flow {
                latest.filterNotNull().collect { emit(it.getOrThrow()) }
            }
    }

    private companion object {
        val NOW: Instant = Instant.parse("2026-12-07T15:00:00Z")
        val CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)

        val FIRST = ScanSummary(Instant.parse("2026-12-07T11:10:00Z"), greenCount = 5, yellowCount = 0, redCount = 0)
        val FIRST_HOME =
            HomeSummary(RiskLevel.GREEN, redCount = 0, yellowCount = 0, greenCount = 5, LastScanLabel.Today("08:10"))

        val SECOND = ScanSummary(Instant.parse("2026-12-07T14:59:00Z"), greenCount = 4, yellowCount = 1, redCount = 0)
        val SECOND_HOME =
            HomeSummary(RiskLevel.YELLOW, redCount = 0, yellowCount = 1, greenCount = 4, LastScanLabel.Today("11:59"))

        val EARLY_UTC =
            ScanSummary(Instant.parse("2026-12-07T01:30:00Z"), greenCount = 1, yellowCount = 0, redCount = 0)
    }
}
