package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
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
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.host_session_label, label))
        Text(stringResource(R.string.host_session_transport, transport))
        Text(pathLabel(session.path))
        Button(onClick = { onEnd(session.id) }, enabled = !ending) {
            Text(
                if (ending) {
                    stringResource(R.string.host_session_ending)
                } else {
                    stringResource(R.string.host_session_end)
                },
            )
        }
    }
}

@Composable
private fun pathLabel(path: PathState): String = stringResource(
    when (path) {
        PathState.UP -> R.string.host_session_path_up
        PathState.DOWN -> R.string.host_session_path_down
        PathState.LOST -> R.string.host_session_path_lost
    },
)
