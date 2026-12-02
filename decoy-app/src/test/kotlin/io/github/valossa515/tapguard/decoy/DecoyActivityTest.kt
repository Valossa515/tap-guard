package io.github.valossa515.tapguard.decoy

import android.content.Context
import android.os.Looper
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A tela diz que é um app de teste do Tap Guard e qual é a variante (roda em todas). O rótulo de
 * cada variante é conferido, escrito à mão, no teste da pasta dela. A tela não pede permissão nem
 * inicia outra atividade (SPEC-021).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DecoyActivityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `screen shows the test app title`() {
        assertEquals("App de teste do Tap Guard", shownText(R.id.decoy_screen_title))
    }

    @Test
    fun `screen shows the variant name equal to the app label`() {
        val label = context.applicationInfo.loadLabel(context.packageManager).toString()

        assertEquals(label, shownText(R.id.decoy_variant_name))
    }

    @Test
    fun `screen requests no permission and starts no activity`() {
        // As permissões da full (sobreposição e SMS) são só declaradas: a tela nunca as pede nem abre
        // a tela de sobreposição das configurações (SPEC-021).
        ActivityScenario.launch(DecoyActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                shadowOf(Looper.getMainLooper()).idle()

                assertNull(shadowOf(activity).lastRequestedPermission)
                assertNull(shadowOf(activity).nextStartedActivity)
                assertNull(shadowOf(activity.application).nextStartedActivity)
            }
        }
    }

    private fun shownText(viewId: Int): String {
        var text = ""
        ActivityScenario.launch(DecoyActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                text = activity.findViewById<TextView>(viewId).text.toString()
            }
        }
        return text
    }
}
