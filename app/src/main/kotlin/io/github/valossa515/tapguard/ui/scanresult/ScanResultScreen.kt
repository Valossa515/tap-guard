package io.github.valossa515.tapguard.ui.scanresult

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.labelRes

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
 * Os motivos de um alerta numa frase só (SPEC-031): os rótulos de [labelRes] na ordem de S1 a S9
 * (`Signal.entries`), e não na ordem do conjunto, juntados por recursos ("a, b e c") e com a primeira
 * letra maiúscula. Os recursos, e não o `ListFormatter`: ele seguiria o idioma do aparelho, e não o
 * dos rótulos (RNF-07). Sem sinais, a frase é vazia.
 */
@Composable
internal fun reasonsPhrase(signals: Set<Signal>): String {
    val labels = Signal.entries.filter { it in signals }.map { stringResource(id = it.labelRes()) }
    if (labels.size < 2) return labels.firstOrNull().orEmpty().capitalized()
    val head =
        labels.dropLast(n = 1).reduce { joined, label ->
            stringResource(id = R.string.scan_result_reasons_join, joined, label)
        }
    return stringResource(id = R.string.scan_result_reasons_join_last, head, labels.last()).capitalized()
}

private fun String.capitalized(): String = replaceFirstChar { it.uppercaseChar() }
