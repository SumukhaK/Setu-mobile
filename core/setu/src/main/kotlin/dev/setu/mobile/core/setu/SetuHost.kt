package dev.setu.mobile.core.setu

import dev.genadb.sdk.AuditEvent
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.DeviceSession
import dev.genadb.sdk.PolicyStatus
import dev.genadb.sdk.SetuConfig
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * The only seam between the app and the Setu SDK (AD-7). Exposes SDK model
 * types directly; add mappers or domain models only when a feature needs them.
 */
interface SetuHost {
    val connectionState: StateFlow<ConnectionState>
    val policyStatus: StateFlow<PolicyStatus>
    val sessions: StateFlow<List<DeviceSession>>

    /** The last 200 audit records since this host was created, oldest first. */
    val recentAuditEvents: StateFlow<List<AuditEvent>>

    /** The audit log that `setu audit verify` reads; null while auditing is off. */
    val auditLogFile: File?

    /** A null [config] reuses the last one, matching the SDK. */
    fun start(config: SetuConfig? = null)

    fun stop()

    /** Asks the agent for a fresh code; the returned string is not displayed. */
    suspend fun pair(timeoutMs: Long = 30_000): String

    /** Ends one connected desktop; false when the id is unknown or nothing is attached. */
    fun endSession(id: String): Boolean

    fun refreshPolicy(): PolicyStatus
}
