package dev.setu.mobile

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.genadb.sdk.ConnectionState
import dev.setu.mobile.feature.managed.isManagedDevice
import dev.setu.mobile.feature.settings.DeviceAuditContent
import dev.setu.mobile.feature.settings.SettingsActions
import dev.setu.mobile.feature.settings.SettingsContent
import dev.setu.mobile.feature.settings.SettingsUiState
import dev.setu.mobile.feature.settings.deviceAuditUiState
import dev.setu.mobile.service.HostingRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Settings and, one level down, the device audit. */
@Composable
fun SettingsTab(relayStore: RelayStore, onOpenReadiness: () -> Unit) {
    var auditOpen by rememberSaveable { mutableStateOf(false) }
    if (auditOpen) {
        BackHandler { auditOpen = false }
        AuditPage(onBack = { auditOpen = false })
        return
    }
    val policy by HostingRegistry.policyStatus.collectAsStateWithLifecycle()
    val connection by HostingRegistry.connectionState.collectAsStateWithLifecycle()
    val customRelay by relayStore.custom.collectAsStateWithLifecycle()
    val restrictions by rememberManagedRestrictions()
    SettingsContent(
        state = SettingsUiState(
            customRelay = customRelay,
            hasBuiltInRelay = relayStore.hasBuiltIn,
            managed = isManagedDevice(restrictions.applyTo(policy), connection, restrictions.enrollmentToken),
            hosting = connection !is ConnectionState.Idle,
        ),
        actions = SettingsActions(
            saveRelay = relayStore::save,
            openReadiness = onOpenReadiness,
            openAudit = { auditOpen = true },
        ),
    )
}

@Composable
private fun AuditPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val policy by HostingRegistry.policyStatus.collectAsStateWithLifecycle()
    val connection by HostingRegistry.connectionState.collectAsStateWithLifecycle()
    val events by HostingRegistry.recentAuditEvents.collectAsStateWithLifecycle()
    var exportFailed by remember { mutableStateOf(false) }
    DeviceAuditContent(
        state = deviceAuditUiState(policy, connection, events),
        exportFailed = exportFailed,
        onExport = { scope.launch { exportFailed = !shareAuditLog(context) } },
        onBack = onBack,
    )
}

/** False when there is no log to read or the copy could not be made. */
private suspend fun shareAuditLog(context: Context): Boolean {
    val intent = try {
        withContext(Dispatchers.IO) { HostingRegistry.auditLogFile?.let { auditShareIntent(context, it) } }
    } catch (ignored: IOException) {
        null
    }
    intent?.let(context::startActivity)
    return intent != null
}
