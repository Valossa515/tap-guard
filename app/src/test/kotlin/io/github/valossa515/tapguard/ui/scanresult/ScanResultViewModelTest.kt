package io.github.valossa515.tapguard.ui.scanresult

import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.graphics.Bitmap.Config.ARGB_8888
import androidx.compose.ui.graphics.asImageBitmap
import io.github.valossa515.tapguard.core.data.repository.ScanResultRepository
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScanResultViewModelTest {
    private val results = FakeResults()
    private val iconReads = mutableListOf<String>()
    private val iconLoader =
        AppIconLoader { packageName, sizePx ->
            iconReads += packageName
            Bitmap.createBitmap(sizePx, sizePx, ARGB_8888).asImageBitmap()
        }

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
            assertEquals(ScanResultUiState.Loading, collected().uiState.value)
        }

    @Test
    fun `no saved scan is empty`() =
        runTest {
            results.emit(null)

            assertEquals(ScanResultUiState.Empty, collected().uiState.value)
        }

    @Test
    fun `result is content with the domain result`() =
        runTest {
            results.emit(ScanResult(listOf(GREEN_APP, YELLOW_APP, RED_APP)))

            val content = collected().uiState.value as ScanResultUiState.Content

            assertEquals(listOf(RED_APP, YELLOW_APP), content.result.alerts)
            assertEquals(listOf(GREEN_APP), content.result.greens)
        }

    @Test
    fun `only greens is content without alerts`() =
        runTest {
            results.emit(ScanResult(listOf(ZOOM, GREEN_APP)))

            val content = collected().uiState.value as ScanResultUiState.Content

            assertEquals(emptyList<ResultApp>(), content.result.alerts)
            assertEquals(listOf(GREEN_APP, ZOOM), content.result.greens)
        }

    @Test
    fun `new emission updates the content`() =
        runTest {
            results.emit(ScanResult(listOf(GREEN_APP)))
            val viewModel = collected()

            results.emit(ScanResult(listOf(GREEN_APP, RED_APP)))
            runCurrent()

            assertEquals(ScanResultUiState.Content(ScanResult(listOf(GREEN_APP, RED_APP))), viewModel.uiState.value)
            assertEquals(1, results.subscriptions)
        }

    @Test
    fun `each expected failure type is an error`() =
        runTest {
            val failures =
                listOf(
                    SecurityException("sem permissão"),
                    SQLiteException("disco"),
                    IllegalStateException("estado"),
                    IllegalArgumentException("linha incoerente"),
                )
            failures.forEach { failure ->
                results.fail(failure)

                assertEquals("$failure", ScanResultUiState.Error, collected().uiState.value)
            }
        }

    @Test
    fun `retry reads again and returns to the content`() =
        runTest {
            results.fail(SQLiteException("disco"))
            val viewModel = collected()
            assertEquals(ScanResultUiState.Error, viewModel.uiState.value)

            results.emit(ScanResult(listOf(RED_APP)))
            runCurrent()
            assertEquals("a leitura que falhou terminou", ScanResultUiState.Error, viewModel.uiState.value)

            viewModel.onRetryClick()
            runCurrent()

            assertEquals(ScanResultUiState.Content(ScanResult(listOf(RED_APP))), viewModel.uiState.value)
            assertEquals(2, results.subscriptions)
        }

    @Test
    fun `cancellation never becomes an error`() =
        runTest {
            results.fail(CancellationException("cancelada"))

            assertEquals(ScanResultUiState.Loading, collected().uiState.value)
        }

    @Test
    fun `unexpected exception is not turned into an error`() {
        val thrown =
            assertThrows(UnsupportedOperationException::class.java) {
                runTest {
                    results.fail(UnsupportedOperationException("defeito"))
                    val viewModel = collected()

                    assertFalse(viewModel.uiState.value is ScanResultUiState.Error)
                }
            }

        assertEquals("defeito", thrown.message)
    }

    @Test
    fun `injected constructor takes only the result port and the icon loader`() {
        val injected =
            ScanResultViewModel::class.java.constructors.filter { it.isAnnotationPresent(Inject::class.java) }

        assertEquals("um construtor com @Inject", 1, injected.size)
        assertEquals(
            "a T3 só lê: nenhuma varredura no construtor",
            listOf(ScanResultRepository::class.java, AppIconLoader::class.java),
            injected.single().parameterTypes.toList(),
        )
    }

    @Test
    fun `icon cache lives with each view model`() =
        runTest {
            val first = ScanResultViewModel(results, iconLoader)
            first.icons.load(BANK, 48)
            first.icons.load(BANK, 48)
            assertEquals("o mesmo ícone não é lido duas vezes", listOf(BANK), iconReads)

            val second = ScanResultViewModel(results, iconLoader)
            second.icons.load(BANK, 48)

            assertEquals("o segundo ViewModel tem o próprio cache", listOf(BANK, BANK), iconReads)
            assertTrue(first.icons !== second.icons)
        }

    private fun TestScope.collected(): ScanResultViewModel {
        val viewModel = ScanResultViewModel(results, iconLoader)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    /** Como o Room: a linha atual vale para cada assinatura nova, e uma assinatura que falhou termina. */
    private class FakeResults : ScanResultRepository {
        private val latest = MutableStateFlow<Result<ScanResult?>?>(null)
        var subscriptions = 0
            private set

        fun emit(result: ScanResult?) {
            latest.value = Result.success(result)
        }

        fun fail(error: Throwable) {
            latest.value = Result.failure(error)
        }

        override fun observeLatestResult(): Flow<ScanResult?> =
            flow {
                subscriptions++
                latest.filterNotNull().collect { emit(it.getOrThrow()) }
            }
    }

    private companion object {
        const val BANK = "com.example.bank"
        val RED_APP = ResultApp("com.example.red", "Cartão Fácil", aRiskResult(score = 80, level = RiskLevel.RED))
        val YELLOW_APP = ResultApp("com.example.yellow", "Agenda", aRiskResult(score = 40, level = RiskLevel.YELLOW))
        val GREEN_APP = ResultApp("com.example.green", "Banco", aRiskResult(score = 0, level = RiskLevel.GREEN))
        val ZOOM = ResultApp("com.example.zoom", "Zoom", aRiskResult(score = 10, level = RiskLevel.GREEN))
    }
}
