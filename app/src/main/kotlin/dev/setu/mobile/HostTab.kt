package dev.setu.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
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
fun HostTab(actions: HostingActions, relayConfigured: Boolean, onFixDebugger: () -> Unit) {
    val context = LocalContext.current
    val policy by HostingRegistry.policyStatus.collectAsStateWithLifecycle()
    val connection by HostingRegistry.connectionState.collectAsStateWithLifecycle()
    val enrollmentToken = rememberEnrollmentToken()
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
                recheckPolicy = { HostingRegistry.refreshPolicy() },
            ),
        )
    } else {
        // Everything the view model reads once belongs in the key (#39).
        val hostViewModel = viewModel(key = "host-$managed-$relayConfigured") {
            HostViewModel(
                connectionState = HostingRegistry.connectionState,
                actions = actions,
                relayConfigured = relayConfigured,
                sessions = HostingRegistry.sessions,
                showPairingCode = !managed,
            )
        }
        HostScreen(hostViewModel, onFixDebugger = onFixDebugger)
    }
}

/** The EMM enrollment token, read again each time the person returns to the app. */
@Composable
fun rememberEnrollmentToken(): String? {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var token by remember { mutableStateOf(EnrollmentAckStore.currentEnrollmentToken(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                token = EnrollmentAckStore.currentEnrollmentToken(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return token
}
