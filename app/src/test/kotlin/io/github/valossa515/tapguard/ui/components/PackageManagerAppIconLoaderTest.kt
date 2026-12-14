package io.github.valossa515.tapguard.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.Executors

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PackageManagerAppIconLoaderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `installed package icon is drawn once at the requested size`() =
        runTest {
            val icon = install(RecordingDrawable())

            val bitmap = loader(UnconfinedTestDispatcher(testScheduler)).load(BANK, 48)

            assertNotNull(bitmap)
            assertEquals(48, bitmap!!.width)
            assertEquals(48, bitmap.height)
            assertEquals(1, icon.draws)
            assertEquals(Rect(0, 0, 48, 48), icon.drawnBounds)
        }

    @Test
    fun `uninstalled package gives null without exception`() =
        runTest {
            install(RecordingDrawable())

            assertNull(loader(UnconfinedTestDispatcher(testScheduler)).load("com.example.gone", 48))
        }

    @Test
    fun `icon is read and drawn on the io dispatcher and not on the main thread`() {
        val icon = install(RecordingDrawable())
        val io = Executors.newSingleThreadExecutor { Thread(it, IO_THREAD) }.asCoroutineDispatcher()
        try {
            runTest {
                assertTrue("o pedido sai da thread principal", Looper.getMainLooper().isCurrentThread)

                loader(io).load(BANK, 48)
            }
        } finally {
            io.close()
        }

        assertEquals(IO_THREAD, icon.drawThread?.name)
        assertNotSame("desenho na thread principal", Looper.getMainLooper().thread, icon.drawThread)
    }

    @Test
    fun `any other exception propagates instead of becoming null`() =
        runTest {
            install(RecordingDrawable(failure = IllegalStateException("desenho falhou")))

            val error = runCatching { loader(UnconfinedTestDispatcher(testScheduler)).load(BANK, 48) }.exceptionOrNull()

            assertTrue("esperava IllegalStateException: $error", error is IllegalStateException)
            assertEquals("desenho falhou", error?.message)
        }

    private fun install(icon: RecordingDrawable): RecordingDrawable {
        shadowOf(context.packageManager).setApplicationIcon(BANK, icon)
        return icon
    }

    private fun loader(io: CoroutineDispatcher) = PackageManagerAppIconLoader(context, io)

    /** Anota cada desenho sem depender do modo gráfico do Robolectric, ou falha nele. */
    private class RecordingDrawable(
        private val failure: RuntimeException? = null,
    ) : ColorDrawable(Color.RED) {
        var draws = 0
        var drawnBounds: Rect? = null
        var drawThread: Thread? = null

        override fun draw(canvas: Canvas) {
            failure?.let { throw it }
            draws++
            drawnBounds = Rect(bounds)
            drawThread = Thread.currentThread()
            super.draw(canvas)
        }
    }

    private companion object {
        const val BANK = "com.example.bank"
        const val IO_THREAD = "icon-io"
    }
}
