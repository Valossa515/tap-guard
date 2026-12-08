package io.github.valossa515.tapguard.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.ZoneId

/**
 * Um só relógio para o coletor do S6 e para o início e o fim da varredura, e o fuso do aparelho para
 * a data da última verificação (SPEC-030).
 */
@Module
@InstallIn(SingletonComponent::class)
object ClockModule {
    @Provides
    fun provideClock(): Clock = Clock.systemUTC()

    /**
     * Sem escopo: o `HomeViewModel` lê por `Provider` a cada estado, então a data passa a usar o fuso
     * novo na mudança de estado seguinte a uma troca de fuso com o app aberto.
     */
    @Provides
    fun provideZoneId(): ZoneId = ZoneId.systemDefault()
}
