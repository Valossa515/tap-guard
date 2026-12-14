package io.github.valossa515.tapguard.ui.components

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.valossa515.tapguard.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * [AppIconLoader] sobre o [PackageManager]. A leitura do ícone e o desenho rodam no [ioDispatcher],
 * fora da thread principal: o ícone (adaptativo inclusive) é desenhado num [Bitmap] do tamanho pedido
 * por um [Canvas], sem `View`.
 *
 * Só o [PackageManager.NameNotFoundException] (o pacote não existe mais) vira `null`, e a tela mostra o
 * espaço neutro. Qualquer outra exceção sobe: é um defeito, como na SPEC-030 (ADR-027).
 *
 * A `android.permission.QUERY_ALL_PACKAGES` do app dá a visibilidade dos pacotes a partir da API 30,
 * a mesma que o inventário da varredura usa.
 */
class PackageManagerAppIconLoader
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : AppIconLoader {
        private val packageManager: PackageManager = context.packageManager

        override suspend fun load(
            packageName: String,
            sizePx: Int,
        ): ImageBitmap? =
            withContext(ioDispatcher) {
                try {
                    packageManager.getApplicationIcon(packageName).drawnAt(sizePx)
                } catch (expected: PackageManager.NameNotFoundException) {
                    null
                }
            }

        private fun Drawable.drawnAt(sizePx: Int): ImageBitmap {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            setBounds(0, 0, sizePx, sizePx)
            draw(Canvas(bitmap))
            return bitmap.asImageBitmap()
        }
    }
