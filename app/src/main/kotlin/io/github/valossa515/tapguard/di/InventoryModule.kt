package io.github.valossa515.tapguard.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.valossa515.tapguard.core.detection.inventory.PackageManagerAppInventory
import io.github.valossa515.tapguard.core.domain.inventory.AppInventory
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Fornece o inventário de apps. Fica num módulo separado para o teste ponta a ponta trocá-lo por um
 * inventário falso (`@UninstallModules`) e manter o resto do grafo real.
 */
@Module
@InstallIn(SingletonComponent::class)
object InventoryModule {
    @Provides
    fun provideAppInventory(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): AppInventory = PackageManagerAppInventory(context, ioDispatcher)
}
