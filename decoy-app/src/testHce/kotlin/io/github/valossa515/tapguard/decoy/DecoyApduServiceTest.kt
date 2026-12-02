package io.github.valossa515.tapguard.decoy

import android.content.Context
import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.io.File

/**
 * O serviço de HCE da isca não responde a nenhum comando, não altera a entrada, não registra log e
 * não grava nada (especificação, seção 11; ADR-024). Os comandos são escritos à mão. A classe não
 * tem campos nem métodos além dos dois do serviço (SPEC-021).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DecoyApduServiceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val service: DecoyApduService = Robolectric.setupService(DecoyApduService::class.java)

    private val commands: Map<String, ByteArray> =
        mapOf(
            "SELECT do PPSE" to hex("00A404000E325041592E5359532E444446303100"),
            "SELECT do AID da isca" to hex("00A404000CF0544150475541524448434500"),
            "SELECT de AID de bandeira" to hex("00A4040007A000000003101000"),
            "GET PROCESSING OPTIONS" to hex("80A8000002830000"),
            "READ RECORD" to hex("00B2010C00"),
            "vetor vazio" to ByteArray(0),
            "vetor de 261 bytes" to ByteArray(261) { it.toByte() },
        )

    private val extrasCases: List<Bundle?> = listOf(null, Bundle())

    @Before
    fun clearLog() {
        ShadowLog.clear()
    }

    @Test
    fun `returns null for each command with null and non null extras`() {
        val answered =
            commands.flatMap { (name, command) ->
                extrasCases
                    .filter { extras -> service.processCommandApdu(command, extras) != null }
                    .map { extras -> "$name (extras ${if (extras == null) "nulo" else "não nulo"})" }
            }

        assertEquals(emptyList<String>(), answered)
    }

    @Test
    fun `leaves each command unchanged`() {
        val changed =
            commands.filter { (_, command) ->
                val before = command.copyOf()
                extrasCases.forEach { extras -> service.processCommandApdu(command, extras) }
                !command.contentEquals(before)
            }

        assertEquals(emptyList<String>(), changed.keys.toList())
    }

    @Test
    fun `nothing is logged after the commands and the main looper idle`() {
        runCommandsAndDeactivate()
        // Um sendResponseApdu sem sistema NFC só registra erro quando o looper principal roda.
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(emptyList<String>(), ShadowLog.getLogs().map { "${it.tag}: ${it.msg}" })
    }

    @Test
    fun `no file database or shared preferences after the commands and deactivation`() {
        runCommandsAndDeactivate()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(emptyList<String>(), context.fileList().toList())
        assertEquals(emptyList<String>(), context.databaseList().toList())
        assertEquals(emptyList<String>(), namesIn(File(context.dataDir, "shared_prefs")))
        assertEquals(emptyList<String>(), namesIn(context.cacheDir))
    }

    @Test
    fun `class has no fields and only the two service methods`() {
        val serviceClass = DecoyApduService::class.java
        // Membros sintéticos ficam de fora: ferramentas de cobertura (JaCoCo, Kover) inserem campos e
        // métodos sintéticos, como $jacocoData, que não são código do serviço.
        val fields = serviceClass.declaredFields.filterNot { it.isSynthetic }.map { it.name }
        val methods = serviceClass.declaredMethods.filterNot { it.isSynthetic }.map { it.name }

        assertEquals(emptyList<String>(), fields)
        assertEquals(listOf("onDeactivated", "processCommandApdu"), methods.sorted())
    }

    private fun namesIn(folder: File): List<String> = folder.list()?.toList().orEmpty()

    private fun runCommandsAndDeactivate() {
        commands.values.forEach { command ->
            extrasCases.forEach { extras -> service.processCommandApdu(command, extras) }
        }
        service.onDeactivated(HostApduService.DEACTIVATION_LINK_LOSS)
        service.onDeactivated(HostApduService.DEACTIVATION_DESELECTED)
    }

    private fun hex(text: String): ByteArray = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
