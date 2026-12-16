package io.github.valossa515.tapguard.ui.appdetail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.widget.Toast
import io.github.valossa515.tapguard.R

/**
 * O diálogo de desinstalar do sistema para [packageName] (RF-107, ADR-028). O app nunca desinstala
 * sozinho: quem confirma é o usuário. Desde o targetSdk 28, o sistema só abre o diálogo para quem
 * declara `android.permission.REQUEST_DELETE_PACKAGES`; sem ela, recusa em silêncio. O
 * `ACTION_UNINSTALL_PACKAGE` fica fora: está obsoleto desde a API 29.
 */
internal fun uninstallIntent(packageName: String) = packageIntent(Intent.ACTION_DELETE, packageName)

/** A tela de informações de [packageName] nas configurações do sistema (RF-107). */
internal fun appInfoIntent(packageName: String) = packageIntent(ACTION_APPLICATION_DETAILS_SETTINGS, packageName)

/**
 * Abre uma tela do sistema. Num celular sem essa tela, mostra "Não foi possível abrir essa tela neste
 * celular." num aviso curto, sem fechar o app (SPEC-032). Recebe o contexto da atividade (o
 * `LocalContext` da T4): o intent sai sem `FLAG_ACTIVITY_NEW_TASK`.
 */
internal fun Context.startSystemScreen(intent: Intent) {
    try {
        startActivity(intent)
    } catch (expected: ActivityNotFoundException) {
        Toast.makeText(this, R.string.system_screen_unavailable, Toast.LENGTH_SHORT).show()
    }
}

private fun packageIntent(
    action: String,
    packageName: String,
): Intent = Intent(action, Uri.fromParts(PACKAGE_SCHEME, packageName, null))

private const val PACKAGE_SCHEME = "package"
