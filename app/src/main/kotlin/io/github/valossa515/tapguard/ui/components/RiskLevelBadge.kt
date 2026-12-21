package io.github.valossa515.tapguard.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.ui.theme.LocalTapGuardDarkTheme

/**
 * Selo do nível de um app na T3 (SPEC-031) e na T4 (SPEC-032): cor, ícone e texto curto na tela, com
 * as cores e os ícones do [RiskLevelIndicator] da T2 (RNF-06: o nível nunca só pela cor). O ícone não
 * tem descrição: o texto curto já diz o nível, e é ele que o leitor de tela lê.
 */
@Composable
fun RiskLevelBadge(
    level: RiskLevelUi,
    modifier: Modifier = Modifier,
) {
    val colors = riskLevelColors(level, LocalTapGuardDarkTheme.current)
    Row(
        modifier =
            modifier
                .background(color = colors.container, shape = RoundedCornerShape(size = 8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(id = level.iconRes()),
            contentDescription = null,
            modifier = Modifier.size(size = 18.dp),
            tint = colors.content,
        )
        Text(
            text = stringResource(id = level.shortTextRes()),
            color = colors.content,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@StringRes
private fun RiskLevelUi.shortTextRes(): Int =
    when (this) {
        RiskLevelUi.GREEN -> R.string.risk_level_green_short
        RiskLevelUi.YELLOW -> R.string.risk_level_yellow_short
        RiskLevelUi.RED -> R.string.risk_level_red_short
    }
