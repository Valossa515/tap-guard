package io.github.valossa515.tapguard.scan

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Casos 2 e 3 da #17 (SPEC-022), na `hce` instalada por `adb install`: o serviço de HCE desligado em tempo
 * de execução e o app inteiro desligado por `pm disable-user` continuam com o S3 (ADR-016 e ADR-018).
 * O caso 1, o serviço desligado no manifesto, é a `hceDisabled` do `DecoyScanTest`.
 *
 * Caso 2: o shell só muda o estado de um componente de app `testOnly` ("Shell cannot change component
 * state"), e a isca não é. Por isso o teste chama `setComponentEnabledSetting` com a permissão do shell
 * adotada (API 29+), o mesmo estado que um app de golpe põe no próprio serviço (decisão do usuário,
 * BATCH-02). Abaixo da API 29, o caso é ignorado com o motivo.
 *
 * O estado de antes é lido pelo `PackageManager` e devolvido num `finally`; depois, o teste exige o mesmo
 * valor. Sem a `hce` no argumento `decoys`, o teste é ignorado antes de qualquer mudança.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class HceCasesTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var scanDevice: ScanDevice

    private val packageManager = InstrumentationRegistry.getInstrumentation().targetContext.packageManager

    @Before
    fun setUp() {
        hilt.inject()
        assumeTrue(outsideArgumentMessage(DecoyVariant.HCE), DecoyVariant.HCE in decoysArgument())
        assertTrue(notInstalledMessage(DecoyVariant.HCE), isInstalled(DecoyVariant.HCE.packageName))
    }

    @Test
    fun hceServiceDisabledAtRuntimeKeepsS3AndIsRestored() {
        assumeTrue(
            "Permissão do shell adotada só a partir da API 29",
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
        )
        val before = packageManager.getComponentEnabledSetting(SERVICE)
        try {
            setServiceState(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            assertEquals(
                "O serviço da hce não ficou desligado",
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                packageManager.getComponentEnabledSetting(SERVICE),
            )

            assertHceScan()
        } finally {
            setServiceState(before)
        }
        assertEquals(
            "Serviço da hce não voltou ao estado de antes",
            before,
            packageManager.getComponentEnabledSetting(SERVICE),
        )
    }

    @Test
    fun hceAppDisabledByPmDisableUserKeepsS3AndIsRestored() {
        val packageName = DecoyVariant.HCE.packageName
        val before = packageManager.getApplicationEnabledSetting(packageName)
        try {
            shell("pm disable-user $packageName")
            assertEquals(
                "pm disable-user não desligou a hce",
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                packageManager.getApplicationEnabledSetting(packageName),
            )

            assertHceScan()
        } finally {
            shell("pm ${restoreCommand(before)} $packageName")
        }
        assertEquals(
            "A hce não voltou ao estado de antes",
            before,
            packageManager.getApplicationEnabledSetting(packageName),
        )
    }

    private fun assertHceScan() =
        runTest {
            val report = scanDevice(ScanTrigger.MANUAL)

            assertDecoy(DecoyVariant.HCE, report.decoy(DecoyVariant.HCE))
        }

    private fun setServiceState(state: Int) {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.adoptShellPermissionIdentity(CHANGE_COMPONENT_ENABLED_STATE)
        try {
            packageManager.setComponentEnabledSetting(SERVICE, state, PackageManager.DONT_KILL_APP)
        } finally {
            automation.dropShellPermissionIdentity()
        }
    }

    private fun isInstalled(packageName: String): Boolean {
        val info = runCatching { packageManager.getPackageInfo(packageName, 0) }
        return info.isSuccess
    }

    /** O subcomando de `pm` que devolve o app ao estado [state] lido antes. */
    private fun restoreCommand(state: Int): String =
        when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> "default-state"
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> "enable"
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> "disable"
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER -> "disable-user"
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> "disable-until-used"
            else -> error("Estado desconhecido: $state")
        }

    private companion object {
        const val CHANGE_COMPONENT_ENABLED_STATE = "android.permission.CHANGE_COMPONENT_ENABLED_STATE"
        val SERVICE =
            ComponentName(
                "io.github.valossa515.tapguard.decoy.hce",
                "io.github.valossa515.tapguard.decoy.DecoyApduService",
            )
    }
}
