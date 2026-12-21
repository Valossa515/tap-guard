package io.github.valossa515.tapguard.ui.appdetail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.scan.ResultApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.ui.components.AppIcon
import io.github.valossa515.tapguard.ui.components.AppIconLoader
import io.github.valossa515.tapguard.ui.components.RiskLevelBadge
import io.github.valossa515.tapguard.ui.components.RiskLevelUi
import io.github.valossa515.tapguard.ui.components.explanationRes
import io.github.valossa515.tapguard.ui.components.toUi

/** T4 Detalhe do app (vazia). Mostra o pacote recebido pela rota. */
@Composable
fun AppDetailScreen(
    packageName: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.app_detail_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(text = stringResource(id = R.string.app_detail_package_name, packageName))
    }
}

/**
 * Chama [onResumed] a cada `ON_RESUME` da T4, o primeiro na abertura: é quando a tela com estado
 * confere se o pacote ainda está instalado. `ON_RESUME`, e nunca `ON_START`: o diálogo "Desinstalar?"
 * do sistema é uma atividade transparente, e com ele aberto a T4 só pausa; na volta vem `ON_RESUME`
 * sem `ON_START` (emenda 1.1).
 */
@Composable
internal fun ScreenResumedEffect(onResumed: () -> Unit) {
    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) { onResumed() }
}

/**
 * As saídas da T4 (SPEC-032, RF-107). As ações sobre o app recebem o pacote dele; cada uma só abre uma
 * tela do sistema ou navega, e quem monta é a tela com estado.
 *
 * - [onScanNowClick]: "Verificar agora", fora do conteúdo; a T4 não varre, só pede a varredura à T2.
 * - [onTrustClick]: nulo esconde o botão "Marcar como confiável". A SPEC-032 passa nulo; a SPEC-033
 *   só passa o lambda, sem mudar a tela.
 */
data class AppDetailActions(
    val onUninstallClick: (String) -> Unit,
    val onOpenSettingsClick: (String) -> Unit,
    val onScanNowClick: () -> Unit,
    val onTrustClick: ((String) -> Unit)? = null,
)

/**
 * T4 sem estado (SPEC-032): mostra o [uiState] numa coluna que rola, abaixo do título, sem ViewModel.
 *
 * - **Fora do conteúdo:** `Loading` mostra só o progresso, descrito como "Carregando" para o leitor
 *   de tela; `NotInLastScan` e `Uninstalled`, a mensagem de cada um e "Verificar agora"; `Error`, a
 *   mensagem e "Tentar de novo".
 * - **Conteúdo:** o cabeçalho com o ícone (ou o espaço neutro), o nome como título para o leitor de
 *   tela e o selo do nível. Num alerta, "O que encontramos neste app:" e a explicação de cada sinal
 *   numa linha própria, na ordem de S1 a S9 (`Signal.entries`), sem cortar o texto: a coluna rola.
 *   Num verde, só "Nada suspeito encontrado.", mesmo com sinais (Q1). O pacote não aparece (RNF-07).
 * - **Ações, só no conteúdo:** "Desinstalar" e "Ver nas configurações", e "Marcar como confiável"
 *   só com `onTrustClick`; cada uma recebe o pacote do app.
 */
@Composable
fun AppDetailContent(
    uiState: AppDetailUiState,
    actions: AppDetailActions,
    onRetryClick: () -> Unit,
    iconLoader: AppIconLoader,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(state = rememberScrollState())
                .padding(all = 24.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.app_detail_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        when (uiState) {
            AppDetailUiState.Loading -> {
                val description = stringResource(id = R.string.home_loading_description)
                CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = description })
            }

            AppDetailUiState.NotInLastScan -> {
                MessageWithButton(
                    message = R.string.app_detail_not_in_last_scan,
                    button = R.string.home_scan_now,
                    onClick = actions.onScanNowClick,
                )
            }

            AppDetailUiState.Uninstalled -> {
                MessageWithButton(
                    message = R.string.app_detail_uninstalled,
                    button = R.string.home_scan_now,
                    onClick = actions.onScanNowClick,
                )
            }

            AppDetailUiState.Error -> {
                MessageWithButton(
                    message = R.string.app_detail_error,
                    button = R.string.scan_result_retry,
                    onClick = onRetryClick,
                )
            }

            is AppDetailUiState.Content -> {
                AppDetails(app = uiState.app, iconLoader = iconLoader)
                AppActions(app = uiState.app, actions = actions)
            }
        }
    }
}

@Composable
private fun MessageWithButton(
    @StringRes message: Int,
    @StringRes button: Int,
    onClick: () -> Unit,
) {
    Text(text = stringResource(id = message), style = MaterialTheme.typography.bodyLarge)
    Button(onClick = onClick) {
        Text(text = stringResource(id = button))
    }
}

/** O cabeçalho do app e, abaixo dele, as explicações dos sinais ou, num verde, a frase do verde. */
@Composable
private fun AppDetails(
    app: ResultApp,
    iconLoader: AppIconLoader,
) {
    val level = app.risk.level.toUi()
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(packageName = app.packageName, loader = iconLoader)
        Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
            Text(
                text = app.label,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            RiskLevelBadge(level = level)
        }
    }
    if (level == RiskLevelUi.GREEN) {
        Text(
            text = stringResource(id = R.string.risk_level_green_text),
            style = MaterialTheme.typography.bodyLarge,
        )
    } else {
        Text(
            text = stringResource(id = R.string.app_detail_intro),
            style = MaterialTheme.typography.bodyLarge,
        )
        Signal.entries.filter { it in app.risk.signals }.forEach { signal ->
            Text(
                text = stringResource(id = signal.explanationRes()),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/**
 * As ações sobre o app (RF-107), abaixo das frases: "Desinstalar" e "Ver nas configurações" abrem
 * telas do sistema pela tela com estado; "Marcar como confiável" só aparece com a ação da SPEC-033.
 */
@Composable
private fun AppActions(
    app: ResultApp,
    actions: AppDetailActions,
) {
    Button(onClick = { actions.onUninstallClick(app.packageName) }) {
        Text(text = stringResource(id = R.string.app_detail_uninstall))
    }
    OutlinedButton(onClick = { actions.onOpenSettingsClick(app.packageName) }) {
        Text(text = stringResource(id = R.string.app_detail_open_settings))
    }
    actions.onTrustClick?.let { onTrustClick ->
        TextButton(onClick = { onTrustClick(app.packageName) }) {
            Text(text = stringResource(id = R.string.app_detail_trust))
        }
    }
}
