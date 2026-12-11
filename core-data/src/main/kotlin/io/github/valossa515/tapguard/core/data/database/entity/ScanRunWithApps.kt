package io.github.valossa515.tapguard.core.data.database.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Uma varredura com os `app_snapshot` dela, lidos pelo Room na mesma transação da linha de
 * `scan_run` (SPEC-031). Não é tabela: o schema não muda. A relação lê pelo `scanId`, o prefixo da
 * chave primária de `app_snapshot`.
 */
data class ScanRunWithApps(
    @Embedded val scanRun: ScanRunEntity,
    @Relation(parentColumn = "id", entityColumn = "scanId")
    val apps: List<AppSnapshotEntity>,
)
