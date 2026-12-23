package dev.setu.mobile.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import dev.genadb.sdk.AuditEvent
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.Mode
import dev.genadb.sdk.PolicyStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DeviceAuditTest {
    @get:Rule
    val compose = createComposeRule()

    private val corporate = PolicyStatus(mode = Mode.CORPORATE, managed = true, auditEnabled = true)

    // P15, phone: every record is readable and nothing on the screen can change one.
    @Test
    fun p15ShowsTheRecordsReadOnly() {
        render(DeviceAuditUiState.Records(listOf(event(2, "session_start", mapOf("transport" to "lan")))))

        compose.onNodeWithText("2 · session_start").assertExists()
        compose.onNodeWithText("transport: lan").assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    // P15, phone: integrity is checked with `setu audit verify`, never claimed here.
    @Test
    fun p15NeverClaimsTheLogIsVerified() {
        render(DeviceAuditUiState.Records(listOf(event(1, "agent_start"))))

        compose.onAllNodesWithText("Verified", substring = true, ignoreCase = true).assertCountEquals(0)
        compose.onNodeWithText("setu audit verify", substring = true).assertExists()
    }

    @Test
    fun p15ExportIsOfferedAndReportsAFailure() {
        var exports = 0
        render(DeviceAuditUiState.Records(emptyList()), exportFailed = true, onExport = { exports++ })

        compose.onNodeWithText("Export audit log").performClick()

        assertEquals(1, exports)
        compose.onNodeWithText("Couldn't export the audit log. Try again.").assertExists()
    }

    @Test
    fun p15AllTwoHundredRecordsCanBeReached() {
        render(DeviceAuditUiState.Records((200L downTo 1L).map { event(it, "record") }))

        compose.onNodeWithTag("auditRecords").performScrollToNode(hasText("1 · record"))
        compose.onNodeWithText("1 · record").assertExists()
    }

    @Test
    fun thereIsNothingToExportWithoutALog() {
        render(DeviceAuditUiState.Off)

        compose.onNodeWithText("Setu keeps no audit log on this phone in Solo.").assertExists()
        compose.onAllNodesWithText("Export audit log").assertCountEquals(0)
    }

    @Test
    fun theNewestRecordComesFirst() {
        val events = listOf(event(1, "agent_start"), event(2, "session_start"))

        val state = deviceAuditUiState(corporate, ConnectionState.Starting, events)

        assertEquals(DeviceAuditUiState.Records(events.reversed()), state)
    }

    @Test
    fun soloAndNotHostingAreToldApart() {
        assertEquals(
            DeviceAuditUiState.NotHosting,
            deviceAuditUiState(PolicyStatus(), ConnectionState.Idle, emptyList()),
        )
        assertEquals(
            DeviceAuditUiState.Off,
            deviceAuditUiState(PolicyStatus(), ConnectionState.Online("dev-1"), emptyList()),
        )
    }

    private fun event(seq: Long, type: String, fields: Map<String, String> = emptyMap()) =
        AuditEvent(seq, "2026-12-23T04:41:00Z", type, "dev-1", fields, "hash-$seq", "hash-${seq - 1}")

    private fun render(
        state: DeviceAuditUiState,
        exportFailed: Boolean = false,
        onExport: () -> Unit = {},
    ) {
        compose.setContent {
            MaterialTheme { DeviceAuditContent(state, exportFailed, onExport, onBack = {}) }
        }
    }
}
