package io.github.valossa515.tapguard.core.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.valossa515.tapguard.core.data.database.TapGuardDatabase
import io.github.valossa515.tapguard.core.data.database.dao.AlertEventDao
import io.github.valossa515.tapguard.core.data.database.dao.AppSnapshotDao
import io.github.valossa515.tapguard.core.data.database.dao.ScanRunDao
import io.github.valossa515.tapguard.core.data.database.dao.UserDecisionDao
import io.github.valossa515.tapguard.core.data.repository.RoomScanRepository
import io.github.valossa515.tapguard.core.data.repository.RoomTrustedAppRepository
import io.github.valossa515.tapguard.core.data.repository.ScanResultRepository
import io.github.valossa515.tapguard.core.data.repository.ScanSummaryRepository
import io.github.valossa515.tapguard.core.data.settings.SettingsDataSource
import io.github.valossa515.tapguard.core.domain.risk.TrustedAppRepository
import io.github.valossa515.tapguard.core.domain.scan.ScanRepository
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject
import javax.inject.Provider

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class DataModuleTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var database: Provider<TapGuardDatabase>

    @Inject
    lateinit var scanRunDao: ScanRunDao

    @Inject
    lateinit var appSnapshotDao: AppSnapshotDao

    @Inject
    lateinit var userDecisionDao: UserDecisionDao

    @Inject
    lateinit var alertEventDao: AlertEventDao

    @Inject
    lateinit var dataStore: Provider<DataStore<Preferences>>

    @Inject
    lateinit var settings: SettingsDataSource

    @Inject
    lateinit var scanRepository: ScanRepository

    @Inject
    lateinit var trustedAppRepository: TrustedAppRepository

    @Inject
    lateinit var scanSummaryRepository: ScanSummaryRepository

    @Inject
    lateinit var scanResultRepository: ScanResultRepository

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun `injects database daos datastore and settings data source`() {
        assertNotNull(database.get())
        assertNotNull(scanRunDao)
        assertNotNull(appSnapshotDao)
        assertNotNull(userDecisionDao)
        assertNotNull(alertEventDao)
        assertNotNull(dataStore.get())
        assertNotNull(settings)
    }

    @Test
    fun `scan repository is bound to the room implementation`() {
        assertTrue(scanRepository is RoomScanRepository)
    }

    @Test
    fun `scan summary repository is bound to the room implementation`() {
        assertTrue(scanSummaryRepository is RoomScanRepository)
    }

    @Test
    fun `scan result repository is bound to the room implementation`() {
        assertTrue(scanResultRepository is RoomScanRepository)
    }

    @Test
    fun `trusted app repository is bound to the room implementation`() {
        assertTrue(trustedAppRepository is RoomTrustedAppRepository)
    }

    @Test
    fun `database and datastore are singletons`() {
        assertSame(database.get(), database.get())
        assertSame(dataStore.get(), dataStore.get())
    }
}
