package dev.setu.mobile.feature.managed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.Mode
import dev.genadb.sdk.PolicyStatus

const val DEFAULT_MANAGED_ORGANIZATION = "your organization"

/** What the managed gate should show next; null means the normal host screen applies. */
sealed interface ManagedUiState {
    val organization: String

    data class Transition(override val organization: String) : ManagedUiState

    data class Waiting(
        override val organization: String,
        val missing: ManagedMissing,
    ) : ManagedUiState

    data class Blocked(
        override val organization: String,
        val reason: String?,
    ) : ManagedUiState
}

enum class ManagedMissing { ENROLLMENT_TOKEN, POLICY }

/** User intents. */
data class ManagedActions(
    val acknowledge: () -> Unit = {},
    val recheckPolicy: () -> Unit = {},
)

/**
 * The managed gate, in the prototype's order: blocked, first-enrollment
 * transition, then waiting for IT. It returns null for Solo devices and for an
 * acknowledged, fully configured corporate device (the normal host screen
 * applies there, with the pairing code suppressed by the caller).
 */
fun isManagedDevice(
    policyStatus: PolicyStatus,
    connectionState: ConnectionState,
    enrollmentToken: String?,
): Boolean {
    val reported = (connectionState as? ConnectionState.PolicyMissing)?.missing ?: policyStatus.missing
    return reported != null ||
        policyStatus.mode == Mode.CORPORATE ||
        policyStatus.managed ||
        !enrollmentToken.isNullOrBlank()
}

fun managedUiState(
    policyStatus: PolicyStatus,
    connectionState: ConnectionState,
    enrollmentToken: String?,
    ackStore: EnrollmentAckStore,
    organization: String = DEFAULT_MANAGED_ORGANIZATION,
): ManagedUiState? {
    val blocked = connectionState as? ConnectionState.Blocked
    val reported = (connectionState as? ConnectionState.PolicyMissing)?.missing ?: policyStatus.missing
    val managed = isManagedDevice(policyStatus, connectionState, enrollmentToken)
    val missing = reported ?: EnrollmentAckStore.ENROLLMENT_TOKEN_RESTRICTION
        .takeIf { managed && enrollmentToken.isNullOrBlank() }
    return when {
        blocked != null && managed -> ManagedUiState.Blocked(organization, blocked.reason)
        !managed -> null
        !enrollmentToken.isNullOrBlank() && ackStore.shouldShowTransition(enrollmentToken) ->
            ManagedUiState.Transition(organization)
        missing != null -> ManagedUiState.Waiting(organization, missingKind(missing, enrollmentToken))
        else -> null
    }
}

@Composable
fun ManagedContent(state: ManagedUiState, actions: ManagedActions = ManagedActions()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state) {
            is ManagedUiState.Transition -> TransitionContent(state, actions.acknowledge)
            is ManagedUiState.Waiting -> WaitingContent(state, actions.recheckPolicy)
            is ManagedUiState.Blocked -> BlockedContent(state, actions.recheckPolicy)
        }
    }
}

@Composable
private fun TransitionContent(state: ManagedUiState.Transition, onAcknowledge: () -> Unit) {
    Heading(
        title = stringResource(R.string.managed_transition_title),
        detail = if (state.organization == DEFAULT_MANAGED_ORGANIZATION) {
            stringResource(R.string.managed_transition_detail_unnamed)
        } else {
            stringResource(R.string.managed_transition_detail, state.organization)
        },
        label = stringResource(R.string.managed_transition_label),
    )
    Text(text = stringResource(R.string.managed_transition_device), style = MaterialTheme.typography.titleMedium)
    Text(text = stringResource(R.string.managed_transition_how), style = MaterialTheme.typography.titleMedium)
    Text(text = stringResource(R.string.managed_transition_how_detail))
    Button(onClick = onAcknowledge) { Text(stringResource(R.string.managed_transition_ack)) }
}

@Composable
private fun WaitingContent(state: ManagedUiState.Waiting, onRecheck: () -> Unit) {
    Heading(
        title = stringResource(R.string.managed_waiting_title),
        detail = stringResource(R.string.managed_waiting_detail, state.organization),
        label = stringResource(R.string.managed_waiting_label),
    )
    Text(text = stringResource(R.string.managed_waiting_device), style = MaterialTheme.typography.titleMedium)
    Text(
        text = stringResource(
            R.string.managed_waiting_missing,
            stringResource(
                when (state.missing) {
                    ManagedMissing.ENROLLMENT_TOKEN -> R.string.managed_missing_enrollment_token
                    ManagedMissing.POLICY -> R.string.managed_missing_policy
                },
            ),
        ),
    )
    Text(text = stringResource(R.string.managed_waiting_hosting))
    Text(text = stringResource(R.string.managed_waiting_notice))
    Button(onClick = onRecheck) { Text(stringResource(R.string.managed_recheck)) }
}

@Composable
private fun BlockedContent(state: ManagedUiState.Blocked, onRecheck: () -> Unit) {
    Heading(
        title = stringResource(R.string.managed_blocked_title),
        detail = stringResource(R.string.managed_blocked_detail),
        label = stringResource(R.string.managed_blocked_label),
    )
    Text(text = stringResource(R.string.managed_blocked_device), style = MaterialTheme.typography.titleMedium)
    state.reason?.takeIf { it.isNotBlank() }?.let { Text(text = it) }
    Text(text = stringResource(R.string.managed_blocked_notice))
    Button(onClick = onRecheck) { Text(stringResource(R.string.managed_recheck)) }
}

@Composable
private fun Heading(title: String, detail: String, label: String) {
    Text(text = label, style = MaterialTheme.typography.labelMedium)
    Text(text = title, style = MaterialTheme.typography.headlineSmall)
    Text(text = detail)
}

private fun missingKind(missing: String, enrollmentToken: String?): ManagedMissing = when {
    missing == EnrollmentAckStore.ENROLLMENT_TOKEN_RESTRICTION -> ManagedMissing.ENROLLMENT_TOKEN
    missing == POLICY_JSON -> ManagedMissing.POLICY
    enrollmentToken.isNullOrBlank() -> ManagedMissing.ENROLLMENT_TOKEN
    else -> ManagedMissing.POLICY
}

private const val POLICY_JSON = "policy_json"
