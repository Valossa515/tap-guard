package io.github.valossa515.tapguard.di

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.valossa515.tapguard.core.detection.signal.BankLookalikeCollector
import io.github.valossa515.tapguard.core.detection.signal.InstallSourceCollector
import io.github.valossa515.tapguard.core.detection.signal.KnownBankApp
import io.github.valossa515.tapguard.core.detection.signal.KnownCloneApps
import io.github.valossa515.tapguard.core.domain.anInstalledApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.core.domain.signal.SignalCollector
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/**
 * Banco fictício do build de debug (SPEC-021): a lista e os coletores S9 e S1 do grafo do Hilt. Só roda
 * no debug; o release tem um `TestBanks` vazio, e o passo "Banco de teste só no APK de debug" do CI
 * confere o APK de release.
 *
 * O rótulo e o pacote da isca `lookalike` estão escritos à mão aqui e no `LookalikeManifestTest` do
 * `decoy-app` (`decoy-app/src/testLookalike/.../decoy/LookalikeManifestTest.kt`), porque o `app` não
 * depende do `decoy-app`: mudar um exige mudar o outro. A SPEC-022 confere os dois de ponta a ponta.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class TestBanksTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var collectors: @JvmSuppressWildcards List<SignalCollector>

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun `test banks are exactly the hand-written fictitious bank`() {
        val expected = setOf(KnownBankApp("Tap Guard Teste", "io.github.valossa515.tapguard.testbank"))

        assertEquals(expected, TestBanks.apps)
    }

    @Test
    fun `graph s9 flags the lookalike decoy`() =
        runTest {
            val s9 = collectors.filterIsInstance<BankLookalikeCollector>().single()
            val decoy = anInstalledApp(packageName = DECOY_PACKAGE, label = DECOY_LABEL)

            assertEquals(setOf(Signal.BANK_LOOKALIKE), s9.collect(decoy))
        }

    @Test
    fun `graph s9 does not flag the fictitious bank package`() =
        runTest {
            val s9 = collectors.filterIsInstance<BankLookalikeCollector>().single()
            val bank = anInstalledApp(packageName = FICTITIOUS_BANK_PACKAGE, label = DECOY_LABEL)

            assertEquals(emptySet<Signal>(), s9.collect(bank))
        }

    @Test
    fun `graph s1 does not exempt the fictitious bank package installed by a clone app`() =
        runTest {
            // A exceção de clonagem (SPEC-019) é só para bancos reais: o S1 não recebe o TestBanks.
            val s1 = collectors.filterIsInstance<InstallSourceCollector>().single()
            KnownCloneApps.packageNames.forEach { cloner ->
                val copied = anInstalledApp(packageName = FICTITIOUS_BANK_PACKAGE, installerPackageName = cloner)

                assertEquals(cloner, setOf(Signal.UNTRUSTED_INSTALL_SOURCE), s1.collect(copied))
            }
        }

    private companion object {
        const val DECOY_PACKAGE = "io.github.valossa515.tapguard.decoy.lookalike"
        const val DECOY_LABEL = "Banco Tap Guard Teste"
        const val FICTITIOUS_BANK_PACKAGE = "io.github.valossa515.tapguard.testbank"
    }
}
