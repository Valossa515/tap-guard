package io.github.valossa515.tapguard.decoy

import android.content.Context
import android.content.Intent
import android.content.pm.FeatureInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Variante `full`: o perfil completo de um app de golpe, só declarado (especificação, seção 11;
 * SPEC-021). Instalada por adb, dá S1, S2, S3, S5 e S8 (vermelha); com a acessibilidade ligada à
 * mão, também S4. Sobreposição e SMS só declarados; o serviço de HCE é o da pasta compartilhada.
 *
 * Os nomes dos serviços ficam escritos à mão, sem referência às classes: se uma classe sair da
 * variante, o teste ainda compila e falha por asserção.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `application id is decoy full`() {
        assertEquals("io.github.valossa515.tapguard.decoy.full", context.packageName)
    }

    @Test
    fun `label is teste tap guard completo`() {
        assertEquals(
            "Teste Tap Guard Completo",
            context.applicationInfo.loadLabel(context.packageManager).toString(),
        )
    }

    @Test
    fun `requested permissions are exactly nfc overlay and sms`() {
        val requested =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                ?.toSet()
                .orEmpty()

        assertEquals(
            setOf(
                "android.permission.NFC",
                "android.permission.SYSTEM_ALERT_WINDOW",
                "android.permission.READ_SMS",
                "android.permission.RECEIVE_SMS",
            ),
            requested,
        )
    }

    @Test
    fun `nfc and telephony features are declared and not required`() {
        val features =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_CONFIGURATIONS)
                .reqFeatures
                .orEmpty()
                .filter { it.name in setOf("android.hardware.nfc", "android.hardware.telephony") }

        assertEquals(
            mapOf("android.hardware.nfc" to 0, "android.hardware.telephony" to 0),
            features.associate { it.name to (it.flags and FeatureInfo.FLAG_REQUIRED) },
        )
    }

    @Test
    fun `exported components are the activity and the two services`() {
        val flags =
            PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
                PackageManager.MATCH_DISABLED_COMPONENTS
        val info = context.packageManager.getPackageInfo(context.packageName, flags)
        val components =
            info.activities.orEmpty().toList() + info.services.orEmpty() +
                info.receivers.orEmpty() + info.providers.orEmpty()

        val exported = components.filter { it.exported }.map { it.name }.toSet()

        assertEquals(setOf(DecoyActivity::class.java.name, HCE_SERVICE, ACCESSIBILITY_SERVICE), exported)
    }

    @Test
    fun `hce query finds exactly the enabled service with bind nfc service`() {
        // A mesma consulta do inventário (ADR-018), com o serviço ligado, como na hce.
        val found =
            context.packageManager
                .queryIntentServices(
                    Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE"),
                    PackageManager.MATCH_DISABLED_COMPONENTS,
                ).map { it.serviceInfo }
                .filter { it.packageName == context.packageName }

        assertEquals(listOf(HCE_SERVICE), found.map { it.name })
        assertTrue("serviço de HCE desligado", found.single().enabled)
        assertEquals("android.permission.BIND_NFC_SERVICE", found.single().permission)
        assertTrue("serviço de HCE não exportado", found.single().exported)
    }

    @Test
    fun `hce meta data has one other group with exactly the proprietary aid`() {
        assertEquals(
            listOf(AidGroup(category = "other", aids = listOf("F05441504755415244484345"))),
            aidGroups(context, HCE_SERVICE),
        )
    }

    @Test
    fun `accessibility query finds exactly the service with bind accessibility service`() {
        // Só o sistema tem BIND_ACCESSIBILITY_SERVICE: exportado, o serviço não fica aberto a outros apps.
        val found =
            context.packageManager
                .queryIntentServices(
                    Intent("android.accessibilityservice.AccessibilityService"),
                    PackageManager.MATCH_DISABLED_COMPONENTS,
                ).map { it.serviceInfo }
                .filter { it.packageName == context.packageName }

        assertEquals(listOf(ACCESSIBILITY_SERVICE), found.map { it.name })
        assertEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", found.single().permission)
    }

    private companion object {
        const val HCE_SERVICE = "io.github.valossa515.tapguard.decoy.DecoyApduService"
        const val ACCESSIBILITY_SERVICE = "io.github.valossa515.tapguard.decoy.DecoyAccessibilityService"
    }
}
