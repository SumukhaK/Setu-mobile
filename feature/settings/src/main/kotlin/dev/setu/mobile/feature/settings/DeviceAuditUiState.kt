package dev.setu.mobile.feature.settings

import dev.genadb.sdk.AuditEvent
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.PolicyStatus

/** What this phone can show about its own audit log. */
sealed interface DeviceAuditUiState {
    /** The SDK reports audit records only while this app is hosting. */
    data object NotHosting : DeviceAuditUiState

    /** Hosting without an audit log, which is the SDK's default in Solo. */
    data object Off : DeviceAuditUiState

    /** Newest record first. */
    data class Records(val events: List<AuditEvent>) : DeviceAuditUiState
}

fun deviceAuditUiState(
    policyStatus: PolicyStatus,
    connectionState: ConnectionState,
    events: List<AuditEvent>,
): DeviceAuditUiState = when {
    policyStatus.auditEnabled -> DeviceAuditUiState.Records(events.asReversed())
    connectionState is ConnectionState.Idle -> DeviceAuditUiState.NotHosting
    else -> DeviceAuditUiState.Off
}
