package io.github.valossa515.tapguard.ui.home

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.ui.components.RiskLevelIndicator
import io.github.valossa515.tapguard.ui.components.toUi

/** T2 Início (vazia), ligada no `TapGuardNavHost` até o BATCH-05 da SPEC-030. Sai para a T3, a T5, a T7 e a T8. */
@Composable
fun HomeScreen(
    onScanNowClick: () -> Unit,
    onTestCardClick: () -> Unit,
    onEmergencyClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.home_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Button(onClick = onScanNowClick) {
            Text(text = stringResource(id = R.string.home_scan_now))
        }
        Button(onClick = onTestCardClick) {
            Text(text = stringResource(id = R.string.home_test_card))
        }
        Button(onClick = onEmergencyClick) {
            Text(text = stringResource(id = R.string.home_emergency))
        }
        Button(onClick = onSettingsClick) {
            Text(text = stringResource(id = R.string.home_settings))
        }
    }
}

/**
 * T2 Início com estado (SPEC-030): liga o [HomeViewModel] ao [HomeContent]. O `hiltViewModel()` daqui
 * é o único do app e só roda pelo padrão do `homeScreen` do `TapGuardNavHost`: os testes de navegação
 * passam uma T2 falsa, sem ViewModel e sem varredura.
 */
@Composable
fun HomeScreen(
    navigation: HomeNavigation,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        uiState = uiState,
        onScanNowClick = viewModel::onScanNowClick,
        navigation = navigation,
        modifier = modifier,
    )
}

/**
 * T2 sem estado (SPEC-030): mostra o [uiState] e repassa os toques, sem ViewModel.
 *
 * - **Por estado:** `Loading` mostra só o progresso, descrito como "Carregando" para o leitor de
 *   tela; `Empty`, a frase de primeira vez; `Content`, o semáforo, as contagens, a data e
 *   "Ver apps"; `Error`, a mensagem e, quando há, o semáforo, as contagens e a data anteriores,
 *   sem "Ver apps".
 * - **Varredura em andamento:** "Verificando seu aparelho…" por cima do que já está na tela, e
 *   "Verificar agora" desativado.
 * - **Sempre:** "Testar meu cartão", "Acho que caí em um golpe" e "Configurações" (RF-401).
 */
@Composable
fun HomeContent(
    uiState: HomeUiState,
    onScanNowClick: () -> Unit,
    navigation: HomeNavigation,
    modifier: Modifier = Modifier,
) {
    val isScanning = uiState.isScanning()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(state = rememberScrollState())
                .padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.home_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        StateSection(uiState = uiState, onSeeAppsClick = navigation.onSeeAppsClick)
        if (isScanning) {
            ScanningIndicator()
        }
        Button(onClick = onScanNowClick, enabled = !isScanning) {
            Text(text = stringResource(id = R.string.home_scan_now))
        }
        Button(onClick = navigation.onTestCardClick) {
            Text(text = stringResource(id = R.string.home_test_card))
        }
        Button(onClick = navigation.onEmergencyClick) {
            Text(text = stringResource(id = R.string.home_emergency))
        }
        Button(onClick = navigation.onSettingsClick) {
            Text(text = stringResource(id = R.string.home_settings))
        }
    }
}

@Composable
private fun StateSection(
    uiState: HomeUiState,
    onSeeAppsClick: () -> Unit,
) {
    when (uiState) {
        HomeUiState.Loading -> {
            val description = stringResource(id = R.string.home_loading_description)
            CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = description })
        }

        is HomeUiState.Empty -> {
            Text(
                text = stringResource(id = R.string.home_first_time),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        is HomeUiState.Content -> {
            LastScan(summary = uiState.summary)
            Button(onClick = onSeeAppsClick) {
                Text(text = stringResource(id = R.string.home_see_apps))
            }
        }

        is HomeUiState.Error -> {
            Text(
                text = stringResource(id = R.string.home_error),
                style = MaterialTheme.typography.bodyLarge,
            )
            uiState.previous?.let { LastScan(summary = it) }
        }
    }
}

/** O resumo salvo: o semáforo, as contagens e a data da última verificação. */
@Composable
private fun LastScan(summary: HomeSummary) {
    RiskLevelIndicator(level = summary.level.toUi())
    Counts(summary = summary)
    Text(
        text = lastScanText(label = summary.lastScan),
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * Quantos apps há em cada nível, sempre em texto (RNF-06). Vermelho e amarelo aparecem também com
 * zero, pela frase própria ("Nenhum app…"), porque o pt-BR não usa a categoria `zero` do `plurals`;
 * a linha verde some com zero.
 */
@Composable
private fun Counts(summary: HomeSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        CountLine(count = summary.redCount, plural = R.plurals.home_count_red, zero = R.string.home_count_red_zero)
        CountLine(
            count = summary.yellowCount,
            plural = R.plurals.home_count_yellow,
            zero = R.string.home_count_yellow_zero,
        )
        if (summary.greenCount > 0) {
            CountLine(count = summary.greenCount, plural = R.plurals.home_count_green, zero = null)
        }
    }
}

@Composable
private fun CountLine(
    count: Int,
    @PluralsRes plural: Int,
    @StringRes zero: Int?,
) {
    val text =
        if (count == 0 && zero != null) {
            stringResource(id = zero)
        } else {
            pluralStringResource(id = plural, count = count, count)
        }
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ScanningIndicator() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(size = 24.dp))
        Text(text = stringResource(id = R.string.home_scanning))
    }
}

@Composable
private fun lastScanText(label: LastScanLabel): String =
    when (label) {
        is LastScanLabel.Today -> stringResource(id = R.string.home_last_scan_today, label.time)
        is LastScanLabel.Yesterday -> stringResource(id = R.string.home_last_scan_yesterday, label.time)
        is LastScanLabel.OnDate -> stringResource(id = R.string.home_last_scan_on_date, label.date, label.time)
    }

private fun HomeUiState.isScanning(): Boolean =
    when (this) {
        is HomeUiState.Empty -> isScanning
        is HomeUiState.Content -> isScanning
        HomeUiState.Loading, is HomeUiState.Error -> false
    }
