package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Shows whether the agent reaches adbd. Unreachable wins over an endpoint, as in readiness(). */
@Composable
fun AdbdRecovery(unreachable: Boolean, adbdEndpoint: String?, onFixDebugger: () -> Unit) {
    if (!unreachable && adbdEndpoint == null) return
    Column(
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (unreachable) {
            Text(stringResource(R.string.host_adbd_unreachable))
            Button(onClick = onFixDebugger) { Text(stringResource(R.string.host_adbd_fix)) }
        } else {
            Text(stringResource(R.string.host_adbd_endpoint, adbdEndpoint.orEmpty()))
        }
    }
}
