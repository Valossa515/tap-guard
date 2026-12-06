package io.github.valossa515.tapguard.scan

import android.os.Build
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import io.github.valossa515.tapguard.core.domain.signal.Signal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Teste ponta a ponta do núcleo (SPEC-022): o [ScanDevice] do grafo real do Hilt, com o inventário real,
 * os nove coletores, o motor e o Room do app, acha cada isca instalada por `adb install` e a classifica
 * como no plano. Roda no build de debug, o único que conhece o banco fictício da `lookalike`.
 *
 * As iscas são instaladas antes, pelo script `.github/scripts/ponta-a-ponta.sh rodar`, que passa o
 * argumento `decoys`. Variante fora do argumento é ignorada com o motivo; variante esperada e não
 * instalada falha. O log (tag `TapGuardE2E`) registra só as iscas: o instalador de cada uma, por API.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DecoyScanTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var scanDevice: ScanDevice

    private val expected = expectedDecoys(InstrumentationRegistry.getArguments().getString(DECOYS_ARGUMENT))

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun nfcOnlyIsYellowWithS1AndS2() = assertScan(DecoyVariant.NFC_ONLY)

    @Test
    fun hceIsRedWithS1S2AndS3AndNeverS7() = assertScan(DecoyVariant.HCE)

    @Test
    fun hceDisabledIsRedWithS3FromTheDisabledService() = assertScan(DecoyVariant.HCE_DISABLED)

    @Test
    fun fullIsRedWithS1S2S3S5AndS8WithoutS4() = assertScan(DecoyVariant.FULL)

    @Test
    fun lookalikeIsRedWithS9InTheDebugBuild() = assertScan(DecoyVariant.LOOKALIKE)

    private fun assertScan(variant: DecoyVariant) {
        assumeTrue("Variante ${variant.flavor} fora do argumento $DECOYS_ARGUMENT", variant in expected)
        runTest {
            val report = scanDevice(ScanTrigger.MANUAL)

            val scanned = report.apps.firstOrNull { it.app.packageName == variant.packageName }
            assertNotNull(
                "Isca ${variant.flavor} (${variant.packageName}) não instalada: instale com adb install " +
                    "(bash .github/scripts/ponta-a-ponta.sh rodar)",
                scanned,
            )
            val app = scanned!!.app
            val risk = scanned.risk
            Log.i(
                TAG,
                "${variant.flavor}: API ${Build.VERSION.SDK_INT}, instalador ${app.installerPackageName}, " +
                    "sinais ${risk.signals.sortedBy { it.bit }}, score ${risk.score}, nível ${risk.level}",
            )

            assertTrue(
                "${variant.flavor} sem ${variant.expected - risk.signals}",
                risk.signals.containsAll(variant.expected),
            )
            assertEquals(
                "${variant.flavor} com sinal proibido",
                emptySet<Signal>(),
                risk.signals intersect variant.forbidden,
            )
            assertEquals(variant.level, risk.level)
            val recent = if (Signal.RECENTLY_INSTALLED_OR_UPDATED in risk.signals) RECENT_WEIGHT else 0
            assertEquals(minOf(MAX_SCORE, variant.baseScore + recent), risk.score)
            assertTrue(
                "${variant.flavor} com instalador ${app.installerPackageName}, que não é o do adb install",
                app.installerPackageName in ADB_INSTALLERS,
            )
        }
    }

    private companion object {
        const val DECOYS_ARGUMENT = "decoys"
        const val TAG = "TapGuardE2E"
        const val RECENT_WEIGHT = 10
        const val MAX_SCORE = 100

        /** O que o `adb install` grava como instalador, conforme a versão (ADR-017); o log mostra qual. */
        val ADB_INSTALLERS = setOf(null, "com.android.shell")
    }
}
