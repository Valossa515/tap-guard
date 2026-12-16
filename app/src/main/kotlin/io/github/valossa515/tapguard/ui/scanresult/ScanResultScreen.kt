package io.github.valossa515.tapguard.ui.scanresult

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.scan.ScanResult
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.AppIcon
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.components.RiskLevelBadge
import io.github.valossa515.tapguard.ui.components.RiskLevelUi
import io.github.valossa515.tapguard.ui.components.labelRes
import io.github.valossa515.tapguard.ui.components.toUi

/**
 * T3 Resultado com estado (SPEC-031): liga o [ScanResultViewModel] ao [ScanResultContent], com o
 * carregador de ícones do ViewModel (o cache vive e morre com ele). O `hiltViewModel()` daqui só roda
 * pelo padrão do `scanResultScreen` do `TapGuardNavHost`: os testes de navegação passam uma T3 falsa,
 * sem ViewModel.
 */
@Composable
fun ScanResultScreen(
    onAppClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScanResultViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ScanResultContent(
        uiState = uiState,
        onAppClick = onAppClick,
        onRetryClick = viewModel::onRetryClick,
        iconLoader = viewModel.icons,
        modifier = modifier,
    )
}

/**
 * T3 sem estado (SPEC-031): mostra o [uiState] e repassa os toques, sem ViewModel.
 *
 * - **Por estado:** `Loading` mostra só o progresso, descrito como "Carregando" para o leitor de
 *   tela; `Empty`, a frase de primeira vez; `Error`, a mensagem e "Tentar de novo"; `Content`, a
 *   lista.
 * - **A lista:** um `LazyColumn` só, com os alertas na ordem do domínio ou, sem alertas, "Nada
 *   suspeito encontrado."; depois, o cabeçalho dos verdes e, só com a lista aberta, os verdes. A
 *   lista dos verdes começa recolhida, e o estado aberto fica num `rememberSaveable` fora da lista,
 *   que sobrevive à rotação. Sem verdes, não há cabeçalho.
 * - **Chaves:** a de cada linha é o pacote, e a das outras tem `:`, que um pacote nunca tem: numa
 *   nova emissão, a linha na tela continua a mesma, no mesmo lugar.
 */
@Composable
fun ScanResultContent(
    uiState: ScanResultUiState,
    onAppClick: (String) -> Unit,
    onRetryClick: () -> Unit,
    iconLoader: AppIconLoader,
    modifier: Modifier = Modifier,
) {
    var greensExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(id = R.string.scan_result_title),
            modifier = Modifier.padding(all = 24.dp),
            style = MaterialTheme.typography.headlineSmall,
        )
        when (uiState) {
            ScanResultUiState.Loading -> {
                val description = stringResource(id = R.string.home_loading_description)
                CircularProgressIndicator(
                    modifier =
                        Modifier
                            .padding(horizontal = 24.dp)
                            .semantics { contentDescription = description },
                )
            }

            ScanResultUiState.Empty -> {
                Message(text = stringResource(id = R.string.home_first_time))
            }

            ScanResultUiState.Error -> {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.scan_result_error),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Button(onClick = onRetryClick) {
                        Text(text = stringResource(id = R.string.scan_result_retry))
                    }
                }
            }

            is ScanResultUiState.Content -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    resultItems(
                        result = uiState.result,
                        greensExpanded = greensExpanded,
                        onGreensHeaderClick = { greensExpanded = !greensExpanded },
                        onAppClick = onAppClick,
                        iconLoader = iconLoader,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.resultItems(
    result: ScanResult,
    greensExpanded: Boolean,
    onGreensHeaderClick: () -> Unit,
    onAppClick: (String) -> Unit,
    iconLoader: AppIconLoader,
) {
    if (result.alerts.isEmpty()) {
        item(key = NO_ALERTS_KEY, contentType = MESSAGE_TYPE) {
            Message(text = stringResource(id = R.string.risk_level_green_text))
        }
    } else {
        items(items = result.alerts, key = { it.packageName }, contentType = { APP_TYPE }) {
            ScanResultRow(app = it, iconLoader = iconLoader, onAppClick = onAppClick)
        }
    }
    if (result.greens.isNotEmpty()) {
        item(key = GREENS_HEADER_KEY, contentType = HEADER_TYPE) {
            GreensHeader(
                count = result.greens.size,
                expanded = greensExpanded,
                onClick = onGreensHeaderClick,
            )
        }
    }
    if (greensExpanded) {
        items(items = result.greens, key = { it.packageName }, contentType = { APP_TYPE }) {
            ScanResultRow(app = it, iconLoader = iconLoader, onAppClick = onAppClick)
        }
    }
}

/**
 * O cabeçalho dos verdes: "N apps sem nada suspeito" e uma seta, num botão que abre e fecha a lista,
 * com o estado "recolhida" ou "aberta" para o leitor de tela. A seta aponta para baixo com a lista
 * recolhida e para cima com ela aberta. É decorativa, sem descrição, porque o estado já vai para o
 * leitor de tela; o desenho vai em [ArrowDrawableKey], que só os testes leem.
 */
@Composable
private fun GreensHeader(
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val state =
        stringResource(
            id = if (expanded) R.string.scan_result_greens_expanded else R.string.scan_result_greens_collapsed,
        )
    val arrow = if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { stateDescription = state }
                .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = pluralStringResource(id = R.plurals.home_count_green, count = count, count),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.titleSmall,
        )
        Icon(
            painter = painterResource(id = arrow),
            contentDescription = null,
            modifier = Modifier.semantics { this[ArrowDrawableKey] = arrow },
        )
    }
}

/** O drawable da seta do cabeçalho dos verdes, para os testes. O leitor de tela não lê esta chave. */
internal val ArrowDrawableKey = SemanticsPropertyKey<Int>(name = "ArrowDrawable")

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
    )
}

private const val APP_TYPE = "app"
private const val HEADER_TYPE = "header"
private const val MESSAGE_TYPE = "message"
private const val NO_ALERTS_KEY = "message:no-alerts"
private const val GREENS_HEADER_KEY = "header:greens"

/**
 * Uma linha da T3 (SPEC-031), sem estado: o ícone do app (ou o espaço neutro, pelo [AppIcon]), o
 * nome gravado na varredura, o [RiskLevelBadge] e, só nos amarelos e nos vermelhos, a frase dos
 * motivos, sem cortar o texto. O `clickable` une a linha num nó só para o leitor de tela (nome, nível
 * e motivos), e o toque passa o pacote, nos três níveis.
 */
@Composable
internal fun ScanResultRow(
    app: ResultApp,
    iconLoader: AppIconLoader,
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
        AppIcon(packageName = app.packageName, loader = iconLoader)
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
