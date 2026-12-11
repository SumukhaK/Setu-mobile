package dev.setu.mobile.feature.host

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dev.genadb.sdk.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdbdRecoveryTest {
    @get:Rule
    val compose = createComposeRule()

    private val connection = MutableStateFlow<ConnectionState>(ConnectionState.Idle)

    // P10: the host stays online and explains why ADB cannot attach.
    @Test
    fun p10AdbdUnreachableExplainsTheProblemAndOffersTheFix() {
        render(online(warning = UNREACHABLE))

        compose.onNodeWithText("Hosting").assertExists()
        compose.onNodeWithText("ADB can't attach", substring = true).assertExists()
        compose.onNodeWithText("Fix Android debugger").assertExists()
    }

    // On a phone the raw text repeats the guidance and pushes the desktops list off screen.
    @Test
    fun p10GuidanceReplacesTheRawSdkWarning() {
        render(online(warning = UNREACHABLE))

        compose.onAllNodesWithText("Hosting warning", substring = true).assertCountEquals(0)
    }

    // P10: the warning wins over an endpoint the agent found earlier (same rule as readiness()).
    @Test
    fun p10WarningWinsOverAStaleEndpoint() {
        render(online(warning = UNREACHABLE, adbdEndpoint = "127.0.0.1:5555"))

        compose.onNodeWithText("Fix Android debugger").assertExists()
        compose.onAllNodesWithText("Debugger last seen at 127.0.0.1:5555").assertCountEquals(0)
    }

    // P10: recovery needs no action in the app once the SDK reports an endpoint.
    @Test
    fun p10GuidanceClearsWhenTheAgentReachesAdbd() {
        render(online(warning = UNREACHABLE))

        connection.value = online(adbdEndpoint = "192.168.1.20:37123")

        compose.onNodeWithText("Debugger last seen at 192.168.1.20:37123").assertExists()
        compose.onAllNodesWithText("Fix Android debugger").assertCountEquals(0)
    }

    @Test
    fun p10OtherWarningsDoNotOfferTheDebuggerFix() {
        render(online(warning = "relay_slow"))

        compose.onNodeWithText("Hosting warning: relay_slow").assertExists()
        compose.onAllNodesWithText("Fix Android debugger").assertCountEquals(0)
    }

    // P05 phone half: recovery never asks for the system code.
    @Test
    fun p05RecoveryHasNoTextField() {
        render(online(warning = UNREACHABLE))

        compose.onNodeWithText("Fix Android debugger").assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    private fun online(warning: String? = null, adbdEndpoint: String? = null) =
        ConnectionState.Online(deviceId = "dev-1", adbdEndpoint = adbdEndpoint, warning = warning)

    private fun render(state: ConnectionState) {
        connection.value = state
        val viewModel = HostViewModel(connection, NoActions, relayConfigured = true)
        compose.setContent { MaterialTheme { HostScreen(viewModel, onFixDebugger = {}) } }
    }

    private companion object {
        // Seen on a POCO F1 (Android 10) with SDK 1.1.0.
        const val UNREACHABLE =
            "Wireless debugging unreachable: no _adb-tls-connect._tcp service found (is Wireless debugging on?)"
    }

    private object NoActions : HostingActions {
        override fun start() = Unit
        override fun stop() = Unit
        override suspend fun pair(): String = ""
        override fun endSession(id: String): Boolean = false
    }
}
