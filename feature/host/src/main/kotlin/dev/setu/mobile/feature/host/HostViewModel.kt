package dev.setu.mobile.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.genadb.sdk.ConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil

interface HostingActions {
    fun start()
    fun stop()
    suspend fun pair(): String
}

data class HostUiState(
    val status: HostStatus,
    val deviceId: String?,
    val pairingCode: String?,
    val warning: String?,
    val canStart: Boolean,
    val canStop: Boolean,
    val message: HostMessage?,
)

enum class HostStatus { IDLE, STARTING, ONLINE, RECONNECTING, BLOCKED, POLICY_MISSING }

sealed interface HostMessage {
    data object NoRelay : HostMessage
    data object PairFailed : HostMessage
    data class RetryIn(val seconds: Long) : HostMessage
}

/** UI state only: all decisions come from the SDK state and the relay flag. */
class HostViewModel(
    private val connectionState: StateFlow<ConnectionState>,
    private val actions: HostingActions,
    private val relayConfigured: Boolean,
) : ViewModel() {
    private data class ConnectionEmission(val state: ConnectionState, val token: Any = Any())

    private data class PairFailure(val token: Any)

    private val emission = connectionState
        .map { ConnectionEmission(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ConnectionEmission(connectionState.value),
        )

    private val pairFailure = MutableStateFlow<PairFailure?>(null)

    val uiState: StateFlow<HostUiState> = combine(emission, pairFailure) { current, failure ->
        uiStateOf(
            current.state,
            messageFor(current.state, failureVisible = failure?.token === current.token),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = uiStateOf(connectionState.value, messageFor(connectionState.value, false)),
    )

    fun start() = actions.start()

    fun stop() = actions.stop()

    fun newCode() {
        viewModelScope.launch {
            try {
                // The displayed code always comes from Online.pairingCode (P03).
                actions.pair()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (expected: Exception) {
                pairFailure.value = PairFailure(emission.value.token)
            }
        }
    }

    private fun messageFor(state: ConnectionState, failureVisible: Boolean): HostMessage? = when {
        state is ConnectionState.Idle && !relayConfigured -> HostMessage.NoRelay
        state is ConnectionState.Reconnecting && state.retryInMs >= 0 -> retryMessage(state)
        failureVisible -> HostMessage.PairFailed
        else -> null
    }

    private fun retryMessage(state: ConnectionState.Reconnecting): HostMessage =
        HostMessage.RetryIn(ceil(state.retryInMs / MILLIS_PER_SECOND).toLong())

    private fun uiStateOf(state: ConnectionState, message: HostMessage?): HostUiState {
        val status = when (state) {
            ConnectionState.Idle -> HostStatus.IDLE
            ConnectionState.Starting -> HostStatus.STARTING
            is ConnectionState.Online -> HostStatus.ONLINE
            is ConnectionState.Reconnecting -> HostStatus.RECONNECTING
            is ConnectionState.Blocked -> HostStatus.BLOCKED
            is ConnectionState.PolicyMissing -> HostStatus.POLICY_MISSING
        }
        return HostUiState(
            status = status,
            deviceId = (state as? ConnectionState.Online)?.deviceId,
            pairingCode = (state as? ConnectionState.Online)?.pairingCode,
            warning = (state as? ConnectionState.Online)?.warning,
            canStart = status == HostStatus.IDLE && relayConfigured,
            canStop = status != HostStatus.IDLE,
            message = message,
        )
    }
}

private const val MILLIS_PER_SECOND = 1000.0
