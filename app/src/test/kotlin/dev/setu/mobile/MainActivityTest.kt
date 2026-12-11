package dev.setu.mobile

import android.content.Context
import android.content.RestrictionsManager
import android.os.Bundle
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.Mode
import dev.genadb.sdk.PolicyStatus
import dev.setu.mobile.feature.managed.EnrollmentAckStore
import dev.setu.mobile.service.FakeSetuHost
import dev.setu.mobile.service.HostingRegistry
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val host = FakeSetuHost()

    @After
    fun tearDown() = HostingRegistry.detach(host)

    // P01, phone: a fresh install shows Setu and no account, sign-in or approval UI.
    @Test
    fun p01ShowsSetuWithoutAccountOrApprovalUi() {
        compose.onNodeWithText("Setu").assertExists()

        listOf("Sign in", "Account", "Approve", "Email").forEach { forbidden ->
            compose.onAllNodes(hasText(forbidden, substring = true, ignoreCase = true))
                .assertCountEquals(0)
        }
    }

    // AT-09 / P07: a blocked corporate phone gets IT recovery copy, never solo hosting.
    @Test
    fun p07ManagedBlockedShowsItRecoveryInsteadOfSoloHosting() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val restrictions = Bundle().apply { putString("enroll_token", "enroll-1") }
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(restrictions)
        EnrollmentAckStore(context).acknowledge("enroll-1")
        host.connectionState.value = ConnectionState.Blocked("debugging disabled")
        host.policyStatus.value = PolicyStatus(mode = Mode.CORPORATE, managed = true)
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()

        compose.onNodeWithText("Debugging is restricted").assertExists()
        compose.onNodeWithText("Recheck IT policy").assertExists()
        compose.onAllNodesWithText("Start hosting").assertCountEquals(0)
        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)

        compose.onNodeWithText("Recheck IT policy").performClick()
        compose.waitForIdle()
        assertTrue("refreshPolicy" in host.calls)
        compose.onAllNodesWithText("Debugging is restricted").assertCountEquals(0)
        compose.onAllNodesWithText("Waiting for IT policy configuration").assertCountEquals(0)
        compose.onNodeWithText("Start hosting").assertExists()
    }

    @Test
    fun enrollmentTokenPresentWithSoloPolicyShowsNoPairingCode() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val restrictions = Bundle().apply { putString("enroll_token", "enroll-1") }
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(restrictions)
        val ack = EnrollmentAckStore(context)
        ack.acknowledge("enroll-1")
        host.policyStatus.value = PolicyStatus()
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()

        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)
        assertNull(compose.activity.hostViewModelForTest?.uiState?.value?.pairingCode)
    }

    // P10: the fix opens the guidance for this phone's setup path (A08).
    @Test
    fun p10FixAndroidDebuggerOpensThePrepareTab() {
        host.connectionState.value =
            ConnectionState.Online(deviceId = "dev-1", warning = "Wireless debugging unreachable: refused")
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()

        compose.onNodeWithText("Fix Android debugger").performClick()

        compose.onNodeWithText("Developer options").assertExists()
    }
}
