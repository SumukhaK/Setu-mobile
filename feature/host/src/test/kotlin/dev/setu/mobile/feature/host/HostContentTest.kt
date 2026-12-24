package dev.setu.mobile.feature.host

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.genadb.sdk.DeviceSession
import dev.genadb.sdk.PathState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HostContentTest {
    @get:Rule
    val compose = createComposeRule()

    // P17: Stop hosting is available while hosting or reconnecting, not while idle.
    @Test
    fun p17StopHostingIsAvailableWhenHosting() {
        render(state(HostStatus.ONLINE, deviceId = "dev-1"))

        compose.onNodeWithText("Stop hosting").assertExists()
    }

    @Test
    fun p17StopHostingIsAvailableWhenReconnecting() {
        render(state(HostStatus.RECONNECTING))

        compose.onNodeWithText("Stop hosting").assertExists()
    }

    @Test
    fun p17StopHostingIsAbsentWhenIdle() {
        render(state(HostStatus.IDLE))

        compose.onAllNodesWithText("Stop hosting").assertCountEquals(0)
    }

    @Test
    fun p17StopHostingCallsOnStop() {
        var stops = 0
        render(state(HostStatus.ONLINE, deviceId = "dev-1"), onStop = { stops++ })

        compose.onNodeWithText("Stop hosting").performClick()

        assertEquals(1, stops)
    }

    // P06: with notifications blocked, the page says where to stop hosting.
    @Test
    fun p06HostingWithNotificationsOffSaysWhereToStop() {
        render(state(HostStatus.ONLINE, deviceId = "dev-1").copy(notificationsOff = true))

        compose.onNodeWithText("Notifications are off.", substring = true).assertExists()
    }

    @Test
    fun p06IdleWithNotificationsOffShowsNoNotice() {
        render(state(HostStatus.IDLE).copy(notificationsOff = true))

        compose.onAllNodesWithText("Notifications are off.", substring = true).assertCountEquals(0)
    }

    // P01 / P03: the code is shown, with no control to renew it.
    @Test
    fun p03OnlineWithCodeShowsItWithoutARenewalControl() {
        render(state(HostStatus.ONLINE, deviceId = "dev-1", pairingCode = "1234-567890"))

        compose.onNodeWithText("1234-567890").assertExists()
        compose.onNodeWithText("Setu code: read it to the developer").assertExists()
        compose.onAllNodesWithText("New code").assertCountEquals(0)
    }

    @Test
    fun p03OnlineWithoutCodeHidesTheCode() {
        render(state(HostStatus.ONLINE, deviceId = "dev-1"))

        compose.onAllNodesWithText("Setu code: read it to the developer").assertCountEquals(0)
    }

    // AT-06: retryInMs = -1 gives no countdown text.
    @Test
    fun p10ReconnectingWithoutMessageShowsNoCountdown() {
        render(state(HostStatus.RECONNECTING))

        compose.onAllNodesWithText("Retrying in", substring = true).assertCountEquals(0)
    }

    // AT-06: NoRelay explains the disabled start action.
    @Test
    fun p10NoRelayShowsMessageAndDisablesStart() {
        render(state(HostStatus.IDLE, message = HostMessage.NoRelay))

        compose.onNodeWithText("No relay is set. Add one in Settings.").assertExists()
        compose.onNodeWithText("Start hosting").assertIsNotEnabled()
    }

    // P01/P05: the host screen never asks for a code via a text field.
    @Test
    fun p01IdleHasNoTextField() {
        render(state(HostStatus.IDLE))

        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun p03OnlineWithCodeHasNoTextField() {
        render(state(HostStatus.ONLINE, deviceId = "dev-1", pairingCode = "1234-567890"))

        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    // AT-07 / P10: unverified label, transport, path and End.
    @Test
    fun p10SessionsShowUnverifiedLabelTransportPathAndEnd() {
        var ended: String? = null
        val session = DeviceSession("s1", "alice", "lan", "adb", 0, PathState.UP)
        render(
            state(HostStatus.ONLINE, deviceId = "dev-1", sessionRows = SessionRows(listOf(session))),
            onEndSession = { ended = it },
        )

        compose.onNodeWithText("Connected as (unverified): alice").assertExists()
        compose.onNodeWithText("Transport: lan").assertExists()
        compose.onNodeWithText("Path: up").assertExists()
        compose.onNodeWithText("End session").performScrollTo().performClick()

        assertEquals("s1", ended)
    }

    // AT-07 / P22: a blank label falls back, never a verified identity.
    @Test
    fun p22BlankLabelFallsBack() {
        render(
            state(
                HostStatus.ONLINE,
                sessionRows = SessionRows(
                    listOf(DeviceSession("s1", "", "lan", "adb", 0, PathState.UP)),
                ),
            ),
        )

        compose.onNodeWithText("Connected as (unverified): Unnamed computer").assertExists()
    }

    // AT-07 / P22: a blank transport is unknown, not "Unnamed computer".
    @Test
    fun p22BlankTransportIsUnknownNotTheNameFallback() {
        render(
            state(
                HostStatus.ONLINE,
                sessionRows = SessionRows(
                    listOf(DeviceSession("s1", "alice", "", "adb", 0, PathState.UP)),
                ),
            ),
        )

        compose.onNodeWithText("Transport: unknown").assertExists()
        compose.onAllNodesWithText("Transport: Unnamed computer").assertCountEquals(0)
    }

    // AT-07 / P10: many sessions and the code can all be scrolled into view.
    @Test
    fun p10ManySessionsAndTheCodeAreReachable() {
        val sessions = (0 until 25).map { index ->
            DeviceSession("s$index", "desk-$index", "lan", "adb", 0, PathState.UP)
        }
        render(
            state(
                HostStatus.ONLINE,
                deviceId = "dev-1",
                pairingCode = "1234-567890",
                sessionRows = SessionRows(sessions),
            ),
        )

        compose.onNodeWithText("Connected as (unverified): desk-24").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1234-567890").performScrollTo().assertIsDisplayed()
    }

    // #38: held sideways, every button on the page can be scrolled into view and pressed.
    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun landscapeReachesEveryButton() {
        val pressed = mutableListOf<String>()
        val session = DeviceSession("s1", "alice", "lan", "adb", 0, PathState.UP)
        render(
            state(
                HostStatus.ONLINE,
                deviceId = "dev-1",
                pairingCode = "1234-567890",
                sessionRows = SessionRows(listOf(session)),
            ),
            onStop = { pressed += "stop" },
            onEndSession = { pressed += it },
        )

        listOf("Stop hosting", "End session").forEach { button ->
            compose.onNodeWithText(button).performScrollTo().assertIsDisplayed().performClick()
        }

        assertEquals(listOf("stop", "s1"), pressed)
    }

    // AT-07 / P14: DOWN and LOST are distinct row states.
    @Test
    fun p14PathDownAndLostAreShown() {
        render(
            state(
                HostStatus.ONLINE,
                sessionRows = SessionRows(
                    listOf(
                        DeviceSession("s1", "alice", "lan", "adb", 0, PathState.DOWN),
                        DeviceSession("s2", "bob", "relay", "adb", 0, PathState.LOST),
                    ),
                ),
            ),
        )

        compose.onNodeWithText("Path: reconnecting").assertExists()
        compose.onNodeWithText("Path: lost").assertExists()
    }

    // AT-07 / P10: Ending… is disabled until the snapshot drops the row.
    @Test
    fun p10EndingDisablesTheButton() {
        val session = DeviceSession("s1", "alice", "lan", "adb", 0, PathState.UP)
        render(
            state(
                HostStatus.ONLINE,
                sessionRows = SessionRows(listOf(session), setOf("s1")),
            ),
        )

        compose.onNodeWithText("Ending…").assertIsNotEnabled()
    }

    // AT-07: the list is only on the ONLINE host screen.
    @Test
    fun p10IdleHidesSessions() {
        render(
            state(
                HostStatus.IDLE,
                sessionRows = SessionRows(
                    listOf(DeviceSession("s1", "alice", "lan", "adb", 0, PathState.UP)),
                ),
            ),
        )

        compose.onAllNodesWithText("Connected desktops").assertCountEquals(0)
    }

    private fun render(
        state: HostUiState,
        onStart: () -> Unit = {},
        onStop: () -> Unit = {},
        onEndSession: (String) -> Unit = {},
    ) {
        compose.setContent {
            MaterialTheme {
                HostContent(
                    state,
                    HostContentActions(onStart, onStop, onEndSession),
                )
            }
        }
    }

    private data class SessionRows(
        val sessions: List<DeviceSession> = emptyList(),
        val endingIds: Set<String> = emptySet(),
    )

    private fun state(
        status: HostStatus,
        deviceId: String? = null,
        pairingCode: String? = null,
        message: HostMessage? = null,
        sessionRows: SessionRows = SessionRows(),
    ): HostUiState = HostUiState(
        status = status,
        deviceId = deviceId,
        pairingCode = pairingCode,
        warning = null,
        canStart = status == HostStatus.IDLE && message !is HostMessage.NoRelay,
        canStop = status != HostStatus.IDLE,
        message = message,
        sessions = sessionRows.sessions,
        endingIds = sessionRows.endingIds,
    )
}
