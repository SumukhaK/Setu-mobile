package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.genadb.sdk.DeviceSession
import dev.genadb.sdk.PathState

/** One connected desktop: unverified label, transport, path and End. */
@Composable
fun SessionRow(
    session: DeviceSession,
    ending: Boolean,
    onEnd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unnamed = stringResource(R.string.host_unnamed_computer)
    val label = session.peerLabel.ifBlank { unnamed }
    val transport = session.transport.ifBlank {
        stringResource(R.string.host_session_transport_unknown)
    }
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.host_session_label, label),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                stringResource(R.string.host_session_transport, transport),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(pathLabel(session.path), style = MaterialTheme.typography.bodyMedium)
            pathHint(session.path)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
            OutlinedButton(onClick = { onEnd(session.id) }, enabled = !ending) {
                Text(stringResource(if (ending) R.string.host_session_ending else R.string.host_session_end))
            }
        }
    }
}

private fun pathHint(path: PathState): Int? = when (path) {
    PathState.UP -> null
    PathState.DOWN -> R.string.host_session_path_down_hint
    PathState.LOST -> R.string.host_session_path_lost_hint
}

@Composable
private fun pathLabel(path: PathState): String = stringResource(
    when (path) {
        PathState.UP -> R.string.host_session_path_up
        PathState.DOWN -> R.string.host_session_path_down
        PathState.LOST -> R.string.host_session_path_lost
    },
)
