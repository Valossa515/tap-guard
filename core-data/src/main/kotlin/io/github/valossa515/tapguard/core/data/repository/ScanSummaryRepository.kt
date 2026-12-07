package io.github.valossa515.tapguard.core.data.repository

import io.github.valossa515.tapguard.core.domain.scan.ScanSummary
import kotlinx.coroutines.flow.Flow

/**
 * Observa o resumo da última varredura terminada, pela ordem de gravação (ADR-023), e emite de novo
 * a cada varredura gravada; emite `null` enquanto não houver nenhuma. Um erro do banco sai pelo
 * fluxo. Fica no `core-data`, separada do `ScanRepository`: o `core-domain` não depende de
 * corrotinas, e quem usar o `DefaultScanDevice` como SDK não precisa implementar uma leitura.
 */
interface ScanSummaryRepository {
    fun observeLatest(): Flow<ScanSummary?>
}
