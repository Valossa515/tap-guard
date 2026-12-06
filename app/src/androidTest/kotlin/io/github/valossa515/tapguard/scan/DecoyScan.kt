package io.github.valossa515.tapguard.scan

import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import io.github.valossa515.tapguard.core.domain.scan.ScanReport
import io.github.valossa515.tapguard.core.domain.scan.ScannedApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

/**
 * Tag do log dos testes ponta a ponta (SPEC-022). Os ajudantes deste arquivo servem ao `DecoyScanTest`,
 * ao `HceCasesTest` e ao `FullAccessibilityScanTest`; o log registra só as iscas, nunca outro app do
 * aparelho, e o `DeviceScanTest` registra só contagens e tempos.
 */
internal const val TAG = "TapGuardE2E"

private const val DECOYS_ARGUMENT = "decoys"
private const val RECENT_WEIGHT = 10
private const val MAX_SCORE = 100

/** O que o `adb install` grava como instalador, conforme a versão (ADR-017); o log mostra qual. */
private val ADB_INSTALLERS = setOf(null, "com.android.shell")

/** Variantes esperadas, pelo argumento `decoys` da instrumentação (ver [expectedDecoys]). */
internal fun decoysArgument(): Set<DecoyVariant> {
    val argument = InstrumentationRegistry.getArguments().getString(DECOYS_ARGUMENT)
    return expectedDecoys(argument)
}

internal fun outsideArgumentMessage(variant: DecoyVariant): String {
    val flavor = variant.flavor
    return "Variante $flavor fora do argumento $DECOYS_ARGUMENT"
}

internal fun notInstalledMessage(variant: DecoyVariant): String =
    "Isca ${variant.flavor} (${variant.packageName}) não instalada: instale com adb install " +
        "(bash .github/scripts/ponta-a-ponta.sh rodar)"

/** A linha da isca no relatório; falha, nomeando a variante e o pacote, se ela não foi varrida. */
internal fun ScanReport.decoy(variant: DecoyVariant): ScannedApp {
    val scanned = apps.firstOrNull { it.app.packageName == variant.packageName }
    assertNotNull(notInstalledMessage(variant), scanned)
    return scanned!!
}

/**
 * Regra “contém e nunca” do plano: os sinais contêm [expected] e não contêm [forbidden] (o S6 é aceito),
 * o nível é o da variante, o score é `min(100, baseScore + 10 se S6)` e o instalador é o do `adb install`.
 * Os padrões são os do [DecoyVariant]; o S4 da `full` passa outros.
 */
internal fun assertDecoy(
    variant: DecoyVariant,
    scanned: ScannedApp,
    expected: Set<Signal> = variant.expected,
    forbidden: Set<Signal> = variant.forbidden,
    baseScore: Int = variant.baseScore,
) {
    val app = scanned.app
    val risk = scanned.risk
    Log.i(
        TAG,
        "${variant.flavor}: API ${Build.VERSION.SDK_INT}, instalador ${app.installerPackageName}, " +
            "sinais ${risk.signals.sortedBy { it.bit }}, score ${risk.score}, nível ${risk.level}",
    )

    assertTrue("${variant.flavor} sem ${expected - risk.signals}", risk.signals.containsAll(expected))
    assertEquals("${variant.flavor} com sinal proibido", emptySet<Signal>(), risk.signals intersect forbidden)
    assertEquals(variant.level, risk.level)
    val recent = if (Signal.RECENTLY_INSTALLED_OR_UPDATED in risk.signals) RECENT_WEIGHT else 0
    assertEquals(minOf(MAX_SCORE, baseScore + recent), risk.score)
    assertTrue(
        "${variant.flavor} com instalador ${app.installerPackageName}, que não é o do adb install",
        app.installerPackageName in ADB_INSTALLERS,
    )
}

/**
 * Roda [command] pelo shell da instrumentação (o usuário `shell`, o mesmo do `adb shell`) e devolve a
 * saída. Lê até o fim: só assim o comando terminou quando a função volta.
 */
internal fun shell(command: String): String {
    val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
    return ParcelFileDescriptor
        .AutoCloseInputStream(descriptor)
        .bufferedReader()
        .use { it.readText() }
        .trim()
}
