package io.github.valossa515.tapguard.decoy

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * Variante `hce`: permissão de NFC e um serviço de HCE que o inventário acha (especificação,
 * seção 11). Instalada por adb, dá S1, S2 e S3 (vermelha). O meta-data só tem um AID
 * proprietário, na categoria `other` (ADR-024).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HceManifestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `application id is decoy hce`() {
        assertEquals("io.github.valossa515.tapguard.decoy.hce", context.packageName)
    }

    @Test
    fun `label is teste tap guard hce`() {
        assertEquals(
            "Teste Tap Guard HCE",
            context.applicationInfo.loadLabel(context.packageManager).toString(),
        )
    }

    @Test
    fun `hce query of adr 018 finds exactly the service with bind nfc service`() {
        // A mesma consulta do inventário (ADR-018) que, no NfcOnlyManifestTest, não acha nada: aqui
        // ela acha o serviço, o que prova que a consulta funciona no Robolectric (controle positivo).
        val found =
            context.packageManager
                .queryIntentServices(
                    Intent("android.nfc.cardemulation.action.HOST_APDU_SERVICE"),
                    PackageManager.MATCH_DISABLED_COMPONENTS,
                ).map { it.serviceInfo }
                .filter { it.packageName == context.packageName }

        assertEquals(listOf(DecoyApduService::class.java.name), found.map { it.name })
        assertEquals("android.permission.BIND_NFC_SERVICE", found.single().permission)
        assertTrue("serviço de HCE não exportado", found.single().exported)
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

        assertEquals(
            setOf(DecoyActivity::class.java.name, DecoyApduService::class.java.name),
            exported,
        )
    }

    @Test
    fun `meta data has one other group with exactly the proprietary aid`() {
        assertEquals(
            listOf(AidGroup(category = "other", aids = listOf("F05441504755415244484345"))),
            aidGroups(),
        )
    }

    @Test
    fun `every aid starts with f has 5 to 16 bytes and is not ppse or pse`() {
        val ppse = "325041592E5359532E4444463031"
        val pse = "315041592E5359532E4444463031"
        val aids = aidGroups().flatMap { it.aids }.map { it.uppercase() }

        val invalid =
            aids.filterNot { aid ->
                aid.startsWith("F") && aid.length % 2 == 0 && aid.length / 2 in 5..16 &&
                    aid != ppse && aid != pse
            }

        assertTrue("nenhum AID no meta-data", aids.isNotEmpty())
        assertEquals(emptyList<String>(), invalid)
    }

    private data class AidGroup(
        val category: String?,
        val aids: List<String>,
    )

    /** Lê o meta-data do serviço pelo `ServiceInfo`, como o sistema NFC faz. */
    private fun aidGroups(): List<AidGroup> {
        val service =
            context.packageManager.getServiceInfo(
                ComponentName(context, DecoyApduService::class.java),
                PackageManager.GET_META_DATA,
            )
        val parser =
            service.loadXmlMetaData(
                context.packageManager,
                "android.nfc.cardemulation.host_apdu_service",
            )
        assertNotNull("meta-data host_apdu_service ausente", parser)

        val groups = mutableListOf<AidGroup>()
        parser!!.use {
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG) continue
                when (parser.name) {
                    "aid-group" -> {
                        groups += AidGroup(parser.getAttributeValue(ANDROID, "category"), emptyList())
                    }

                    "aid-filter", "aid-prefix-filter" -> {
                        val last = groups.removeAt(groups.lastIndex)
                        groups += last.copy(aids = last.aids + parser.getAttributeValue(ANDROID, "name"))
                    }
                }
            }
        }
        return groups
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }
}
