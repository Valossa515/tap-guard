package io.github.valossa515.tapguard.ui.appdetail

import android.database.sqlite.SQLiteException
import dagger.assisted.AssistedInject
import io.github.valossa515.tapguard.core.data.repository.ScanResultRepository
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.core.domain.signal.Signal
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
import org.junit.Before
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class AppDetailViewModelTest {
    private val results = FakeResults()
    private val installed = FakeInstalled()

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
            assertEquals(AppDetailUiState.Loading, collected().uiState.value)
        }

    @Test
    fun `no saved scan is not in last scan`() =
        runTest {
            results.emit(null)

            assertEquals(AppDetailUiState.NotInLastScan, collected().uiState.value)
        }

    @Test
    fun `package in the alerts is content`() =
        runTest {
            results.emit(ScanResult(listOf(TARGET_RED, OTHER_RED)))

            assertEquals(AppDetailUiState.Content(TARGET_RED), collected().uiState.value)
        }

    @Test
    fun `package in the greens is content`() =
        runTest {
            results.emit(ScanResult(listOf(TARGET_GREEN, OTHER_RED)))

            assertEquals(AppDetailUiState.Content(TARGET_GREEN), collected().uiState.value)
        }

    @Test
    fun `scan without the package is not in last scan`() =
        runTest {
            results.emit(ScanResult(listOf(OTHER_RED)))

            assertEquals(AppDetailUiState.NotInLastScan, collected().uiState.value)
        }

    @Test
    fun `new emission updates the content`() =
        runTest {
            results.emit(ScanResult(listOf(TARGET_RED)))
            val viewModel = collected()

            results.emit(ScanResult(listOf(TARGET_YELLOW)))
            runCurrent()

            assertEquals(AppDetailUiState.Content(TARGET_YELLOW), viewModel.uiState.value)
            assertEquals(1, results.subscriptions)
        }

    @Test
    fun `injected constructor has no scan device`() {
        val injected =
            AppDetailViewModel::class.java.constructors.filter { it.isAnnotationPresent(AssistedInject::class.java) }

        assertEquals("um construtor com @AssistedInject", 1, injected.size)
        assertEquals(
            "a T4 só lê: nenhuma varredura no construtor",
            listOf(
                String::class.java,
                ScanResultRepository::class.java,
                InstalledPackageChecker::class.java,
                AppIconLoader::class.java,
            ),
            injected.single().parameterTypes.toList(),
        )
    }

    @Test
    fun `nothing is checked before the screen resumes and each resume checks once`() =
        runTest {
            installed.answer = false
            results.emit(ScanResult(listOf(TARGET_RED)))
            val viewModel = collected()

            assertEquals(emptyList<String>(), installed.checks)
            assertEquals(
                "ainda não conferido mostra a varredura",
                AppDetailUiState.Content(TARGET_RED),
                viewModel.uiState.value,
            )

            viewModel.onScreenResumed()
            runCurrent()
            assertEquals(listOf(TARGET), installed.checks)

            viewModel.onScreenResumed()
            runCurrent()
            assertEquals(listOf(TARGET, TARGET), installed.checks)
        }

    @Test
    fun `not installed is uninstalled over content and over not in last scan`() =
        runTest {
            installed.answer = false
            results.emit(ScanResult(listOf(TARGET_RED)))
            val viewModel = collected()

            viewModel.onScreenResumed()
            runCurrent()
            assertEquals(AppDetailUiState.Uninstalled, viewModel.uiState.value)

            results.emit(ScanResult(listOf(OTHER_RED)))
            runCurrent()
            assertEquals(AppDetailUiState.Uninstalled, viewModel.uiState.value)
        }

    @Test
    fun `reinstalled returns to content`() =
        runTest {
            installed.answer = false
            results.emit(ScanResult(listOf(TARGET_RED)))
            val viewModel = collected()
            viewModel.onScreenResumed()
            runCurrent()
            assertEquals(AppDetailUiState.Uninstalled, viewModel.uiState.value)

            installed.answer = true
            viewModel.onScreenResumed()
            runCurrent()

            assertEquals(AppDetailUiState.Content(TARGET_RED), viewModel.uiState.value)
        }

    @Test
    fun `each expected failure type is an error and retry returns to the content`() =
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

                assertEquals("$failure", AppDetailUiState.Error, collected().uiState.value)
            }

            val subscriptionsBefore = results.subscriptions
            val viewModel = collected()
            results.emit(ScanResult(listOf(TARGET_RED)))
            runCurrent()
            assertEquals("a leitura que falhou terminou", AppDetailUiState.Error, viewModel.uiState.value)

            viewModel.onRetryClick()
            runCurrent()

            assertEquals(AppDetailUiState.Content(TARGET_RED), viewModel.uiState.value)
            assertEquals(2, results.subscriptions - subscriptionsBefore)
        }

    @Test
    fun `error stays over uninstalled`() =
        runTest {
            installed.answer = false
            results.fail(SQLiteException("disco"))
            val viewModel = collected()

            viewModel.onScreenResumed()
            runCurrent()

            assertEquals(listOf(TARGET), installed.checks)
            assertEquals(AppDetailUiState.Error, viewModel.uiState.value)
        }

    @Test
    fun `cancellation never becomes an error`() =
        runTest {
            results.fail(CancellationException("cancelada"))

            assertEquals(AppDetailUiState.Loading, collected().uiState.value)
        }

    @Test
    fun `unexpected exception is not turned into an error`() {
        val thrown =
            assertThrows(UnsupportedOperationException::class.java) {
                runTest {
                    results.fail(UnsupportedOperationException("defeito"))
                    val viewModel = collected()

                    assertFalse(viewModel.uiState.value is AppDetailUiState.Error)
                }
            }

        assertEquals("defeito", thrown.message)
    }

    private fun TestScope.collected(): AppDetailViewModel {
        val viewModel = AppDetailViewModel(TARGET, results, installed) { _, _ -> null }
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

    /** A resposta de "instalado" trocável, com um registro por conferência. */
    private class FakeInstalled : InstalledPackageChecker {
        var answer = true
        val checks = mutableListOf<String>()

        override suspend fun isInstalled(packageName: String): Boolean {
            checks += packageName
            return answer
        }
    }

    private companion object {
        const val TARGET = "com.example.target"
        val TARGET_RED =
            ResultApp(
                TARGET,
                "Cartão Fácil",
                aRiskResult(score = 70, level = RiskLevel.RED, signals = setOf(Signal.NFC_PERMISSION)),
            )
        val TARGET_YELLOW = ResultApp(TARGET, "Cartão Fácil", aRiskResult(score = 40, level = RiskLevel.YELLOW))
        val TARGET_GREEN = ResultApp(TARGET, "Banco", aRiskResult(score = 0, level = RiskLevel.GREEN))
        val OTHER_RED = ResultApp("com.example.other", "Agenda", aRiskResult(score = 90, level = RiskLevel.RED))
    }
}
