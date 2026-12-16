package io.github.valossa515.tapguard.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.valossa515.tapguard.ui.appdetail.InstalledPackageChecker
import io.github.valossa515.tapguard.ui.appdetail.PackageManagerInstalledPackageChecker

/** Liga o [InstalledPackageChecker] da T4 ao [PackageManagerInstalledPackageChecker], sem escopo (SPEC-032). */
@Module
@InstallIn(SingletonComponent::class)
abstract class InstalledPackageModule {
    @Binds
    abstract fun bindInstalledPackageChecker(impl: PackageManagerInstalledPackageChecker): InstalledPackageChecker
}
