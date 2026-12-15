package io.github.valossa515.tapguard.ui.scanresult

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.AppIconPlaceholder
import io.github.valossa515.tapguard.ui.components.RiskLevelBadge
import io.github.valossa515.tapguard.ui.components.RiskLevelUi
import io.github.valossa515.tapguard.ui.components.labelRes
import io.github.valossa515.tapguard.ui.components.toUi

/** T3 Resultado (vazia). O item provisório abre a T4. */
@Composable
fun ScanResultScreen(
    onAppClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.scan_result_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Button(onClick = onAppClick) {
            Text(text = stringResource(id = R.string.scan_result_provisional_app))
        }
    }
}

/**
 * Uma linha da T3 (SPEC-031), sem estado: o espaço do ícone, o nome gravado na varredura, o
 * [RiskLevelBadge] e, só nos amarelos e nos vermelhos, a frase dos motivos, sem cortar o texto. O
 * `clickable` une a linha num nó só para o leitor de tela (nome, nível e motivos), e o toque passa o
 * pacote, nos três níveis.
 */
@Composable
internal fun ScanResultRow(
    app: ResultApp,
    onAppClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = app.risk.level.toUi()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { onAppClick(app.packageName) }
                .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        AppIconPlaceholder()
        Column(
            modifier = Modifier.weight(weight = 1f),
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
        ) {
            Text(text = app.label, style = MaterialTheme.typography.titleMedium)
            RiskLevelBadge(level = level)
            if (level != RiskLevelUi.GREEN && app.risk.signals.isNotEmpty()) {
                Text(text = reasonsPhrase(app.risk.signals), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * Os motivos de um alerta numa frase só (SPEC-031): os rótulos de [labelRes] na ordem de S1 a S9
 * (`Signal.entries`), e não na ordem do conjunto, juntados por recursos ("a, b e c") e com a primeira
 * letra maiúscula. Os recursos, e não o `ListFormatter`: ele seguiria o idioma do aparelho, e não o
 * dos rótulos (RNF-07). Sem sinais, a frase é vazia.
 */
@Composable
private fun reasonsPhrase(signals: Set<Signal>): String {
    val labels = Signal.entries.filter { it in signals }.map { stringResource(id = it.labelRes()) }
    if (labels.size < 2) return labels.firstOrNull().orEmpty().capitalized()
    val head =
        labels.dropLast(n = 1).reduce { joined, label ->
            stringResource(id = R.string.scan_result_reasons_join, joined, label)
        }
    return stringResource(id = R.string.scan_result_reasons_join_last, head, labels.last()).capitalized()
}

private fun String.capitalized(): String = replaceFirstChar { it.uppercaseChar() }
