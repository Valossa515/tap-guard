package io.github.valossa515.tapguard.scan

import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import io.github.valossa515.tapguard.core.detection.signal.KnownBanks
import io.github.valossa515.tapguard.core.domain.anInstalledApp
import io.github.valossa515.tapguard.core.domain.inventory.AppInventory
import io.github.valossa515.tapguard.core.domain.inventory.InstalledApp
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.di.InventoryModule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

/**
 * O `ScanDevice` pelo grafo real do Hilt: só o inventário é falso. Coletores, listas, motor, Room (arquivo
 * do Robolectric) e dispatchers são os do app. O custo do `PackageManager` em aparelho fica na SPEC-022.
 */
@HiltAndroidTest
@UninstallModules(InventoryModule::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class ScanDeviceEndToEndTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    private val fakeInventory = FakeAppInventory()

    @BindValue
    @JvmField
    val inventory: AppInventory = fakeInventory

    @Inject
    lateinit var scanDevice: ScanDevice

    @Inject
    lateinit var clock: Clock

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun `three hundred synthetic apps are scanned and saved in under five seconds`() =
        runTest {
            fakeInventory.apps = List(300, ::syntheticApp)

            // Só a primeira chamada entra no tempo, sem aquecimento e sem a subida do Robolectric.
            val start = System.nanoTime()
            val report = scanDevice(ScanTrigger.MANUAL)
            val elapsed = Duration.ofNanos(System.nanoTime() - start)

            assertEquals(300, report.apps.size)
            assertTrue("scan took $elapsed", elapsed <= Duration.ofSeconds(5))
        }

    @Test
    fun `app with the nine signals gets all nine with score 100 and red`() =
        runTest {
            val now = clock.instant()
            fakeInventory.apps =
                listOf(
                    anInstalledApp(
                        packageName = "com.golpe.nubank",
                        label = "Nubank",
                        installerPackageName = null,
                        firstInstallTime = now,
                        lastUpdateTime = now,
                        requestedPermissions = setOf(NFC, "android.permission.SYSTEM_ALERT_WINDOW", READ_SMS),
                        cardEmulationServices = setOf("com.golpe.nubank.RelayService"),
                        enabledAccessibilityServices = setOf("com.golpe.nubank.ScreenReader"),
                        defaultPaymentServices = setOf("com.golpe.nubank.RelayService"),
                    ),
                )

            val risk = scanDevice(ScanTrigger.MANUAL).apps.single().risk

            val nine =
                setOf(
                    Signal.UNTRUSTED_INSTALL_SOURCE,
                    Signal.NFC_PERMISSION,
                    Signal.CARD_EMULATION_SERVICE,
                    Signal.ACCESSIBILITY_SERVICE_ENABLED,
                    Signal.OVERLAY_PERMISSION,
                    Signal.RECENTLY_INSTALLED_OR_UPDATED,
                    Signal.UNKNOWN_DEFAULT_PAYMENT_APP,
                    Signal.SMS_PERMISSION,
                    Signal.BANK_LOOKALIKE,
                )
            assertEquals(nine, risk.signals)
            assertEquals(100, risk.score)
            assertEquals(RiskLevel.RED, risk.level)
        }

    /**
     * Pesado de propósito: nenhum rótulo casa com um banco, então todos passam pela comparação de nomes
     * inteira. Um terço sem instalador, metade com NFC e SMS, um quinto com HCE, três padrão de pagamento
     * e seis bancos copiados por clonador. Pacotes distintos: a chave do `app_snapshot` é varredura e pacote.
     */
    private fun syntheticApp(index: Int): InstalledApp {
        val clonedBank = index % 50 == 0
        val hce = if (index % 5 == 0) setOf("com.example.app$index.HceService") else emptySet()
        return anInstalledApp(
            packageName = if (clonedBank) BANK_PACKAGES[index / 50] else "com.example.app$index",
            label = "Meu App Utilitário $index Digital Oficial",
            installerPackageName =
                when {
                    clonedBank -> "com.sec.android.easyMover"
                    index % 3 == 0 -> null
                    else -> "com.android.vending"
                },
            requestedPermissions = if (index % 2 == 0) setOf(NFC, READ_SMS) else emptySet(),
            cardEmulationServices = hce,
            defaultPaymentServices = if (index % 100 == 5) hce else emptySet(),
        )
    }

    private class FakeAppInventory : AppInventory {
        var apps: List<InstalledApp> = emptyList()

        override suspend fun installedApps(): List<InstalledApp> = apps
    }

    private companion object {
        const val NFC = "android.permission.NFC"
        const val READ_SMS = "android.permission.READ_SMS"
        val BANK_PACKAGES: List<String> = KnownBanks.apps.map { it.packageName }.distinct()
    }
}
