package io.github.valossa515.tapguard.scan

import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.core.detection.signal.BankLookalikeCollector
import io.github.valossa515.tapguard.core.detection.signal.KnownBanks
import io.github.valossa515.tapguard.core.detection.signal.KnownWallets
import io.github.valossa515.tapguard.core.detection.signal.TrustedStores
import io.github.valossa515.tapguard.core.domain.inventory.InstalledApp
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.core.domain.signal.SignalCollector
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import javax.inject.Inject

/**
 * Testes só de aparelho (SPEC-022: C-20, C-21 e C-23), com os apps reais do aparelho. O script
 * `.github/scripts/ponta-a-ponta.sh` os deixa fora sem o argumento `testes`, e por isso não rodam no CI.
 *
 * Privacidade (BR-007): o log registra só contagens e tempos. Uma falha diz só o que precisa ser
 * corrigido: a marca e o rótulo real de um banco que não casa, ou o pacote da lista pública que saiu do
 * verde, com o instalador, os sinais e o nível. Nunca a lista dos apps do aparelho.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DeviceScanTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var scanDevice: ScanDevice

    @Inject
    lateinit var collectors: @JvmSuppressWildcards List<SignalCollector>

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun storeBanksAndWalletsAreGreenOnTheDevice() =
        runTest {
            val storeApps =
                scanDevice(ScanTrigger.MANUAL).apps.filter {
                    it.app.packageName in BANKS_AND_WALLETS && it.app.installerPackageName in TrustedStores.packageNames
                }
            assumeTrue("Nenhum banco ou carteira da lista instalado por loja confiável", storeApps.isNotEmpty())

            val notGreen = storeApps.filter { it.risk.level != RiskLevel.GREEN }
            Log.i(TAG, "C-21: ${storeApps.size - notGreen.size} de ${storeApps.size} bancos e carteiras da loja verdes")
            assertEquals(
                "Bancos e carteiras da loja fora do verde",
                emptyList<String>(),
                notGreen.map {
                    "${it.app.packageName} (instalador ${it.app.installerPackageName}, " +
                        "sinais ${it.risk.signals.sortedBy { signal -> signal.bit }}, nível ${it.risk.level})"
                },
            )
        }

    @Test
    fun imitatorWithEachRealBankLabelGetsS9() =
        runTest {
            val lookalike = collectors.filterIsInstance<BankLookalikeCollector>().single()
            val banks = scanDevice(ScanTrigger.MANUAL).apps.map { it.app }.filter { it.packageName in BANKS }
            assumeTrue("Nenhum banco da KnownBanks instalado", banks.isNotEmpty())

            val divergent = banks.filter { Signal.BANK_LOOKALIKE !in lookalike.collect(imitatorOf(it)) }
            Log.i(TAG, "C-20: ${banks.size - divergent.size} de ${banks.size} rótulos reais de bancos casam")
            assertEquals(
                "Rótulos reais que não dariam S9 a um imitador",
                emptyList<String>(),
                divergent.map { "marca ${brandOf(it.packageName)}, rótulo real \"${it.label}\"" },
            )
        }

    @Test
    fun firstScanOnTheDeviceTakesAtMostFiveSeconds() =
        runTest {
            val start = SystemClock.elapsedRealtime()
            val report = scanDevice(ScanTrigger.MANUAL)
            val elapsed = SystemClock.elapsedRealtime() - start

            val apps = report.apps.size
            Log.i(
                TAG,
                "C-23: API ${Build.VERSION.SDK_INT}, $apps apps em $elapsed ms " +
                    "(${"%.1f".format(elapsed.toDouble() / maxOf(1, apps))} ms por app)",
            )
            assertTrue("Varredura de $apps apps em $elapsed ms; máximo $MAX_SCAN_MILLIS ms", elapsed <= MAX_SCAN_MILLIS)
        }

    /** Um app de fora da lista, com pacote fictício e o rótulo real do banco: o que um golpe copiaria. */
    private fun imitatorOf(bank: InstalledApp): InstalledApp =
        InstalledApp(
            packageName = IMITATOR_PACKAGE,
            label = bank.label,
            versionCode = 1,
            installerPackageName = null,
            firstInstallTime = Instant.EPOCH,
            lastUpdateTime = Instant.EPOCH,
            requestedPermissions = emptySet(),
            services = emptySet(),
            cardEmulationServices = emptySet(),
            enabledAccessibilityServices = emptySet(),
            defaultPaymentServices = emptySet(),
        )

    private fun brandOf(packageName: String): String =
        KnownBanks.apps.filter { it.packageName == packageName }.joinToString(" / ") { it.displayName }

    private companion object {
        const val IMITATOR_PACKAGE = "io.github.valossa515.tapguard.imitator"

        /** RNF-03: a primeira varredura em até 5 s. */
        const val MAX_SCAN_MILLIS = 5_000L

        val BANKS: Set<String> = KnownBanks.apps.map { it.packageName }.toSet()
        val BANKS_AND_WALLETS: Set<String> = BANKS + KnownWallets.packageNames
    }
}
