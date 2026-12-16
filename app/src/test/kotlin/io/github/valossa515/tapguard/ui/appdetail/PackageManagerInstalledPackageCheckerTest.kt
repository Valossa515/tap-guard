package io.github.valossa515.tapguard.ui.appdetail

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PackageManagerInstalledPackageCheckerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `installed package is true`() =
        runTest {
            install(APP)

            assertTrue(checker(UnconfinedTestDispatcher(testScheduler)).isInstalled(APP))
        }

    @Test
    fun `absent package is false without exception`() =
        runTest {
            install(APP)

            assertFalse(checker(UnconfinedTestDispatcher(testScheduler)).isInstalled("com.example.gone"))
        }

    @Test
    fun `reads on the io dispatcher`() =
        runTest {
            install(APP)
            val io = CountingDispatcher(StandardTestDispatcher(testScheduler))

            val installed = checker(io).isInstalled(APP)

            assertTrue(installed)
            assertTrue("a leitura não passou pelo dispatcher de IO", io.dispatches > 0)
        }

    private fun install(packageName: String) {
        val info =
            PackageInfo().apply {
                this.packageName = packageName
                applicationInfo = ApplicationInfo().apply { this.packageName = packageName }
            }
        shadowOf(context.packageManager).installPackage(info)
    }

    private fun checker(io: CoroutineDispatcher) = PackageManagerInstalledPackageChecker(context, io)

    /** Conta os `dispatch` e repassa ao [delegate], como o do `PackageManagerAppInventoryTest`. */
    private class CountingDispatcher(
        private val delegate: CoroutineDispatcher,
    ) : CoroutineDispatcher() {
        var dispatches = 0
            private set

        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            dispatches++
            delegate.dispatch(context, block)
        }
    }

    private companion object {
        const val APP = "com.example.app"
    }
}
