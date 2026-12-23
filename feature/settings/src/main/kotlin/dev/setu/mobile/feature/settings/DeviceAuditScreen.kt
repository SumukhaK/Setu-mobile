package dev.setu.mobile.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.genadb.sdk.AuditEvent

/**
 * Read-only audit records with export (P15, phone). It makes no claim about the
 * log's integrity: that check is `setu audit verify`, run on the exported file.
 */
@Composable
fun DeviceAuditContent(
    state: DeviceAuditUiState,
    exportFailed: Boolean,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("auditRecords"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = onBack) { Text(stringResource(R.string.audit_back)) }
            Text(stringResource(R.string.settings_audit_title), style = MaterialTheme.typography.titleLarge)
        }
        when (state) {
            DeviceAuditUiState.NotHosting -> item { Text(stringResource(R.string.audit_not_hosting)) }
            DeviceAuditUiState.Off -> item { Text(stringResource(R.string.audit_off)) }
            is DeviceAuditUiState.Records -> {
                item { ExportSection(exportFailed, onExport) }
                if (state.events.isEmpty()) item { Text(stringResource(R.string.audit_empty)) }
                items(state.events) { AuditRow(it) }
            }
        }
    }
}

@Composable
private fun ExportSection(exportFailed: Boolean, onExport: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.audit_check_hint))
        Button(onClick = onExport) { Text(stringResource(R.string.audit_export)) }
        if (exportFailed) Text(stringResource(R.string.audit_export_failed), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun AuditRow(event: AuditEvent) {
    Column {
        Text(stringResource(R.string.audit_record, event.seq, event.type), style = MaterialTheme.typography.titleSmall)
        Text(event.timestamp, style = MaterialTheme.typography.bodySmall)
        event.fields.forEach { (name, value) ->
            Text(stringResource(R.string.audit_field, name, value), style = MaterialTheme.typography.bodySmall)
        }
    }
}
