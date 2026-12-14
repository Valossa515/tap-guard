package io.github.valossa515.tapguard.ui.components

import android.graphics.Bitmap
import android.graphics.Bitmap.Config.ARGB_8888
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CachedAppIconLoaderTest {
    /** O que chegou ao carregador de baixo, como `pacote@tamanho`. */
    private val reads = mutableListOf<String>()

    private val delegate =
        AppIconLoader { packageName, sizePx ->
            reads += "$packageName@$sizePx"
            if (packageName == GONE) null else icon(sizePx)
        }

    @Test
    fun `second request comes from the cache per package and size and null is not cached`() =
        runTest {
            val loader = CachedAppIconLoader(delegate)

            val first = loader.load(BANK, 48)
            val second = loader.load(BANK, 48)
            val larger = loader.load(BANK, 96)
            assertNull(loader.load(GONE, 48))
            assertNull(loader.load(GONE, 48))

            assertSame(first, second)
            assertEquals(96, larger?.width)
            assertEquals(listOf("$BANK@48", "$BANK@96", "$GONE@48", "$GONE@48"), reads)
        }

    @Test
    fun `beyond 4 MiB counted in bytes the oldest icon leaves first`() =
        runTest {
            val loader = CachedAppIconLoader(delegate)
            assertEquals(16_384, icon(SMALL).asAndroidBitmap().byteCount)
            assertEquals(1_048_576, icon(LARGE).asAndroidBitmap().byteCount)
            val smalls = (1..8).map { "com.example.small$it" }
            val larges = listOf("a", "b", "c", "d", "e").map { "com.example.$it" }

            smalls.forEach { loader.load(it, SMALL) }
            smalls.forEach { loader.load(it, SMALL) }
            assertEquals("os oito pequenos cabem: o limite é em bytes", 8, reads.size)

            larges.take(4).forEach { loader.load(it, LARGE) }
            larges.take(4).forEach { loader.load(it, LARGE) }
            assertEquals("os quatro de 1 MiB cabem: 4 MiB inteiros", 12, reads.size)

            loader.load(larges[4], LARGE)
            larges.drop(1).forEach { loader.load(it, LARGE) }
            assertEquals("o quinto tirou só o mais antigo", 13, reads.size)

            loader.load(larges[0], LARGE)
            loader.load(smalls[0], SMALL)
            val readAgain = listOf("${larges[0]}@$LARGE", "${smalls[0]}@$SMALL")
            assertEquals("o mais antigo e um pequeno saíram", readAgain, reads.takeLast(2))
            assertEquals(15, reads.size)
        }

    /** Como o carregador real: o `ImageBitmap(largura, altura)` do Compose não funciona no Robolectric. */
    private fun icon(sizePx: Int): ImageBitmap = Bitmap.createBitmap(sizePx, sizePx, ARGB_8888).asImageBitmap()

    private companion object {
        const val BANK = "com.example.bank"
        const val GONE = "com.example.gone"
        const val SMALL = 64
        const val LARGE = 512
    }
}
