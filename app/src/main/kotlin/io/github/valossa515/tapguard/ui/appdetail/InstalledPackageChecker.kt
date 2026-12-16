package io.github.valossa515.tapguard.ui.appdetail

/**
 * Diz se um pacote ainda está instalado (SPEC-032). A T4 confere a cada volta ao primeiro plano,
 * porque o diálogo de desinstalar do sistema não devolve resultado e a varredura não roda sozinha:
 * um app desinstalado continua na última varredura até a próxima.
 */
fun interface InstalledPackageChecker {
    suspend fun isInstalled(packageName: String): Boolean
}
