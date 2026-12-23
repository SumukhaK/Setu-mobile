package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.setu.mobile.feature.host.R

@Composable
fun HostScreen(viewModel: HostViewModel, notificationsOff: Boolean = false, onFixDebugger: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HostContent(
        state.copy(notificationsOff = notificationsOff),
        HostContentActions(
            start = viewModel::start,
            stop = viewModel::stop,
            endSession = viewModel::endSession,
            fixDebugger = onFixDebugger,
        ),
    )
}

/** The whole page scrolls, so every button stays reachable on a short (landscape) screen. */
@Composable
fun HostContent(state: HostUiState, actions: HostContentActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatusCard(state)
        AdbdRecovery(state.adbdUnreachable, state.adbdEndpoint, actions.fixDebugger)
        state.message?.let { Notice(messageText(it)) }
        if (state.status == HostStatus.ONLINE) {
            state.warning?.takeUnless { state.adbdUnreachable }?.let {
                Notice(stringResource(R.string.host_warning, it))
            }
            state.pairingCode?.let { CodeCard(it) }
        }
        if (state.canStop && state.notificationsOff) Notice(stringResource(R.string.host_notifications_off))
        StartOrStop(state, actions)
        if (state.status == HostStatus.ONLINE) {
            SessionsList(state.sessions, state.endingIds, actions.endSession)
        }
    }
}

@Composable
private fun StatusCard(state: HostUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = statusLabel(state.status), style = MaterialTheme.typography.headlineSmall)
            state.deviceId?.let {
                Text(stringResource(R.string.host_device_id, it), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CodeCard(code: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = stringResource(R.string.host_code_label), style = MaterialTheme.typography.titleMedium)
            Text(
                text = code,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = FontFamily.Monospace,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.host_code_hint),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StartOrStop(state: HostUiState, actions: HostContentActions) {
    if (state.status == HostStatus.IDLE) {
        Button(onClick = actions.start, modifier = Modifier.fillMaxWidth(), enabled = state.canStart) {
            Text(stringResource(R.string.host_start))
        }
    }
    if (state.canStop) {
        Button(
            onClick = actions.stop,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Text(stringResource(R.string.host_stop))
        }
    }
}

@Composable
private fun statusLabel(status: HostStatus): String = stringResource(
    when (status) {
        HostStatus.IDLE -> R.string.host_status_idle
        HostStatus.STARTING -> R.string.host_status_starting
        HostStatus.ONLINE -> R.string.host_status_online
        HostStatus.RECONNECTING -> R.string.host_status_reconnecting
        HostStatus.BLOCKED -> R.string.host_status_blocked
        HostStatus.POLICY_MISSING -> R.string.host_status_policy_missing
    },
)

@Composable
private fun messageText(message: HostMessage): String = when (message) {
    HostMessage.NoRelay -> stringResource(R.string.host_no_relay)
    HostMessage.NoManagedRelay -> stringResource(R.string.host_no_managed_relay)
    is HostMessage.RetryIn -> stringResource(R.string.host_retry_in, message.seconds)
}
