package io.github.valossa515.tapguard.di

import io.github.valossa515.tapguard.core.detection.signal.KnownBankApp

/**
 * Bancos de teste que o S9 soma a `KnownBanks.apps` (ADR-020, SPEC-021). Este é o build de release: ele
 * não conhece o banco fictício do build de debug, e o S9 fica só com os bancos reais.
 */
internal object TestBanks {
    val apps: Set<KnownBankApp> = emptySet()
}
