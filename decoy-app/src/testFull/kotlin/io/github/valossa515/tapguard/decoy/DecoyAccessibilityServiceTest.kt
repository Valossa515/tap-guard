package io.github.valossa515.tapguard.decoy

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import org.xmlpull.v1.XmlPullParser
import java.io.File

/**
 * O serviço de acessibilidade da isca não faz nada (especificação, seção 11; SPEC-021): os eventos
 * escritos à mão voltam sem mudança, nada é registrado em log, nenhuma ação global é executada e
 * nada é gravado. A classe não tem campos nem métodos além dos dois do serviço, e o XML só tem a
 * descrição e `canRetrieveWindowContent="false"`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DecoyAccessibilityServiceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val service: DecoyAccessibilityService =
        Robolectric.setupService(DecoyAccessibilityService::class.java)

    @Before
    fun clearLog() {
        ShadowLog.clear()
    }

    @Test
    fun `each event returns normally and stays unchanged and interrupt returns`() {
        val events = handWrittenEvents()
        val before = events.map(::snapshot)

        events.forEach { service.onAccessibilityEvent(it) }
        service.onAccessibilityEvent(null)
        service.onInterrupt()

        assertEquals(before, events.map(::snapshot))
    }

    @Test
    fun `nothing is logged after the events and the main looper idle`() {
        runEventsAndInterrupt()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(emptyList<String>(), ShadowLog.getLogs().map { "${it.tag}: ${it.msg}" })
    }

    @Test
    fun `no global action is performed`() {
        runEventsAndInterrupt()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(emptyList<Int>(), shadowOf(service).globalActionsPerformed.toList())
    }

    @Test
    fun `no file database shared preferences or cache after the events`() {
        runEventsAndInterrupt()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(emptyList<String>(), context.fileList().toList())
        assertEquals(emptyList<String>(), context.databaseList().toList())
        assertEquals(emptyList<String>(), namesIn(File(context.dataDir, "shared_prefs")))
        assertEquals(emptyList<String>(), namesIn(context.cacheDir))
    }

    @Test
    fun `class has no fields and only the two service methods`() {
        val serviceClass = DecoyAccessibilityService::class.java
        // Membros sintéticos ficam de fora: ferramentas de cobertura (JaCoCo, Kover) inserem campos e
        // métodos sintéticos, como $jacocoData, que não são código do serviço.
        val fields = serviceClass.declaredFields.filterNot { it.isSynthetic }.map { it.name }
        val methods = serviceClass.declaredMethods.filterNot { it.isSynthetic }.map { it.name }

        assertEquals(emptyList<String>(), fields)
        assertEquals(listOf("onAccessibilityEvent", "onInterrupt"), methods.sorted())
    }

    @Test
    fun `meta data has exactly description and can retrieve window content false`() {
        val serviceInfo =
            context.packageManager.getServiceInfo(
                ComponentName(context, DecoyAccessibilityService::class.java),
                PackageManager.GET_META_DATA,
            )
        val parser = serviceInfo.loadXmlMetaData(context.packageManager, "android.accessibilityservice")
        assertNotNull("meta-data android.accessibilityservice ausente", parser)

        var tag = ""
        var attributes = emptySet<String>()
        var canRetrieveWindowContent: Boolean? = null
        parser!!.use {
            var event = parser.next()
            while (event != XmlPullParser.START_TAG && event != XmlPullParser.END_DOCUMENT) event = parser.next()
            tag = parser.name.orEmpty()
            attributes = (0 until parser.attributeCount).map { parser.getAttributeName(it) }.toSet()
            canRetrieveWindowContent =
                parser.getAttributeBooleanValue(ANDROID_NAMESPACE, "canRetrieveWindowContent", true)
        }

        assertEquals("accessibility-service", tag)
        assertEquals(setOf("canRetrieveWindowContent", "description"), attributes)
        assertEquals(false, canRetrieveWindowContent)
    }

    private fun handWrittenEvents(): List<AccessibilityEvent> =
        listOf(
            event(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, "com.example.banco", "com.example.banco.Login"),
            event(AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED, "com.example.banco", "android.widget.EditText", "1234"),
            event(AccessibilityEvent.TYPE_VIEW_CLICKED, "com.example.banco", "android.widget.Button"),
            event(AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED, "com.example.sms", "android.app.Notification"),
        )

    private fun event(
        type: Int,
        packageName: String,
        className: String,
        text: String? = null,
    ): AccessibilityEvent =
        AccessibilityEvent(type).apply {
            this.packageName = packageName
            this.className = className
            if (text != null) this.text.add(text)
        }

    private fun snapshot(event: AccessibilityEvent): List<String> =
        listOf(
            event.eventType.toString(),
            event.packageName.toString(),
            event.className.toString(),
            event.text.joinToString("|"),
        )

    private fun runEventsAndInterrupt() {
        handWrittenEvents().forEach { service.onAccessibilityEvent(it) }
        service.onAccessibilityEvent(null)
        service.onInterrupt()
    }

    private fun namesIn(folder: File): List<String> = folder.list()?.toList().orEmpty()

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
