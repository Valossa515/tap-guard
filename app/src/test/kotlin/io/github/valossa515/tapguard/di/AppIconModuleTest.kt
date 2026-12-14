package io.github.valossa515.tapguard.di

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.components.PackageManagerAppIconLoader
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class AppIconModuleTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var iconLoader: AppIconLoader

    @Before
    fun setUp() = hilt.inject()

    @Test
    fun `graph provides the package manager icon loader`() {
        assertTrue("carregador do grafo: $iconLoader", iconLoader is PackageManagerAppIconLoader)
    }
}
