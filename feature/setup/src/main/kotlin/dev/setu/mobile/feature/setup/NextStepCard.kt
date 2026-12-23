package dev.setu.mobile.feature.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.setu.mobile.core.readiness.Step

/** Leads the setup page with one step; the full list of checks stays below it. */
@Composable
fun NextStepCard(next: NextStep, onContinue: (() -> Unit)?, onHost: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title(next)), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(body(next)), style = MaterialTheme.typography.bodyMedium)
            when (next) {
                is NextStep.Required -> onContinue?.let { ContinueButton(it) }
                is NextStep.Recommended -> {
                    onContinue?.let { ContinueButton(it) }
                    OutlinedButton(onClick = onHost, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.setup_next_start))
                    }
                }
                is NextStep.StartHosting -> HostButton(R.string.setup_next_start, onHost)
                NextStep.Hosting -> HostButton(R.string.setup_next_open_host, onHost)
            }
        }
    }
}

@Composable
private fun ContinueButton(onContinue: () -> Unit) {
    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.setup_next_continue))
    }
}

@Composable
private fun HostButton(label: Int, onHost: () -> Unit) {
    Button(onClick = onHost, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}

private fun title(next: NextStep): Int = when (next) {
    is NextStep.Required -> stepTitle(next.step)
    is NextStep.Recommended -> stepTitle(next.step)
    is NextStep.StartHosting -> when {
        next.usbUnconfirmed -> R.string.setup_next_usb_check_title
        else -> R.string.setup_next_ready_title
    }
    NextStep.Hosting -> R.string.setup_next_hosting_title
}

private fun body(next: NextStep): Int = when (next) {
    is NextStep.Required -> stepBody(next.step)
    is NextStep.Recommended -> stepBody(next.step)
    is NextStep.StartHosting -> when {
        next.usbUnconfirmed -> R.string.setup_next_usb_check_body
        else -> R.string.setup_next_ready_body
    }
    NextStep.Hosting -> R.string.setup_next_hosting_body
}

private fun stepTitle(step: Step): Int = when (step) {
    Step.DEVELOPER_OPTIONS -> R.string.setup_next_developer_title
    Step.WIRELESS_DEBUGGING -> R.string.setup_next_wireless_title
    Step.USB_TCPIP_ENDPOINT -> R.string.setup_next_usb_title
    Step.NOTIFICATIONS -> R.string.setup_next_notifications_title
    Step.BATTERY -> R.string.setup_next_battery_title
    Step.AGENT_REACHES_ADBD -> R.string.setup_next_debugger_title
}

private fun stepBody(step: Step): Int = when (step) {
    Step.DEVELOPER_OPTIONS -> R.string.setup_next_developer_body
    Step.WIRELESS_DEBUGGING -> R.string.setup_next_wireless_body
    Step.USB_TCPIP_ENDPOINT -> R.string.setup_next_usb_body
    Step.NOTIFICATIONS -> R.string.setup_next_notifications_body
    Step.BATTERY -> R.string.setup_next_battery_body
    Step.AGENT_REACHES_ADBD -> R.string.setup_next_debugger_body
}
