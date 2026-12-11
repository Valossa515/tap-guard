package io.github.valossa515.tapguard.core.data.repository

import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import kotlinx.coroutines.flow.Flow

/**
 * Observa os apps da última varredura terminada, a mesma que o [ScanSummaryRepository] resume (pela
 * ordem de gravação, ADR-023), já separados e ordenados pelo [ScanResult] (SPEC-031). Emite `null`
 * sem nenhuma varredura e um [ScanResult] vazio numa varredura sem apps; emite de novo a cada
 * varredura gravada. Um erro do banco e uma linha incoerente saem pelo fluxo.
 *
 * Chama-se `observeLatestResult`, e não `observeLatest`, porque o `RoomScanRepository` implementa as
 * duas portas, e duas funções com a mesma assinatura e retornos diferentes não compilam.
 */
interface ScanResultRepository {
    fun observeLatestResult(): Flow<ScanResult?>
}
