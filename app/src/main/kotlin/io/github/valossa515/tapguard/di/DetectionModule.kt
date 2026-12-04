package io.github.valossa515.tapguard.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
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
import io.github.valossa515.tapguard.core.detection.signal.TrustedStores
import io.github.valossa515.tapguard.core.domain.inventory.AppInventory
import io.github.valossa515.tapguard.core.domain.risk.TrustedAppRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanRepository
import io.github.valossa515.tapguard.core.domain.signal.SignalCollector
import kotlinx.coroutines.CoroutineDispatcher
import java.time.Clock

/**
 * Monta os nove coletores (S1 a S9) e o caso de uso da varredura (ADR-023). Sem escopo: tudo é
 * barato e sem estado.
 *
 * Os três conjuntos do S1 são montados dentro do provider, com argumentos nomeados, e nunca entram
 * no grafo como `Set<String>`: três ligações do mesmo tipo seriam fáceis de trocar (SPEC-019).
 *
 * O S9 recebe `KnownBanks.apps` mais [TestBanks.apps], que só no build de debug tem o banco fictício da
 * isca `lookalike` (SPEC-021). O S1 continua só com `KnownBanks.apps`: o pacote fictício não existe no
 * aparelho, e a exceção de clonagem é só para bancos reais.
 */
@Module
@InstallIn(SingletonComponent::class)
object DetectionModule {
    @Provides
    fun provideSignalCollectors(clock: Clock): List<SignalCollector> =
        listOf(
            InstallSourceCollector(
                trustedInstallers = TrustedStores.packageNames,
                knownBankPackages = KnownBanks.apps.map { it.packageName }.toSet(),
                knownCloneApps = KnownCloneApps.packageNames,
            ),
            NfcPermissionCollector(),
            CardEmulationServiceCollector(),
            EnabledAccessibilityServiceCollector(),
            OverlayPermissionCollector(),
            RecentInstallOrUpdateCollector(clock),
            DefaultPaymentAppCollector(KnownWallets.packageNames),
            SmsPermissionCollector(),
            BankLookalikeCollector(KnownBanks.apps + TestBanks.apps),
        )

    // Sem o @JvmSuppressWildcards, o Dagger vê List<? extends SignalCollector> e não acha a ligação.
    @Provides
    fun provideScanDevice(
        inventory: AppInventory,
        collectors: @JvmSuppressWildcards List<SignalCollector>,
        trustedApps: TrustedAppRepository,
        scans: ScanRepository,
        clock: Clock,
        @DefaultDispatcher dispatcher: CoroutineDispatcher,
    ): ScanDevice = DefaultScanDevice(inventory, collectors, trustedApps, scans, clock, dispatcher)
}
