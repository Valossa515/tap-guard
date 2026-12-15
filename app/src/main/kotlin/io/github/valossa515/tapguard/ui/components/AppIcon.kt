package io.github.valossa515.tapguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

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
                .size(size = 40.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(size = 8.dp),
                ).testTag(tag = APP_ICON_PLACEHOLDER_TAG),
    )
}
