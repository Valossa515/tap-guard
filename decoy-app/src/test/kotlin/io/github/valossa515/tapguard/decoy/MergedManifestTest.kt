package io.github.valossa515.tapguard.decoy

import android.app.Application
import android.content.Context
import android.content.pm.FeatureInfo
import android.content.pm.PackageManager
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
 * Lê o manifesto mesclado da variante em teste (roda em todas). Vale para qualquer isca: pede a
 * permissão de NFC, nunca `INTERNET` (especificação, seção 11), e nada além da tela roda. O conjunto
 * exato de permissões e o que só uma variante tem ficam no teste da pasta dela (`src/testNfcOnly`,
 * `src/testHce`, `src/testHceDisabled`): as variantes não pedem as mesmas permissões (SPEC-021).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MergedManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `nfc permission is requested`() {
        assertTrue("NFC não declarada", "android.permission.NFC" in requestedPermissions())
    }

    @Test
    fun `internet permission is not requested`() {
        assertFalse("INTERNET declarada", "android.permission.INTERNET" in requestedPermissions())
    }

    @Test
    fun `nfc feature is declared and not required`() {
        val features =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_CONFIGURATIONS)
                .reqFeatures
                .orEmpty()

        val nfc = features.firstOrNull { it.name == "android.hardware.nfc" }

        assertNotNull("uses-feature android.hardware.nfc ausente", nfc)
        assertEquals(0, nfc!!.flags and FeatureInfo.FLAG_REQUIRED)
    }

    @Test
    fun `application class is the framework application`() {
        assertEquals(Application::class.java, context.javaClass)
    }

    @Test
    fun `launcher activity is decoy activity and exported`() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val activity =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
                .activities
                .orEmpty()
                .single { it.name == DecoyActivity::class.java.name }

        assertEquals(DecoyActivity::class.java.name, launch?.component?.className)
        assertTrue("DecoyActivity não exportada", activity.exported)
    }

    @Test
    fun `no receiver and no provider`() {
        val flags =
            PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
                PackageManager.MATCH_DISABLED_COMPONENTS
        val info = context.packageManager.getPackageInfo(context.packageName, flags)

        assertEquals(emptyList<String>(), info.receivers.orEmpty().map { it.name })
        assertEquals(emptyList<String>(), info.providers.orEmpty().map { it.name })
    }

    private fun requestedPermissions(): Set<String> =
        context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            ?.toSet()
            .orEmpty()
}
