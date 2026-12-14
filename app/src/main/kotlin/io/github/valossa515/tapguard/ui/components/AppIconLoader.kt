package io.github.valossa515.tapguard.ui.components

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Carrega o ícone de um app pelo pacote, já desenhado no tamanho em que a tela o mostra (SPEC-031).
 * Fica em `ui/components` porque a T3 e a T4 mostram o mesmo ícone.
 *
 * É uma `fun interface` para os testes passarem um lambda no lugar do carregador real.
 */
fun interface AppIconLoader {
    /**
     * O ícone de [packageName] num quadrado de [sizePx] por [sizePx] pixels, ou `null` quando o pacote
     * não existe mais no aparelho (por exemplo, desinstalado depois da varredura). Os outros erros sobem.
     */
    suspend fun load(
        packageName: String,
        sizePx: Int,
    ): ImageBitmap?
}
