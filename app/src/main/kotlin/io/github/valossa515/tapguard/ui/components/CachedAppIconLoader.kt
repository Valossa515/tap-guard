package io.github.valossa515.tapguard.ui.components

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap

/**
 * [AppIconLoader] que guarda os ícones que o [delegate] já desenhou, para o mesmo ícone não ser lido
 * duas vezes (SPEC-031).
 *
 * O limite é em bytes, e não em itens: o mesmo ícone de 40 dp pesa de 6,4 KB (mdpi) a 100 KB
 * (xxxhdpi). Com o padrão de 4 MiB cabem cerca de 72 ícones em xxhdpi e 41 em xxxhdpi. Acima do
 * limite, sai o usado há mais tempo.
 *
 * A chave é o pacote mais o tamanho em px, porque a troca de tamanho de tela não destrói o ViewModel.
 * `null` não é guardado: um pacote ausente é pedido de novo. Dois pedidos simultâneos do mesmo ícone
 * podem chegar os dois ao [delegate]; na T3, cada pacote tem uma linha só.
 *
 * Vive no ViewModel da T3: o cache morre com ele, e nada fica preso no processo (ADR-027).
 */
class CachedAppIconLoader(
    private val delegate: AppIconLoader,
    maxBytes: Int = DEFAULT_MAX_BYTES,
) : AppIconLoader {
    private val cache =
        object : LruCache<String, ImageBitmap>(maxBytes) {
            override fun sizeOf(
                key: String,
                value: ImageBitmap,
            ): Int = value.asAndroidBitmap().byteCount
        }

    override suspend fun load(
        packageName: String,
        sizePx: Int,
    ): ImageBitmap? {
        val key = "$packageName@$sizePx"
        return cache.get(key) ?: delegate.load(packageName, sizePx)?.also { cache.put(key, it) }
    }

    private companion object {
        const val DEFAULT_MAX_BYTES = 4 * 1024 * 1024
    }
}
