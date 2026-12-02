package io.github.valossa515.tapguard.decoy

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.nfc.cardemulation.HostApduService
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Variante `hceDisabled`: o perfil da `hce` com o serviço de HCE desligado no manifesto (SPEC-021;
 * caso 1 do comentário da #17). A consulta do inventário usa `MATCH_DISABLED_COMPONENTS`, então,
 * instalada por adb, ela dá S1, S2 e S3 (vermelha); a SPEC-022 confere isso num aparelho.
 *
 * O nome do serviço fica escrito à mão, sem referência à classe: se a pasta compartilhada
 * `src/hceService` sair desta variante, o teste ainda compila e falha por asserção.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HceDisabledManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `application id is decoy hcedisabled`() {
        assertEquals("io.github.valossa515.tapguard.decoy.hcedisabled", context.packageName)
    }

    @Test
    fun `label is teste tap guard hce off`() {
        assertEquals(
            "Teste Tap Guard HCE Off",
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
    fun `hce query with disabled components finds exactly the disabled service with bind nfc service`() {
        // A mesma consulta do inventário (ADR-018): com o flag, o serviço desligado também volta.
        val found = hceServices(PackageManager.MATCH_DISABLED_COMPONENTS)

        assertEquals(listOf(SERVICE), found.map { it.name })
        assertFalse("serviço de HCE ligado no manifesto", found.single().enabled)
        assertEquals("android.permission.BIND_NFC_SERVICE", found.single().permission)
        assertTrue("serviço de HCE não exportado", found.single().exported)
    }

    @Test
    fun `hce query without disabled components finds nothing in the package`() {
        // Sem o flag, a consulta não acha o serviço desligado: é o que o passo do pagamento padrão
        // enxerga (ADR-021). Na hce, a mesma consulta acha o serviço ligado (controle).
        assertEquals(emptyList<String>(), hceServices(0).map { it.name })
    }

    @Test
    fun `declared service class is in the apk and is a host apdu service`() {
        val serviceClass = runCatching { Class.forName(SERVICE) }.getOrNull()

        assertNotNull("classe $SERVICE fora do APK", serviceClass)
        assertTrue(
            "$SERVICE não é um HostApduService",
            HostApduService::class.java.isAssignableFrom(serviceClass!!),
        )
    }

    @Test
    fun `exported components are the activity and the service`() {
        val flags =
            PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
                PackageManager.MATCH_DISABLED_COMPONENTS
        val info = context.packageManager.getPackageInfo(context.packageName, flags)
        val components =
            info.activities.orEmpty().toList() + info.services.orEmpty() +
                info.receivers.orEmpty() + info.providers.orEmpty()

        val exported = components.filter { it.exported }.map { it.name }.toSet()

        assertEquals(setOf(DecoyActivity::class.java.name, SERVICE), exported)
    }

    @Test
    fun `meta data has one other group with exactly the proprietary aid`() {
        assertEquals(
            listOf(AidGroup(category = "other", aids = listOf("F05441504755415244484345"))),
            aidGroups(context, SERVICE),
        )
    }

    private fun hceServices(flags: Int): List<ServiceInfo> =
        context.packageManager
            .queryIntentServices(Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE"), flags)
            .map { it.serviceInfo }
            .filter { it.packageName == context.packageName }

    private companion object {
        const val SERVICE = "io.github.valossa515.tapguard.decoy.DecoyApduService"
    }
}
