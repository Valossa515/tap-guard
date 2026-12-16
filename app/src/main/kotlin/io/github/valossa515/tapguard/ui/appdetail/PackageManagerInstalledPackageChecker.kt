package io.github.valossa515.tapguard.ui.appdetail

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.valossa515.tapguard.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * [InstalledPackageChecker] sobre o [PackageManager], com a leitura no [ioDispatcher], fora da thread
 * principal (ADR-028).
 *
 * Lê [PackageManager.getApplicationEnabledSetting], que lança [IllegalArgumentException] quando o
 * pacote não existe: só essa exceção vira "não instalado", e qualquer outra sobe, como no
 * `PackageManagerAppIconLoader`. O `getPackageInfo(String, Int)` está obsoleto desde a API 33, e o
 * `@Suppress("DEPRECATION")` só é permitido no `PackageManagerVersionCompat` do `core-detection`.
 *
 * A `android.permission.QUERY_ALL_PACKAGES` do app dá a visibilidade dos pacotes a partir da API 30.
 */
class PackageManagerInstalledPackageChecker
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : InstalledPackageChecker {
        private val packageManager: PackageManager = context.packageManager

        override suspend fun isInstalled(packageName: String): Boolean =
            withContext(ioDispatcher) {
                try {
                    packageManager.getApplicationEnabledSetting(packageName)
                    true
                } catch (expected: IllegalArgumentException) {
                    false
                }
            }
    }
