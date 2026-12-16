package io.github.valossa515.tapguard.ui.appdetail

import android.app.Application
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/**
 * As telas do sistema da T4 (SPEC-032, ADR-028). A ação e o `package:` são escritos à mão. O diálogo
 * e a tela de informações reais só aparecem no aparelho: a conferência à mão do BATCH-04.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemScreensTest {
    @Test
    fun `uninstall intent is action delete with the package uri`() {
        val intent = uninstallIntent(APP)

        assertEquals("android.intent.action.DELETE", intent.action)
        assertEquals(Uri.fromParts("package", APP, null), intent.data)
    }

    @Test
    fun `app info intent is application details settings with the package uri`() {
        val intent = appInfoIntent(APP)

        assertEquals("android.settings.APPLICATION_DETAILS_SETTINGS", intent.action)
        assertEquals(Uri.fromParts("package", APP, null), intent.data)
    }

    @Test
    fun `start system screen starts the intent`() {
        val activity = activity()
        val intent = uninstallIntent(APP)

        activity.startSystemScreen(intent)

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(intent.action, started?.action)
        assertEquals(intent.data, started?.data)
        assertNull("aviso sem motivo", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `missing system screen shows a short message and does not close the app`() {
        val activity = activity()
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).checkActivities(true)

        activity.startSystemScreen(appInfoIntent(APP))

        assertEquals(UNAVAILABLE, ShadowToast.getTextOfLatestToast())
        assertFalse("a atividade fechou", activity.isFinishing)
    }

    private fun activity(): ComponentActivity =
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()

    private companion object {
        const val APP = "com.example.app"

        // Texto exato da emenda 1.1 do contrato, escrito à mão.
        const val UNAVAILABLE = "Não foi possível abrir essa tela neste celular."
    }
}
