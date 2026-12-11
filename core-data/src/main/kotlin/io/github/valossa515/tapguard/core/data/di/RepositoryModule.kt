package io.github.valossa515.tapguard.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.valossa515.tapguard.core.data.repository.RoomScanRepository
import io.github.valossa515.tapguard.core.data.repository.RoomTrustedAppRepository
import io.github.valossa515.tapguard.core.data.repository.ScanResultRepository
import io.github.valossa515.tapguard.core.data.repository.ScanSummaryRepository
import io.github.valossa515.tapguard.core.domain.risk.TrustedAppRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanRepository

/**
 * Liga as portas do `core-domain` e as duas leituras da última varredura (portas do próprio
 * `core-data`: o resumo da T2 e os apps da T3) às implementações sobre o Room.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindScanRepository(impl: RoomScanRepository): ScanRepository

    @Binds
    abstract fun bindScanSummaryRepository(impl: RoomScanRepository): ScanSummaryRepository

    @Binds
    abstract fun bindScanResultRepository(impl: RoomScanRepository): ScanResultRepository

    @Binds
    abstract fun bindTrustedAppRepository(impl: RoomTrustedAppRepository): TrustedAppRepository
}
