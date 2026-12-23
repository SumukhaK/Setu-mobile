package dev.setu.mobile.service

import dev.genadb.sdk.AuditEvent
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.DeviceSession
import dev.genadb.sdk.PolicyStatus
import dev.setu.mobile.core.setu.SetuHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.io.File

/**
 * Process-wide access to the attached host's state (AD-15). Only HostingService
 * attaches and detaches; the UI reads [connectionState] and calls [pair].
 * Never call SetuManager.getInstance from the UI: it creates a second instance.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object HostingRegistry {
    private val attached = MutableStateFlow<SetuHost?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(ExperimentalCoroutinesApi::class)
    val connectionState: StateFlow<ConnectionState> = attached
        .flatMapLatest { it?.connectionState ?: flowOf(ConnectionState.Idle) }
        .stateIn(scope, SharingStarted.Eagerly, ConnectionState.Idle)

    val policyStatus: StateFlow<PolicyStatus> = attached
        .flatMapLatest { it?.policyStatus ?: flowOf(PolicyStatus()) }
        .stateIn(scope, SharingStarted.Eagerly, PolicyStatus())

    val sessions: StateFlow<List<DeviceSession>> = attached
        .flatMapLatest { it?.sessions ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val recentAuditEvents: StateFlow<List<AuditEvent>> = attached
        .flatMapLatest { it?.recentAuditEvents ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Null while nothing is hosting or auditing is off. */
    val auditLogFile: File? get() = attached.value?.auditLogFile

    suspend fun pair(): String = attached.value?.pair() ?: error("not hosting")

    fun endSession(id: String): Boolean = attached.value?.endSession(id) ?: false

    fun refreshPolicy(): PolicyStatus = attached.value?.refreshPolicy() ?: PolicyStatus()

    internal fun attach(host: SetuHost) {
        attached.value = host
    }

    internal fun detach(host: SetuHost) {
        if (attached.value === host) attached.value = null
    }
}
