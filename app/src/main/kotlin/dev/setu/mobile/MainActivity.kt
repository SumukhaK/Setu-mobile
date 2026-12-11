package dev.setu.mobile

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import dev.setu.mobile.feature.setup.AndroidDeviceProbe
import dev.setu.mobile.feature.setup.SetupScreen
import dev.setu.mobile.feature.setup.SetupViewModel
import dev.setu.mobile.service.HostingRegistry
import dev.setu.mobile.service.HostingService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val actions = ActivityHostingActions(applicationContext)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(text = "Setu")
                        var tab by rememberSaveable { mutableIntStateOf(PREPARE_TAB) }
                        TabRow(selectedTabIndex = tab) {
                            Tab(
                                selected = tab == PREPARE_TAB,
                                onClick = { tab = PREPARE_TAB },
                                text = { Text("Prepare") },
                            )
                            Tab(selected = tab == HOST_TAB, onClick = { tab = HOST_TAB }, text = { Text("Host") })
                        }
                        when (tab) {
                            PREPARE_TAB -> {
                                val setupViewModel = viewModel {
                                    SetupViewModel(
                                        probe = AndroidDeviceProbe(applicationContext),
                                        // Placeholder until AT-09 supplies the EMM policy (AD-12).
                                        usbFallbackAllowed = true,
                                        connectionState = HostingRegistry.connectionState,
                                    )
                                }
                                SetupScreen(setupViewModel)
                            }
                            HOST_TAB -> HostTab(actions = actions, onFixDebugger = { tab = PREPARE_TAB })
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun HostTab(actions: HostingActions, onFixDebugger: () -> Unit) {
        val policy by HostingRegistry.policyStatus.collectAsStateWithLifecycle()
        val connection by HostingRegistry.connectionState.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current
        var enrollmentToken by remember {
            mutableStateOf(EnrollmentAckStore.currentEnrollmentToken(applicationContext))
        }
        DisposableEffect(lifecycleOwner) {
            val observer = object : DefaultLifecycleObserver {
                override fun onResume(owner: LifecycleOwner) {
                    enrollmentToken = EnrollmentAckStore.currentEnrollmentToken(applicationContext)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val ackStore = remember { EnrollmentAckStore(applicationContext) }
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
            val hostViewModel = viewModel(key = "host-${policy.mode}-${policy.managed}") {
                HostViewModel(
                    connectionState = HostingRegistry.connectionState,
                    actions = actions,
                    relayConfigured = BuildConfig.SETU_RELAY_URL.isNotBlank(),
                    sessions = HostingRegistry.sessions,
                    showPairingCode = !managed,
                )
            }
            HostScreen(hostViewModel, onFixDebugger = onFixDebugger)
        }
    }

    private companion object {
        const val PREPARE_TAB = 0
        const val HOST_TAB = 1
    }
}

/** The app-side adapter for the feature's ports; only HostingService starts or stops the SDK (AD-1). */
private class ActivityHostingActions(private val context: Context) : HostingActions {
    override fun start() = HostingService.start(context, BuildConfig.SETU_RELAY_URL)

    override fun stop() = HostingService.stop(context)

    override suspend fun pair(): String = HostingRegistry.pair()

    override fun endSession(id: String): Boolean = HostingRegistry.endSession(id)
}
