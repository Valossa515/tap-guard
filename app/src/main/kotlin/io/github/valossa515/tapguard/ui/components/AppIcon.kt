package io.github.valossa515.tapguard.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * O ícone de um app na linha da T3 (SPEC-031) e no cabeçalho da T4 (SPEC-032), pedido ao [loader] só
 * quando é composto: numa lista, só as linhas à vista. O tamanho em pixels sai de 40 dp na densidade
 * da tela. Enquanto o ícone carrega, e quando o pacote não existe mais (o carregador devolve `null`),
 * fica o [AppIconPlaceholder]. O ícone é decorativo: o nome do app está ao lado.
 */
@Composable
fun AppIcon(
    packageName: String,
    loader: AppIconLoader,
    modifier: Modifier = Modifier,
) {
    val sizePx = with(LocalDensity.current) { ICON_SIZE.roundToPx() }
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName, sizePx) {
        value = loader.load(packageName, sizePx)
    }
    val loaded = icon
    if (loaded == null) {
        AppIconPlaceholder(modifier = modifier)
    } else {
        Image(bitmap = loaded, contentDescription = null, modifier = modifier.size(size = ICON_SIZE))
    }
}

/**
 * `testTag` do [AppIconPlaceholder]: o quadrado não tem texto pelo qual um teste o ache. O leitor de
 * tela não lê `testTag`.
 */
internal const val APP_ICON_PLACEHOLDER_TAG = "app-icon-placeholder"

/**
 * O espaço neutro no lugar do ícone de um app (SPEC-031): um quadrado arredondado de 40 dp na cor
 * `surfaceVariant`, sem descrição, porque o nome do app já está na linha. Aparece enquanto não há
 * ícone para mostrar.
 */
@Composable
internal fun AppIconPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .size(size = ICON_SIZE)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(size = 8.dp),
                ).testTag(tag = APP_ICON_PLACEHOLDER_TAG),
    )
}

private val ICON_SIZE = 40.dp
