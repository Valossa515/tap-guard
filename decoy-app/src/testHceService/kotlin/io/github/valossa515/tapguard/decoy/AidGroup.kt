package io.github.valossa515.tapguard.decoy

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import org.junit.Assert.assertNotNull
import org.xmlpull.v1.XmlPullParser

/** Um `aid-group` do meta-data do serviço de HCE: a categoria e os AIDs, na ordem do XML. */
internal data class AidGroup(
    val category: String?,
    val aids: List<String>,
)

/**
 * Lê o meta-data `android.nfc.cardemulation.host_apdu_service` do serviço pelo `ServiceInfo`, como
 * o sistema NFC faz. Fica em `src/testHceService`, somada às fontes de teste das variantes que
 * declaram o serviço de HCE (SPEC-021). Recebe o nome da classe, e não a classe, para que o teste
 * de uma variante sem a classe ainda compile e falhe por asserção.
 */
internal fun aidGroups(
    context: Context,
    serviceClassName: String,
): List<AidGroup> {
    val service =
        context.packageManager.getServiceInfo(
            ComponentName(context.packageName, serviceClassName),
            PackageManager.GET_META_DATA or PackageManager.MATCH_DISABLED_COMPONENTS,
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
                    groups += AidGroup(parser.getAttributeValue(ANDROID_NAMESPACE, "category"), emptyList())
                }

                "aid-filter", "aid-prefix-filter" -> {
                    val last = groups.removeAt(groups.lastIndex)
                    groups += last.copy(aids = last.aids + parser.getAttributeValue(ANDROID_NAMESPACE, "name"))
                }
            }
        }
    }
    return groups
}

private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
