package dev.setu.mobile.feature.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Explains Android's own pairing dialog. It takes no input: the code is typed on the desktop (P05). */
@Composable
fun SystemPairingGuide() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.setup_pairing_open), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.setup_pairing_read), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.setup_pairing_keep_open), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.setup_pairing_privacy), style = MaterialTheme.typography.bodySmall)
    }
}
