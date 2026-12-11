package io.github.valossa515.tapguard.core.data.repository

import androidx.room.withTransaction
import io.github.valossa515.tapguard.core.data.database.TapGuardDatabase
import io.github.valossa515.tapguard.core.data.database.dao.AppSnapshotDao
import io.github.valossa515.tapguard.core.data.database.dao.ScanRunDao
import io.github.valossa515.tapguard.core.data.database.entity.AppSnapshotEntity
import io.github.valossa515.tapguard.core.data.database.entity.ScanRunEntity
import io.github.valossa515.tapguard.core.data.database.entity.ScanRunWithApps
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.risk.RiskResult
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanReport
import io.github.valossa515.tapguard.core.domain.scan.ScanRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.core.domain.scan.ScanSummary
import io.github.valossa515.tapguard.core.domain.scan.ScannedApp
import io.github.valossa515.tapguard.core.domain.signal.signalsFromBitMask
import io.github.valossa515.tapguard.core.domain.signal.toBitMask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

/**
 * [ScanRepository] sobre o Room. Numa só transação, grava a linha de `scan_run`, um `app_snapshot`
 * por app e aplica a retenção: ficam as 10 varreduras de maior `id` (ordem de gravação, sem depender
 * do relógio), e os snapshots das apagadas caem pela cascata. Uma falha em qualquer passo desfaz os
 * três, e a exceção é propagada.
 *
 * `scan_run.finishedAt` sempre é preenchido, porque a linha só é gravada no fim da varredura.
 * `redCount` e `yellowCount` contam pelo nível final: um app confiável conta como verde. Permissões,
 * serviços e o pagamento padrão não são gravados.
 *
 * Também é o [ScanSummaryRepository]: o resumo da última varredura terminada pelo maior `id`, com
 * os verdes calculados como `totalApps - redCount - yellowCount`. Uma linha com contagens
 * incoerentes faz o [ScanSummary] lançar [IllegalArgumentException] dentro do fluxo.
 *
 * E é o [ScanResultRepository]: os apps da mesma varredura, lidos com a linha numa só transação e
 * entregues ao [ScanResult] do domínio, que separa e ordena. Um nível desconhecido, uma máscara de
 * sinais inválida, um score fora de 0 a 100 ou um pacote repetido lançam [IllegalArgumentException]
 * dentro do fluxo.
 */
class RoomScanRepository
    @Inject
    constructor(
        private val database: TapGuardDatabase,
        private val scanRunDao: ScanRunDao,
        private val appSnapshotDao: AppSnapshotDao,
    ) : ScanRepository,
        ScanSummaryRepository,
        ScanResultRepository {
        override suspend fun save(report: ScanReport) {
            database.withTransaction {
                val scanId = scanRunDao.insert(report.toScanRunEntity())
                appSnapshotDao.insertAll(report.apps.map { it.toAppSnapshotEntity(scanId) })
                scanRunDao.deleteOlderThanLatest(RETAINED_SCANS)
            }
        }

        override fun observeLatest(): Flow<ScanSummary?> =
            scanRunDao
                .observeLatestFinished()
                .map { it?.toScanSummary() }

        override fun observeLatestResult(): Flow<ScanResult?> =
            scanRunDao
                .observeLatestFinishedWithApps()
                .map { it?.toScanResult() }

        private fun ScanReport.toScanRunEntity(): ScanRunEntity =
            ScanRunEntity(
                startedAt = startedAt.toEpochMilli(),
                finishedAt = finishedAt.toEpochMilli(),
                trigger = trigger.name,
                totalApps = apps.size,
                redCount = apps.count { it.risk.level == RiskLevel.RED },
                yellowCount = apps.count { it.risk.level == RiskLevel.YELLOW },
            )

        private fun ScannedApp.toAppSnapshotEntity(scanId: Long): AppSnapshotEntity =
            AppSnapshotEntity(
                scanId = scanId,
                packageName = app.packageName,
                label = app.label,
                versionCode = app.versionCode,
                installer = app.installerPackageName,
                firstInstallTime = app.firstInstallTime.toEpochMilli(),
                lastUpdateTime = app.lastUpdateTime.toEpochMilli(),
                signals = risk.signals.toBitMask(),
                score = risk.score,
                level = risk.level.name,
            )

        private fun ScanRunEntity.toScanSummary(): ScanSummary =
            ScanSummary(
                finishedAt = Instant.ofEpochMilli(checkNotNull(finishedAt)),
                greenCount = totalApps - redCount - yellowCount,
                yellowCount = yellowCount,
                redCount = redCount,
            )

        private fun ScanRunWithApps.toScanResult(): ScanResult = ScanResult(apps.map { it.toResultApp() })

        private fun AppSnapshotEntity.toResultApp(): ResultApp =
            ResultApp(
                packageName = packageName,
                label = label,
                risk =
                    RiskResult(
                        score = score,
                        level = RiskLevel.valueOf(level),
                        signals = signalsFromBitMask(signals),
                    ),
            )

        private companion object {
            const val RETAINED_SCANS = 10
        }
    }
