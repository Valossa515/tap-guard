package io.github.valossa515.tapguard.core.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.valossa515.tapguard.core.data.database.TapGuardDatabase
import io.github.valossa515.tapguard.core.data.database.entity.AppSnapshotEntity
import io.github.valossa515.tapguard.core.data.database.entity.ScanRunEntity
import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.anInstalledApp
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanReport
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.core.domain.scan.ScanSummary
import io.github.valossa515.tapguard.core.domain.scan.ScanTrigger
import io.github.valossa515.tapguard.core.domain.scan.ScannedApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomScanRepositoryTest {
    private lateinit var database: TapGuardDatabase
    private lateinit var repository: RoomScanRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TapGuardDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        repository = RoomScanRepository(database, database.scanRunDao(), database.appSnapshotDao())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `save writes the scan run columns`() =
        runTest {
            val report =
                report(
                    trigger = ScanTrigger.PERIODIC,
                    apps =
                        listOf(
                            scanned("com.example.red", RiskLevel.RED),
                            scanned("com.example.yellow", RiskLevel.YELLOW),
                            scanned("com.example.green", RiskLevel.GREEN),
                        ),
                )

            repository.save(report)

            assertEquals(
                ScanRunEntity(
                    id = onlyScanId(),
                    startedAt = STARTED_AT_MILLIS,
                    finishedAt = FINISHED_AT_MILLIS,
                    trigger = "PERIODIC",
                    totalApps = 3,
                    redCount = 1,
                    yellowCount = 1,
                ),
                database.scanRunDao().getById(onlyScanId()),
            )
        }

    @Test
    fun `save writes one snapshot per app with every column and the signal mask`() =
        runTest {
            val sideloaded =
                ScannedApp(
                    app =
                        anInstalledApp(
                            packageName = "com.example.decoy",
                            label = "Decoy",
                            installerPackageName = null,
                            firstInstallTime = Instant.ofEpochMilli(100),
                            lastUpdateTime = Instant.ofEpochMilli(200),
                        ),
                    risk = aRiskResult(score = 65, level = RiskLevel.RED, signals = S1_S2_S3),
                )
            val lookalike =
                ScannedApp(
                    app =
                        anInstalledApp(
                            packageName = "com.example.fake",
                            label = "Nubank",
                            installerPackageName = "com.android.vending",
                            firstInstallTime = Instant.ofEpochMilli(300),
                            lastUpdateTime = Instant.ofEpochMilli(400),
                        ),
                    risk = aRiskResult(score = 85, level = RiskLevel.RED, signals = S1_S2_S3 + Signal.BANK_LOOKALIKE),
                )

            repository.save(report(apps = listOf(sideloaded, lookalike)))

            val scanId = onlyScanId()
            assertEquals(
                listOf(
                    AppSnapshotEntity(scanId, "com.example.decoy", "Decoy", 1, null, 100, 200, 7, 65, "RED"),
                    AppSnapshotEntity(
                        scanId,
                        "com.example.fake",
                        "Nubank",
                        1,
                        "com.android.vending",
                        300,
                        400,
                        263,
                        85,
                        "RED",
                    ),
                ),
                database.appSnapshotDao().getByScanId(scanId).sortedBy { it.packageName },
            )
        }

    @Test
    fun `counts follow the final level and a trusted app counts as green`() =
        runTest {
            val apps =
                listOf(
                    scanned("com.example.trusted", RiskLevel.GREEN, score = 65),
                    scanned("com.example.red", RiskLevel.RED, score = 65),
                    scanned("com.example.yellow1", RiskLevel.YELLOW, score = 30),
                    scanned("com.example.yellow2", RiskLevel.YELLOW, score = 59),
                )

            repository.save(report(apps = apps))

            val run = database.scanRunDao().getById(onlyScanId())
            assertEquals(1, run?.redCount)
            assertEquals(2, run?.yellowCount)
        }

    @Test
    fun `trusted app keeps its score with the green level`() =
        runTest {
            repository.save(report(apps = listOf(scanned("com.example.trusted", RiskLevel.GREEN, score = 65))))

            val snapshot = database.appSnapshotDao().getByScanId(onlyScanId()).single()
            assertEquals(65, snapshot.score)
            assertEquals("GREEN", snapshot.level)
        }

    @Test
    fun `empty report is saved with zero counts and no snapshots`() =
        runTest {
            repository.save(report(apps = emptyList()))

            val run = database.scanRunDao().getById(onlyScanId())
            assertEquals(0, run?.totalApps)
            assertEquals(0, run?.redCount)
            assertEquals(0, run?.yellowCount)
            assertEquals(0, countRows("app_snapshot"))
        }

    @Test
    fun `eleventh save keeps the ten most recent scans`() =
        runTest {
            repeat(11) { repository.save(report(apps = listOf(scanned("com.example.app", RiskLevel.GREEN)))) }

            val ids = scanIds()
            assertEquals(10, ids.size)
            assertEquals((2L..11L).toList(), ids)
            assertTrue(database.appSnapshotDao().getByScanId(1).isEmpty())
            assertEquals(10, countRows("app_snapshot"))
        }

    @Test
    fun `failed save rolls back the scan and does not apply retention`() =
        runTest {
            repeat(10) { repository.save(report(apps = listOf(scanned("com.example.app", RiskLevel.GREEN)))) }
            val before = scanIds()
            val duplicate =
                report(
                    apps =
                        listOf(
                            scanned("com.example.same", RiskLevel.GREEN),
                            scanned("com.example.same", RiskLevel.RED),
                        ),
                )

            val result = runCatching { repository.save(duplicate) }

            assertTrue("esperava violação de chave: $result", result.exceptionOrNull() is SQLiteConstraintException)
            assertEquals(before, scanIds())
            assertEquals(10, countRows("app_snapshot"))
        }

    @Test
    fun `latest summary is null without any scan`() =
        runTest {
            assertNull(repository.observeLatest().first())
        }

    @Test
    fun `latest summary counts each level and a trusted app counts as green`() =
        runTest {
            val apps =
                listOf(
                    scanned("com.example.trusted", RiskLevel.GREEN, score = 65),
                    scanned("com.example.green", RiskLevel.GREEN),
                    scanned("com.example.red", RiskLevel.RED, score = 65),
                    scanned("com.example.yellow1", RiskLevel.YELLOW, score = 30),
                    scanned("com.example.yellow2", RiskLevel.YELLOW, score = 59),
                    scanned("com.example.yellow3", RiskLevel.YELLOW, score = 45),
                )

            repository.save(report(apps = apps))

            assertEquals(
                ScanSummary(
                    finishedAt = Instant.ofEpochMilli(FINISHED_AT_MILLIS),
                    greenCount = 2,
                    yellowCount = 3,
                    redCount = 1,
                ),
                repository.observeLatest().first(),
            )
        }

    @Test
    fun `latest summary is the highest id even when its clock is earlier`() =
        runTest {
            repository.save(report(apps = emptyList(), startedAt = 9_000, finishedAt = 9_500))
            repository.save(report(apps = emptyList(), startedAt = 1_000, finishedAt = 1_500))

            assertEquals(Instant.ofEpochMilli(1_500), repository.observeLatest().first()?.finishedAt)
        }

    @Test
    fun `scan run without finishedAt is not a finished scan`() =
        runTest {
            repository.save(report(apps = emptyList()))
            val unfinished =
                ScanRunEntity(
                    startedAt = 2_000,
                    finishedAt = null,
                    trigger = "MANUAL",
                    totalApps = 0,
                    redCount = 0,
                    yellowCount = 0,
                )
            database.scanRunDao().insert(unfinished)

            assertEquals(Instant.ofEpochMilli(FINISHED_AT_MILLIS), repository.observeLatest().first()?.finishedAt)
        }

    @Test
    fun `incoherent counts make the latest summary flow fail with IllegalArgumentException`() =
        runTest {
            val incoherent =
                ScanRunEntity(
                    startedAt = 2_000,
                    finishedAt = 2_500,
                    trigger = "MANUAL",
                    totalApps = 1,
                    redCount = 2,
                    yellowCount = 0,
                )
            database.scanRunDao().insert(incoherent)

            val result = runCatching { repository.observeLatest().first() }

            assertTrue(
                "esperava IllegalArgumentException: $result",
                result.exceptionOrNull() is IllegalArgumentException,
            )
        }

    @Test
    fun `latest summary is emitted again after a save`() =
        runTest {
            val firstEmission = CompletableDeferred<Unit>()
            val emissions =
                async(Dispatchers.Default) {
                    repository
                        .observeLatest()
                        .onEach { firstEmission.complete(Unit) }
                        .take(2)
                        .toList()
                }
            firstEmission.await()

            repository.save(report(apps = listOf(scanned("com.example.red", RiskLevel.RED))))

            val expected =
                ScanSummary(Instant.ofEpochMilli(FINISHED_AT_MILLIS), greenCount = 0, yellowCount = 0, redCount = 1)
            assertEquals(listOf(null, expected), emissions.await())
        }

    @Test
    fun `latest summary after retention is the last saved scan`() =
        runTest {
            (1..11).forEach { n ->
                repository.save(report(apps = emptyList(), startedAt = n * 1_000L, finishedAt = n * 1_000L + 1))
            }

            assertEquals(Instant.ofEpochMilli(11_001), repository.observeLatest().first()?.finishedAt)
        }

    @Test
    fun `latest result is null without any scan`() =
        runTest {
            assertNull(repository.observeLatestResult().first())
        }

    @Test
    fun `latest result maps label score level and signals in the domain order`() =
        runTest {
            val apps =
                listOf(
                    scanned("com.example.green", RiskLevel.GREEN, label = "Verde"),
                    scanned("com.example.yellow", RiskLevel.YELLOW, score = 45, label = "Amarelo", signals = S1_S2),
                    scanned("com.example.red", RiskLevel.RED, score = 65, label = "Vermelho", signals = S1_S2_S3),
                )

            repository.save(report(apps = apps))

            val result = repository.observeLatestResult().first()
            assertEquals(
                listOf(
                    ResultApp("com.example.red", "Vermelho", aRiskResult(65, RiskLevel.RED, S1_S2_S3)),
                    ResultApp("com.example.yellow", "Amarelo", aRiskResult(45, RiskLevel.YELLOW, S1_S2)),
                ),
                result?.alerts,
            )
            assertEquals(listOf(ResultApp("com.example.green", "Verde", aRiskResult())), result?.greens)
        }

    @Test
    fun `scan without apps is an empty result and not null`() =
        runTest {
            repository.save(report(apps = emptyList()))

            assertEquals(ScanResult(emptyList()), repository.observeLatestResult().first())
        }

    @Test
    fun `latest result is the highest id and a row without finishedAt is ignored`() =
        runTest {
            val first = listOf(scanned("com.example.first", RiskLevel.RED))
            val second = listOf(scanned("com.example.second", RiskLevel.YELLOW))
            repository.save(report(apps = first, startedAt = 9_000, finishedAt = 9_500))
            repository.save(report(apps = second, startedAt = 1_000, finishedAt = 1_500))
            database.scanRunDao().insert(UNFINISHED)

            val result = repository.observeLatestResult().first()

            assertEquals(listOf("com.example.second"), result?.alerts?.map { it.packageName })
        }

    @Test
    fun `result and summary read the same scan`() =
        runTest {
            val red = listOf(scanned("com.example.red", RiskLevel.RED))
            repository.save(report(apps = red, startedAt = 9_000, finishedAt = 9_500))
            val yellows =
                listOf(
                    scanned("com.example.yellow1", RiskLevel.YELLOW),
                    scanned("com.example.yellow2", RiskLevel.YELLOW),
                )
            repository.save(report(apps = yellows, startedAt = 1_000, finishedAt = 1_500))
            database.scanRunDao().insert(UNFINISHED)

            val summary = repository.observeLatest().first()
            val result = repository.observeLatestResult().first()

            val expected = ScanSummary(Instant.ofEpochMilli(1_500), greenCount = 0, yellowCount = 2, redCount = 0)
            assertEquals(expected, summary)
            val levels = result?.let { it.alerts + it.greens }?.groupingBy { it.risk.level }?.eachCount()
            assertEquals(mapOf(RiskLevel.YELLOW to 2), levels)
            assertEquals(listOf("com.example.yellow1", "com.example.yellow2"), result?.alerts?.map { it.packageName })
        }

    @Test
    fun `latest result is emitted again after a save`() =
        runTest {
            val firstEmission = CompletableDeferred<Unit>()
            val emissions =
                async(Dispatchers.Default) {
                    repository
                        .observeLatestResult()
                        .onEach { firstEmission.complete(Unit) }
                        .take(2)
                        .toList()
                }
            firstEmission.await()

            repository.save(report(apps = listOf(scanned("com.example.red", RiskLevel.RED, score = 65))))

            val expected = ScanResult(listOf(ResultApp("com.example.red", "Example", aRiskResult(65, RiskLevel.RED))))
            assertEquals(listOf(null, expected), emissions.await())
        }

    @Test
    fun `unknown level and invalid signal mask make the latest result flow fail with IllegalArgumentException`() =
        runTest {
            insertFinishedScanWith(snapshot(level = "PURPLE", signals = 0))
            val unknownLevel = runCatching { repository.observeLatestResult().first() }

            insertFinishedScanWith(snapshot(level = "RED", signals = 1 shl 9))
            val invalidMask = runCatching { repository.observeLatestResult().first() }

            listOf(unknownLevel, invalidMask).forEach { result ->
                val error = result.exceptionOrNull()
                assertTrue("esperava IllegalArgumentException: $result", error is IllegalArgumentException)
            }
        }

    private suspend fun insertFinishedScanWith(snapshot: (Long) -> AppSnapshotEntity) {
        val scanId = database.scanRunDao().insert(UNFINISHED.copy(finishedAt = 2_500, totalApps = 1))
        database.appSnapshotDao().insertAll(listOf(snapshot(scanId)))
    }

    private fun snapshot(
        level: String,
        signals: Int,
    ): (Long) -> AppSnapshotEntity =
        { scanId ->
            AppSnapshotEntity(
                scanId = scanId,
                packageName = "com.example.broken",
                label = "Quebrado",
                versionCode = 1,
                installer = null,
                firstInstallTime = 0,
                lastUpdateTime = 0,
                signals = signals,
                score = 0,
                level = level,
            )
        }

    private fun onlyScanId(): Long = scanIds().single()

    private fun scanIds(): List<Long> {
        val cursor = database.openHelper.writableDatabase.query("SELECT id FROM scan_run ORDER BY id")
        return cursor.use { generateSequence { if (it.moveToNext()) it.getLong(0) else null }.toList() }
    }

    private fun countRows(table: String): Int {
        val cursor = database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM $table")
        return cursor.use {
            it.moveToFirst()
            it.getInt(0)
        }
    }

    private fun scanned(
        packageName: String,
        level: RiskLevel,
        score: Int = 0,
        label: String = "Example",
        signals: Set<Signal> = emptySet(),
    ) = ScannedApp(
        app = anInstalledApp(packageName = packageName, label = label),
        risk = aRiskResult(score = score, level = level, signals = signals),
    )

    private fun report(
        trigger: ScanTrigger = ScanTrigger.MANUAL,
        apps: List<ScannedApp>,
        startedAt: Long = STARTED_AT_MILLIS,
        finishedAt: Long = FINISHED_AT_MILLIS,
    ) = ScanReport(
        trigger = trigger,
        startedAt = Instant.ofEpochMilli(startedAt),
        finishedAt = Instant.ofEpochMilli(finishedAt),
        apps = apps,
    )

    private companion object {
        const val STARTED_AT_MILLIS = 1_000L
        const val FINISHED_AT_MILLIS = 1_500L
        val S1_S2_S3 = setOf(Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION, Signal.CARD_EMULATION_SERVICE)
        val S1_S2 = setOf(Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION)
        val UNFINISHED =
            ScanRunEntity(
                startedAt = 2_000,
                finishedAt = null,
                trigger = "MANUAL",
                totalApps = 0,
                redCount = 0,
                yellowCount = 0,
            )
    }
}
