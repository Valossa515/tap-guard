package io.github.valossa515.tapguard.di

import io.github.valossa515.tapguard.core.detection.signal.BankLookalikeCollector
import io.github.valossa515.tapguard.core.detection.signal.KnownBanks
import io.github.valossa515.tapguard.core.domain.anInstalledApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * O nome do banco fictício e o da isca `lookalike` (SPEC-021) não imitam nenhum banco real: contra
 * `KnownBanks.apps` sozinha, nenhum dos dois ganha S9. Não lê o `TestBanks`, então vale no debug e no
 * release.
 */
class FictitiousBankNameTest {
    @Test
    fun `fictitious names match no real bank`() =
        runTest {
            val s9 = BankLookalikeCollector(KnownBanks.apps)

            listOf("Banco Tap Guard Teste", "Tap Guard Teste").forEach { label ->
                val app = anInstalledApp(packageName = "io.github.valossa515.tapguard.decoy.lookalike", label = label)

                assertEquals(label, emptySet<Signal>(), s9.collect(app))
            }
        }
}
