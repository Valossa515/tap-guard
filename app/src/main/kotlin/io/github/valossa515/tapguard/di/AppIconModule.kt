package io.github.valossa515.tapguard.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.components.PackageManagerAppIconLoader

/**
 * Liga o [AppIconLoader] ao [PackageManagerAppIconLoader]. Sem escopo e sem cache: o cache em bytes
 * fica no ViewModel da T3, que embrulha este carregador e morre com a tela (SPEC-031).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AppIconModule {
    @Binds
    abstract fun bindAppIconLoader(impl: PackageManagerAppIconLoader): AppIconLoader
}
