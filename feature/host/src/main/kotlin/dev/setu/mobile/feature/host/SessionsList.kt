package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.genadb.sdk.DeviceSession

/**
 * Connected desktops, top to bottom. The host and the other rows stay active.
 * A plain column: it is part of the host page, which does the scrolling.
 */
@Composable
fun SessionsList(
    sessions: List<DeviceSession>,
    endingIds: Set<String>,
    onEnd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.host_sessions_title), style = MaterialTheme.typography.titleMedium)
        if (sessions.isEmpty()) {
            Text(stringResource(R.string.host_sessions_empty))
        }
        sessions.forEach { session ->
            key(session.id) {
                SessionRow(session = session, ending = session.id in endingIds, onEnd = onEnd)
            }
        }
    }
}
