package io.github.valossa515.tapguard.di

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.valossa515.tapguard.ui.appdetail.InstalledPackageChecker
import io.github.valossa515.tapguard.ui.appdetail.PackageManagerInstalledPackageChecker
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** Até o ViewModel da T4 (BATCH-02), nada injeta o verificador, e o Dagger só valida as ligações alcançadas. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class InstalledPackageModuleTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var checker: InstalledPackageChecker

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun `graph provides the package manager installed package checker`() {
        assertTrue("verificador do grafo: $checker", checker is PackageManagerInstalledPackageChecker)
    }
}
