package io.github.valossa515.tapguard.di

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.valossa515.tapguard.core.detection.inventory.PackageManagerAppInventory
import io.github.valossa515.tapguard.core.detection.scan.DefaultScanDevice
import io.github.valossa515.tapguard.core.detection.signal.BankLookalikeCollector
import io.github.valossa515.tapguard.core.detection.signal.CardEmulationServiceCollector
import io.github.valossa515.tapguard.core.detection.signal.DefaultPaymentAppCollector
import io.github.valossa515.tapguard.core.detection.signal.EnabledAccessibilityServiceCollector
import io.github.valossa515.tapguard.core.detection.signal.InstallSourceCollector
import io.github.valossa515.tapguard.core.detection.signal.KnownBanks
import io.github.valossa515.tapguard.core.detection.signal.KnownCloneApps
import io.github.valossa515.tapguard.core.detection.signal.KnownWallets
import io.github.valossa515.tapguard.core.detection.signal.NfcPermissionCollector
import io.github.valossa515.tapguard.core.detection.signal.OverlayPermissionCollector
import io.github.valossa515.tapguard.core.detection.signal.RecentInstallOrUpdateCollector
import io.github.valossa515.tapguard.core.detection.signal.SmsPermissionCollector
import io.github.valossa515.tapguard.core.domain.anInstalledApp
import io.github.valossa515.tapguard.core.domain.inventory.AppInventory
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.core.domain.signal.SignalCollector
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class DetectionModuleTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var scanDevice: ScanDevice

    @Inject
    lateinit var inventory: AppInventory

    @Inject
    lateinit var collectors: @JvmSuppressWildcards List<SignalCollector>

    @Inject
    lateinit var clock: Clock

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    @DefaultDispatcher
    lateinit var defaultDispatcher: CoroutineDispatcher

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun `graph injects the scan device inventory clock and both dispatchers`() {
        assertTrue(scanDevice is DefaultScanDevice)
        assertTrue(inventory is PackageManagerAppInventory)
        assertEquals(Clock.systemUTC(), clock)
        assertSame(Dispatchers.IO, ioDispatcher)
        assertSame(Dispatchers.Default, defaultDispatcher)
    }

    @Test
    fun `list has one collector of each of the nine classes`() {
        val expected =
            setOf(
                InstallSourceCollector::class,
                NfcPermissionCollector::class,
                CardEmulationServiceCollector::class,
                EnabledAccessibilityServiceCollector::class,
                OverlayPermissionCollector::class,
                RecentInstallOrUpdateCollector::class,
                DefaultPaymentAppCollector::class,
                SmsPermissionCollector::class,
                BankLookalikeCollector::class,
            )
        assertEquals(expected, collectors.map { it::class }.toSet())
        assertEquals(9, collectors.size)
    }

    @Test
    fun `install source sets are not swapped`() =
        runTest {
            val s1 = collectors.filterIsInstance<InstallSourceCollector>().single()
            KnownCloneApps.packageNames.forEach { cloner ->
                KnownBanks.apps.forEach { bank ->
                    val copied = anInstalledApp(packageName = bank.packageName, installerPackageName = cloner)
                    assertEquals("$bank by $cloner", NO_SIGNAL, s1.collect(copied))
                }
                assertEquals("common app by $cloner", S1, s1.collect(anInstalledApp(installerPackageName = cloner)))
            }
            assertEquals(NO_SIGNAL, s1.collect(anInstalledApp(installerPackageName = "com.android.vending")))
            KnownBanks.apps.forEach { bank ->
                val byShell = anInstalledApp(packageName = bank.packageName, installerPackageName = "com.android.shell")
                assertEquals("$bank by shell", S1, s1.collect(byShell))
            }
        }

    @Test
    fun `default payment uses the known wallets and lookalike uses the known banks`() =
        runTest {
            val s7 = collectors.filterIsInstance<DefaultPaymentAppCollector>().single()
            val s9 = collectors.filterIsInstance<BankLookalikeCollector>().single()
            val payment = setOf("com.example.PaymentService")
            KnownWallets.packageNames.forEach { wallet ->
                val known = anInstalledApp(packageName = wallet, defaultPaymentServices = payment)
                assertEquals(wallet, NO_SIGNAL, s7.collect(known))
            }
            val unknown = anInstalledApp(packageName = "com.golpe.pagamento", defaultPaymentServices = payment)
            assertEquals(setOf(Signal.UNKNOWN_DEFAULT_PAYMENT_APP), s7.collect(unknown))
            val lookalike = anInstalledApp(packageName = "com.golpe.nubank", label = "Nubank")
            assertEquals(setOf(Signal.BANK_LOOKALIKE), s9.collect(lookalike))
        }

    private companion object {
        val NO_SIGNAL: Set<Signal> = emptySet()
        val S1: Set<Signal> = setOf(Signal.UNTRUSTED_INSTALL_SOURCE)
    }
}
