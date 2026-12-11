package dev.setu.mobile.feature.managed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/** User intents plus the organization name used in copy. */
data class ManagedActions(
    val organization: String = DEFAULT_MANAGED_ORGANIZATION,
    val acknowledge: () -> Unit = {},
    val recheckPolicy: () -> Unit = {},
)

/**
 * The managed gate, in the prototype's order: blocked, first-enrollment
 * transition, then waiting for IT. It returns null for Solo devices and for an
 * acknowledged, fully configured corporate device (the normal host screen
 * applies there, with the pairing code suppressed by the caller).
 */
fun managedUiState(
    policyStatus: PolicyStatus,
    connectionState: ConnectionState,
    enrollmentToken: String?,
    ackStore: EnrollmentAckStore,
    organization: String = DEFAULT_MANAGED_ORGANIZATION,
): ManagedUiState? {
    val blocked = connectionState as? ConnectionState.Blocked
    val reported = (connectionState as? ConnectionState.PolicyMissing)?.missing ?: policyStatus.missing
    val managed = reported != null ||
        policyStatus.mode == Mode.CORPORATE ||
        policyStatus.managed ||
        !enrollmentToken.isNullOrBlank()
    val missing = reported ?: EnrollmentAckStore.ENROLLMENT_TOKEN_RESTRICTION
        .takeIf { enrollmentToken.isNullOrBlank() }
    return when {
        blocked != null -> ManagedUiState.Blocked(organization, blocked.reason)
        !managed -> null
        !enrollmentToken.isNullOrBlank() && ackStore.shouldShowTransition(enrollmentToken) ->
            ManagedUiState.Transition(organization)
        missing != null -> ManagedUiState.Waiting(organization, missingKind(missing, enrollmentToken))
        else -> null
    }
}

@Composable
fun ManagedScreen(
    policyStatus: PolicyStatus,
    connectionState: ConnectionState,
    enrollmentToken: String?,
    ackStore: EnrollmentAckStore,
    actions: ManagedActions = ManagedActions(),
) {
    var acknowledgment by remember(enrollmentToken) { mutableIntStateOf(0) }
    val state = remember(policyStatus, connectionState, enrollmentToken, acknowledgment) {
        managedUiState(policyStatus, connectionState, enrollmentToken, ackStore, actions.organization)
    }
    state?.let { current ->
        ManagedContent(
            state = current,
            actions = actions.copy(
                acknowledge = {
                    enrollmentToken?.let(ackStore::acknowledge)
                    acknowledgment++
                    actions.acknowledge()
                },
            ),
        )
    }
}

@Composable
fun ManagedContent(state: ManagedUiState, actions: ManagedActions = ManagedActions()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state) {
            is ManagedUiState.Transition -> TransitionContent(state, actions.acknowledge)
            is ManagedUiState.Waiting -> WaitingContent(state, actions.recheckPolicy)
            is ManagedUiState.Blocked -> BlockedContent(actions.recheckPolicy)
        }
    }
}

@Composable
private fun TransitionContent(state: ManagedUiState.Transition, onAcknowledge: () -> Unit) {
    Heading(
        title = stringResource(R.string.managed_transition_title),
        detail = stringResource(R.string.managed_transition_detail, state.organization),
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
private fun BlockedContent(onRecheck: () -> Unit) {
    Heading(
        title = stringResource(R.string.managed_blocked_title),
        detail = stringResource(R.string.managed_blocked_detail),
        label = stringResource(R.string.managed_blocked_label),
    )
    Text(text = stringResource(R.string.managed_blocked_device), style = MaterialTheme.typography.titleMedium)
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
