package dev.setu.mobile

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.RestrictionsManager
import android.os.Bundle
import android.provider.Settings
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.genadb.sdk.AuditEvent
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.Mode
import dev.genadb.sdk.PolicyStatus
import dev.setu.mobile.feature.managed.EnrollmentAckStore
import dev.setu.mobile.service.FakeSetuHost
import dev.setu.mobile.service.HostingRegistry
import dev.setu.mobile.service.HostingService
import org.junit.After
import org.junit.Assert.assertEquals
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

        compose.onNodeWithText("Recheck IT policy").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue("refreshPolicy" in host.calls)
        // FakeSetuHost.refreshPolicy() also resets the fake's connection state, so
        // asserting that "Start hosting" appears afterwards would only prove the
        // fake recovers. This test proves the button calls refreshPolicy, not real
        // SDK recovery.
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
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    // AT-09: a configured corporate device falls through to the host screen but still hides the code.
    @Test
    fun configuredCorporateDeviceFallsThroughToHostAndHidesTheCode() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val restrictions = Bundle().apply { putString("enroll_token", "enroll-1") }
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(restrictions)
        EnrollmentAckStore(context).acknowledge("enroll-1")
        host.policyStatus.value = PolicyStatus(mode = Mode.CORPORATE, managed = true)
        host.connectionState.value =
            ConnectionState.Online(deviceId = "dev-1", pairingCode = "1234-567890")
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()

        compose.onNodeWithText("Hosting").assertExists()
        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)
    }

    // AT-09: a changed EMM restriction is honored on resume without recreating the activity.
    @Test
    fun enrollmentTokenAddedOnResumeUpdatesManagedGate() {
        val context: Context = ApplicationProvider.getApplicationContext()
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(Bundle())
        host.policyStatus.value = PolicyStatus()
        host.connectionState.value =
            ConnectionState.Online(deviceId = "dev-1", pairingCode = "1234-567890")
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()
        compose.onNodeWithText("Setu code", substring = true).assertExists()

        val restrictions = Bundle().apply { putString("enroll_token", "enroll-2") }
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(restrictions)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        compose.onNodeWithText("Your organization now manages this device").assertExists()
        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)
    }

    // AT-09: removing the EMM restriction re-enables the pairing code on resume.
    @Test
    fun enrollmentTokenRemovedOnResumeRestoresPairingCode() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val restrictions = Bundle().apply { putString("enroll_token", "enroll-1") }
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(restrictions)
        EnrollmentAckStore(context).acknowledge("enroll-1")
        host.policyStatus.value = PolicyStatus()
        host.connectionState.value =
            ConnectionState.Online(deviceId = "dev-1", pairingCode = "1234-567890")
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()
        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)

        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(Bundle())
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        compose.onNodeWithText("Setu code", substring = true).assertExists()
    }

    // AT-09: acknowledging the transition falls through to the host screen but still hides the code.
    @Test
    fun acknowledgingTransitionFallsThroughToHostStillHidesTheCode() {
        val context: Context = ApplicationProvider.getApplicationContext()
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(Bundle())
        host.policyStatus.value = PolicyStatus()
        host.connectionState.value =
            ConnectionState.Online(deviceId = "dev-1", pairingCode = "1234-567890")
        HostingRegistry.attach(host)
        compose.onNodeWithText("Host").performClick()
        compose.onNodeWithText("Setu code", substring = true).assertExists()

        val restrictions = Bundle().apply { putString("enroll_token", "enroll-1") }
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(restrictions)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        compose.onNodeWithText("Your organization now manages this device").assertExists()
        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)

        compose.onNodeWithText("I understand").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)
    }

    // A01: the header says who controls hosting, and follows device management.
    @Test
    fun a01HeaderShowsSoloOrCorporate() {
        compose.onNodeWithText("Solo").assertExists()

        restrict { putString("enroll_token", "enroll-1") }

        compose.onNodeWithText("Corporate").assertExists()
        compose.onAllNodesWithText("Solo").assertCountEquals(0)
    }

    // A02: Start hosting on Prepare starts the service and leads to the Host page.
    @Test
    fun a02StartHostingOnPrepareStartsWithARelay() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RelayStore(context).save("ws://192.168.1.20:8080")
        compose.activityRule.scenario.recreate()

        startFromPrepare()

        assertEquals(HostingService::class.java.name, nextStartedService()?.component?.className)
    }

    @Test
    fun p10StartHostingOnPrepareWithoutARelayOnlyOpensHost() {
        startFromPrepare()

        compose.onNodeWithText("No relay is set. Add one in Settings.").assertExists()
        assertNull(nextStartedService())
    }

    // P07: hosting waits until the person has seen that the organization manages this phone.
    @Test
    fun p07StartHostingOnPrepareWaitsForTheAcknowledgement() {
        restrict {
            putString("enroll_token", "enroll-1")
            putString("policy_json", "{}")
            putString("relay_url", "wss://relay.example.test")
        }

        startFromPrepare()

        compose.onNodeWithText("Your organization now manages this device").assertExists()
        assertNull(nextStartedService())
    }

    private fun startFromPrepare() {
        val context: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("Start hosting").performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun nextStartedService(): Intent? =
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedService

    // P17: opening Setu while it hosts leads straight to Stop hosting.
    @Test
    fun p17OpeningWhileHostingShowsTheHostPage() {
        host.connectionState.value = ConnectionState.Online(deviceId = "dev-1")
        HostingRegistry.attach(host)

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Stop hosting").assertExists()
        }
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

    // AT-10: the relay saved in Settings is what makes hosting possible on a build without one.
    @Test
    fun savingARelayInSettingsEnablesStartHosting() {
        compose.onNodeWithText("Host").performClick()
        compose.onNodeWithText("Start hosting").assertIsNotEnabled()

        compose.onNodeWithText("Settings").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("ws://192.168.1.20:8080")
        compose.onNodeWithText("Save relay").performScrollTo().performClick()
        compose.onNodeWithText("Device").performClick()

        compose.onNodeWithText("Start hosting").assertIsEnabled()
    }

    // P15, phone: the audit view shows the attached host's records.
    @Test
    fun p15SettingsOpensTheDeviceAudit() {
        host.connectionState.value = ConnectionState.Online(deviceId = "dev-1")
        host.policyStatus.value = PolicyStatus(mode = Mode.CORPORATE, managed = true, auditEnabled = true)
        host.recentAuditEvents.value =
            listOf(AuditEvent(1, "2026-12-23T04:41:00Z", "agent_start", "dev-1", emptyMap(), "h1", ""))
        HostingRegistry.attach(host)

        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Open device audit").performScrollTo().performClick()

        compose.onNodeWithText("1 · agent_start").assertExists()
        compose.onNodeWithText("Export audit log").assertExists()
    }

    // AT-09: a relay from device management is enough to start; the build needs none.
    @Test
    fun relayFromDeviceManagementEnablesStartHosting() {
        val context: Context = ApplicationProvider.getApplicationContext()
        EnrollmentAckStore(context).acknowledge("enroll-1")
        restrict {
            putString("enroll_token", "enroll-1")
            putString("policy_json", "{}")
            putString("relay_url", "wss://relay.example.test")
        }
        compose.onNodeWithText("Host").performClick()

        compose.onNodeWithText("Start hosting").assertIsEnabled()
    }

    // P07: the relay saved in Solo never carries over to a managed phone.
    @Test
    fun p07ManagedPhoneIgnoresTheRelaySavedInSolo() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RelayStore(context).save("ws://192.168.1.20:8080")
        EnrollmentAckStore(context).acknowledge("enroll-1")
        restrict {
            putString("enroll_token", "enroll-1")
            putString("policy_json", "{}")
        }
        compose.onNodeWithText("Host").performClick()

        compose.onNodeWithText("Start hosting").assertIsNotEnabled()
        compose.onNodeWithText("Ask IT to add one.", substring = true).assertExists()
    }

    // P07: configuration without an enrollment token waits for IT instead of offering solo hosting.
    @Test
    fun p07ManagedRelayWithoutATokenWaitsForIt() {
        restrict { putString("relay_url", "wss://relay.example.test") }
        compose.onNodeWithText("Host").performClick()

        compose.onNodeWithText("Missing: Enrollment token").assertExists()
        compose.onAllNodesWithText("Start hosting").assertCountEquals(0)
    }

    // AD-12 / P04: device management can forbid the USB fallback. Robolectric's default network is mobile.
    @Test
    fun p04DeviceManagementCanForbidTheUsbFallback() {
        compose.onAllNodesWithText("USB", substring = true).onFirst().assertExists()

        restrict { putBoolean("allow_usb_fallback", false) }

        compose.onNodeWithText("Developer options").assertDoesNotExist()
    }

    private fun restrict(values: Bundle.() -> Unit) {
        val context: Context = ApplicationProvider.getApplicationContext()
        shadowOf(context.getSystemService(RestrictionsManager::class.java))
            .setApplicationRestrictions(Bundle().apply(values))
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
    }
}
