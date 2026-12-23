package dev.setu.mobile.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

data class SettingsUiState(
    /** The relay saved on this phone; blank uses the built-in one. */
    val customRelay: String,
    val hasBuiltInRelay: Boolean,
    val managed: Boolean,
    val hosting: Boolean,
)

/** User intents. */
data class SettingsActions(
    val saveRelay: (String) -> Unit = {},
    val openReadiness: () -> Unit = {},
    val openAudit: () -> Unit = {},
)

@Composable
fun SettingsContent(state: SettingsUiState, actions: SettingsActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)

        SectionTitle(stringResource(R.string.settings_management_title))
        Text(
            stringResource(
                if (state.managed) R.string.settings_management_managed else R.string.settings_management_solo,
            ),
        )

        SectionTitle(stringResource(R.string.settings_relay_title))
        if (state.managed) {
            Text(stringResource(R.string.settings_relay_managed))
        } else {
            RelayEditor(state, actions.saveRelay)
        }

        SectionTitle(stringResource(R.string.settings_readiness_title))
        Text(stringResource(R.string.settings_readiness_body))
        OutlinedButton(onClick = actions.openReadiness) { Text(stringResource(R.string.settings_readiness_open)) }

        SectionTitle(stringResource(R.string.settings_audit_title))
        Text(stringResource(R.string.settings_audit_body))
        OutlinedButton(onClick = actions.openAudit) { Text(stringResource(R.string.settings_audit_open)) }
    }
}

@Composable
private fun RelayEditor(state: SettingsUiState, onSave: (String) -> Unit) {
    var draft by rememberSaveable(state.customRelay) { mutableStateOf(state.customRelay) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val hint = when {
        invalid -> R.string.settings_relay_invalid
        state.hasBuiltInRelay -> R.string.settings_relay_hint_built_in
        else -> R.string.settings_relay_hint
    }
    OutlinedTextField(
        value = draft,
        onValueChange = {
            draft = it
            invalid = false
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.settings_relay_label)) },
        supportingText = { Text(stringResource(hint)) },
        isError = invalid,
        singleLine = true,
    )
    Button(
        onClick = {
            val address = normalizeRelayAddress(draft)
            invalid = address == null
            if (address != null) {
                draft = address
                onSave(address)
            }
        },
        enabled = draft != state.customRelay,
    ) {
        Text(stringResource(R.string.settings_relay_save))
    }
    if (state.hosting) Text(stringResource(R.string.settings_relay_next_start))
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}
