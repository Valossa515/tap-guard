package io.github.valossa515.tapguard.decoy

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Variante `lookalike`: só a permissão de NFC e um nome parecido com o do banco fictício "Tap Guard
 * Teste", que só o build de debug do Tap Guard conhece (SPEC-021). Instalada por adb, dá S1, S2 e S9
 * no debug (vermelha) e S1 e S2 no release (amarela); o S3 não pode aparecer.
 *
 * O rótulo e o pacote estão escritos à mão aqui e no `TestBanksTest` do `app`
 * (`app/src/testDebug/.../di/TestBanksTest.kt`), porque o `app` não depende do `decoy-app`: mudar um
 * exige mudar o outro. A SPEC-022 confere os dois de ponta a ponta.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LookalikeManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `application id is decoy lookalike`() {
        assertEquals("io.github.valossa515.tapguard.decoy.lookalike", context.packageName)
    }

    @Test
    fun `label is banco tap guard teste`() {
        assertEquals(
            "Banco Tap Guard Teste",
            context.applicationInfo.loadLabel(context.packageManager).toString(),
        )
    }

    @Test
    fun `requested permissions are exactly nfc`() {
        val requested =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                ?.toSet()
                .orEmpty()

        assertEquals(setOf("android.permission.NFC"), requested)
    }

    @Test
    fun `declares no service`() {
        val flags = PackageManager.GET_SERVICES or PackageManager.MATCH_DISABLED_COMPONENTS
        val services = context.packageManager.getPackageInfo(context.packageName, flags).services

        assertEquals(emptyList<String>(), services.orEmpty().map { it.name })
    }

    @Test
    fun `hce query of adr 018 finds nothing in the package`() {
        // A mesma consulta do inventário (ADR-018); na variante hce ela acha o serviço da isca.
        val found =
            context.packageManager
                .queryIntentServices(
                    Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE"),
                    PackageManager.MATCH_DISABLED_COMPONENTS,
                ).filter { it.serviceInfo.packageName == context.packageName }

        assertEquals(emptyList<String>(), found.map { it.serviceInfo.name })
    }

    @Test
    fun `exported components are only the activity`() {
        val flags =
            PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
                PackageManager.MATCH_DISABLED_COMPONENTS
        val info = context.packageManager.getPackageInfo(context.packageName, flags)
        val components =
            info.activities.orEmpty().toList() + info.services.orEmpty() +
                info.receivers.orEmpty() + info.providers.orEmpty()

        val exported = components.filter { it.exported }.map { it.name }.toSet()

        assertEquals(setOf(DecoyActivity::class.java.name), exported)
    }
}
