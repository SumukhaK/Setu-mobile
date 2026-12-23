package dev.setu.mobile.feature.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.setu.mobile.core.readiness.SetupPath

/** This phone and the setup path Setu detected for it. */
@Composable
fun DeviceCard(path: SetupPath, device: DeviceSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(pathLabel(path), style = MaterialTheme.typography.labelLarge)
            Text(device.model, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    if (device.onWifi) R.string.setup_device_wifi else R.string.setup_device_no_wifi,
                    device.androidVersion,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun pathLabel(path: SetupPath): String = when (path) {
    SetupPath.WirelessDebugging -> stringResource(R.string.setup_path_wireless)
    SetupPath.UsbTcpip -> stringResource(R.string.setup_path_usb)
    is SetupPath.Unsupported -> stringResource(R.string.setup_path_unsupported)
}
