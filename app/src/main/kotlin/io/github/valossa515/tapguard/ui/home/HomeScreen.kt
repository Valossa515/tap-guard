package io.github.valossa515.tapguard.ui.home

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.valossa515.tapguard.R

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
 * T2 sem estado (SPEC-030): mostra o [uiState] e repassa os toques, sem ViewModel.
 *
 * - **Por estado:** `Loading` mostra só o progresso; `Empty`, a frase de primeira vez; `Content`, o
 *   resumo, a data e "Ver apps"; `Error`, a mensagem e, quando há, o resumo e a data anteriores,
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
            CircularProgressIndicator()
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

/** O resumo salvo: o espaço do semáforo e das contagens, e a data da última verificação. */
@Composable
private fun LastScan(summary: HomeSummary) {
    SummaryPlaceholder()
    Text(
        text = lastScanText(label = summary.lastScan),
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * Espaço reservado para o semáforo e as contagens do resumo. O BATCH-04 da SPEC-030 o troca pelo
 * `RiskLevelIndicator` com o nível do domínio e pelas linhas de contagem; até lá, não desenha nada.
 */
@Composable
private fun SummaryPlaceholder() = Unit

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
