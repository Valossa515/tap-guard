package io.github.valossa515.tapguard.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.valossa515.tapguard.core.domain.signal.Signal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A estrutura das explicações dos sinais da T4 (SPEC-032): uma por sinal, nenhuma igual a um rótulo
 * curto da T3 e cada uma com duas frases. Os textos exatos são conferidos na tela da T4.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SignalExplanationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `nine distinct explanations different from the short labels`() {
        val explanations = Signal.entries.associateWith { context.getString(it.explanationRes()) }
        val labels = Signal.entries.map { context.getString(it.labelRes()) }.toSet()

        assertEquals(
            "recursos repetidos",
            Signal.entries.size,
            Signal.entries
                .map { it.explanationRes() }
                .toSet()
                .size,
        )
        assertEquals("textos repetidos: $explanations", Signal.entries.size, explanations.values.toSet().size)
        explanations.forEach { (signal, text) ->
            assertTrue("$signal usa um rótulo curto: $text", text !in labels)
        }
    }

    @Test
    fun `each explanation has two sentences`() {
        Signal.entries.forEach { signal ->
            val text = context.getString(signal.explanationRes())
            val sentences = text.removeSuffix(".").split(". ")

            assertTrue("$signal não termina com ponto: $text", text.endsWith("."))
            assertEquals("$signal não tem duas frases: $text", 2, sentences.size)
            sentences.forEach { sentence ->
                assertTrue("$signal tem outro ponto: $text", '.' !in sentence)
                assertTrue("$signal com frase sem maiúscula: $text", sentence.first().isUpperCase())
            }
        }
    }
}
