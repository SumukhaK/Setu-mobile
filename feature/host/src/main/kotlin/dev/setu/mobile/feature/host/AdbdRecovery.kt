package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Shows whether the agent reaches adbd. Unreachable wins over an endpoint, as in readiness(). */
@Composable
fun AdbdRecovery(unreachable: Boolean, adbdEndpoint: String?, onFixDebugger: () -> Unit) {
    if (!unreachable && adbdEndpoint == null) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (unreachable) {
            Notice(stringResource(R.string.host_adbd_unreachable), problem = true)
            Button(onClick = onFixDebugger) { Text(stringResource(R.string.host_adbd_fix)) }
        } else {
            Text(stringResource(R.string.host_adbd_endpoint, adbdEndpoint.orEmpty()))
        }
    }
}
