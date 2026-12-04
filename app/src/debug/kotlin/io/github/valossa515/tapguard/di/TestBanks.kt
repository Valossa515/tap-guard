package io.github.valossa515.tapguard.di

import io.github.valossa515.tapguard.core.detection.signal.KnownBankApp

/**
 * Bancos de teste que o S9 soma a `KnownBanks.apps` (ADR-020, SPEC-021). Este é o build de debug: ele
 * conhece o banco fictício "Tap Guard Teste", para que o S9 marque a variante `lookalike` do app isca
 * ("Banco Tap Guard Teste") nos testes ponta a ponta (SPEC-022).
 *
 * O pacote não existe e é diferente do pacote da isca. O build de release tem um [TestBanks] vazio, e o
 * passo "Banco de teste só no APK de debug" do CI confere que o APK de release não contém o nome nem o
 * pacote. O S1 não usa esta lista.
 */
internal object TestBanks {
    val apps: Set<KnownBankApp> =
        setOf(
            KnownBankApp(
                displayName = "Tap Guard Teste",
                packageName = "io.github.valossa515.tapguard.testbank",
            ),
        )
}
