package dev.setu.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.setu.mobile.feature.host.HostScreen
import dev.setu.mobile.feature.host.HostViewModel
import dev.setu.mobile.feature.host.HostingActions
import dev.setu.mobile.feature.managed.EnrollmentAckStore
import dev.setu.mobile.feature.managed.ManagedActions
import dev.setu.mobile.feature.managed.ManagedContent
import dev.setu.mobile.feature.managed.isManagedDevice
import dev.setu.mobile.feature.managed.managedUiState
import dev.setu.mobile.service.HostingRegistry

/** The managed gate, or the host screen when the gate has nothing to show. */
@Composable
fun HostTab(actions: HostingActions, relayStore: RelayStore, onFixDebugger: () -> Unit) {
    val context = LocalContext.current
    val reportedPolicy by HostingRegistry.policyStatus.collectAsStateWithLifecycle()
    val connection by HostingRegistry.connectionState.collectAsStateWithLifecycle()
    var restrictions by rememberManagedRestrictions()
    val enrollmentToken = restrictions.enrollmentToken
    val policy = restrictions.applyTo(reportedPolicy)
    val customRelay by relayStore.custom.collectAsStateWithLifecycle()
    val canReachRelay = restrictions.hasRelay ||
        relayStore.effective(restrictions.managed, customRelay).isNotBlank()
    val ackStore = remember { EnrollmentAckStore(context) }
    var acknowledgment by remember { mutableIntStateOf(0) }
    val managed = isManagedDevice(policy, connection, enrollmentToken)
    val managedState = remember(policy, connection, enrollmentToken, acknowledgment) {
        managedUiState(policy, connection, enrollmentToken, ackStore)
    }
    if (managedState != null) {
        ManagedContent(
            state = managedState,
            actions = ManagedActions(
                acknowledge = {
                    enrollmentToken?.let(ackStore::acknowledge)
                    acknowledgment++
                },
                recheckPolicy = {
                    restrictions = ManagedRestrictions.read(context)
                    HostingRegistry.refreshPolicy()
                },
            ),
        )
    } else {
        // Everything the view model reads once belongs in the key (#39).
        val hostViewModel = viewModel(key = "host-$managed-$canReachRelay") {
            HostViewModel(
                connectionState = HostingRegistry.connectionState,
                actions = actions,
                relayConfigured = canReachRelay,
                sessions = HostingRegistry.sessions,
                showPairingCode = !managed,
            )
        }
        HostScreen(hostViewModel, notificationsOff = notificationsOff(), onFixDebugger = onFixDebugger)
    }
}

/** Read again each time the person returns, because Android Settings can change it. */
@Composable
private fun notificationsOff(): Boolean {
    val context = LocalContext.current
    var off by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        off = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    return off
}
