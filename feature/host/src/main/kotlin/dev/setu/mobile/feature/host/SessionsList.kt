package dev.setu.mobile.feature.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.genadb.sdk.DeviceSession

/** Connected desktops, top to bottom. The host and the other rows stay active. */
@Composable
fun SessionsList(
    sessions: List<DeviceSession>,
    endingIds: Set<String>,
    onEnd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("sessionsList"),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(stringResource(R.string.host_sessions_title))
        }
        if (sessions.isEmpty()) {
            item {
                Text(stringResource(R.string.host_sessions_empty))
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                SessionRow(
                    session = session,
                    ending = session.id in endingIds,
                    onEnd = onEnd,
                )
            }
        }
    }
}
