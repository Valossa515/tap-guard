package io.github.valossa515.tapguard.scan

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import kotlinx.coroutines.test.runTest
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

    private val expected = decoysArgument()

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun nfcOnlyIsRedWithS1S2AndRecentInstall() = assertScan(DecoyVariant.NFC_ONLY)

    @Test
    fun hceIsRedWithS1S2AndS3AndNeverS7() = assertScan(DecoyVariant.HCE)

    @Test
    fun hceDisabledIsRedWithS3FromTheDisabledService() = assertScan(DecoyVariant.HCE_DISABLED)

    @Test
    fun fullIsRedWithS1S2S3S5AndS8WithoutS4() = assertScan(DecoyVariant.FULL)

    @Test
    fun lookalikeIsRedWithS9InTheDebugBuild() = assertScan(DecoyVariant.LOOKALIKE)

    private fun assertScan(variant: DecoyVariant) {
        assumeTrue(outsideArgumentMessage(variant), variant in expected)
        runTest {
            val report = scanDevice(ScanTrigger.MANUAL)

            assertDecoy(variant, report.decoy(variant))
        }
    }
}
