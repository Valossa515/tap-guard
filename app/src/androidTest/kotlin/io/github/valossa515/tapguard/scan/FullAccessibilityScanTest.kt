package io.github.valossa515.tapguard.scan

import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.valossa515.tapguard.core.domain.scan.ScanDevice
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import io.github.valossa515.tapguard.core.domain.signal.Signal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * S4 da `full` pela chave (SPEC-022, C-07; ADR-019): o serviço de acessibilidade da isca é **acrescentado**
 * a `enabled_accessibility_services`, sem tirar os que já estavam, como no runbook. A varredura dá S4 e
 * score 100. No `finally`, a chave volta ao valor de antes; chave vazia é apagada, como no runbook.
 *
 * Não mexe em `accessibility_enabled`: o S4 lê só a chave. Sem a `full` no argumento `decoys` (o A54
 * nunca a tem), o teste é ignorado antes de ler ou escrever a chave.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class FullAccessibilityScanTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var scanDevice: ScanDevice

    private val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun fullWithTheDecoyAppendedToTheAccessibilityKeyHasS4AndTheKeyIsRestored() {
        val full = DecoyVariant.FULL
        assumeTrue(outsideArgumentMessage(full), full in decoysArgument())
        val before = Settings.Secure.getString(resolver, KEY).takeUnless { it.isNullOrEmpty() }
        val appended = if (before == null) DECOY_SERVICE else "$before:$DECOY_SERVICE"
        try {
            shell("settings put secure $KEY $appended")
            assertEquals(
                "A chave não ficou com a lista de antes mais a isca",
                appended,
                Settings.Secure.getString(resolver, KEY),
            )

            runTest {
                val report = scanDevice(ScanTrigger.MANUAL)

                assertDecoy(
                    variant = full,
                    scanned = report.decoy(full),
                    expected = full.expected + Signal.ACCESSIBILITY_SERVICE_ENABLED,
                    forbidden = full.forbidden - Signal.ACCESSIBILITY_SERVICE_ENABLED,
                    baseScore = full.baseScore + ACCESSIBILITY_WEIGHT,
                )
            }
        } finally {
            shell(if (before == null) "settings delete secure $KEY" else "settings put secure $KEY $before")
        }
        assertEquals(
            "A chave $KEY não voltou ao valor de antes",
            before,
            Settings.Secure.getString(resolver, KEY).takeUnless { it.isNullOrEmpty() },
        )
    }

    private companion object {
        const val KEY = "enabled_accessibility_services"
        const val DECOY_SERVICE =
            "io.github.valossa515.tapguard.decoy.full/io.github.valossa515.tapguard.decoy.DecoyAccessibilityService"

        /** Peso do S4 (§5): 85 + 25 passa de 100, e o score fica no teto. */
        const val ACCESSIBILITY_WEIGHT = 25
    }
}
