package dev.setu.mobile.feature.managed

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import dev.genadb.sdk.ConnectionState
import dev.genadb.sdk.Mode
import dev.genadb.sdk.PolicyStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ManagedScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private var storeNumber = 0

    private fun store(): EnrollmentAckStore {
        storeNumber++
        return EnrollmentAckStore(
            context.getSharedPreferences("managed-test-$storeNumber", Context.MODE_PRIVATE),
        )
    }

    private fun corporate(missing: String? = "policy_json") = PolicyStatus(
        mode = Mode.CORPORATE,
        managed = true,
        missing = missing,
    )

    // P07: the first enrollment transition is shown once, then the waiting screen.
    @Test
    fun p07TransitionIsShownOnceThenWaiting() {
        val ack = store()
        val policy = corporate()
        val token = "enroll-1"

        val first = managedUiState(policy, ConnectionState.Idle, token, ack, "Northstar QA")
        assertTrue(first is ManagedUiState.Transition)
        assertEquals("Northstar QA", (first as ManagedUiState.Transition).organization)

        ack.acknowledge(token)

        val second = managedUiState(policy, ConnectionState.Idle, token, ack, "Northstar QA")
        assertEquals(ManagedMissing.POLICY, (second as ManagedUiState.Waiting).missing)
    }

    @Test
    fun p07WaitingForPolicyAndEnrollmentToken() {
        val ack = store()
        ack.acknowledge("enroll-1")

        val policy = managedUiState(
            corporate(missing = "policy_json"),
            ConnectionState.PolicyMissing("policy_json"),
            "enroll-1",
            ack,
        )
        assertEquals(ManagedMissing.POLICY, (policy as ManagedUiState.Waiting).missing)

        val token = managedUiState(
            corporate(missing = "enroll_token"),
            ConnectionState.PolicyMissing("enroll_token"),
            null,
            ack,
        )
        assertEquals(ManagedMissing.ENROLLMENT_TOKEN, (token as ManagedUiState.Waiting).missing)
    }

    // P07: Blocked wins over the untransitioned enrollment.
    @Test
    fun p07BlockedTakesPrecedenceOverTransition() {
        val state = managedUiState(
            corporate(missing = null),
            ConnectionState.Blocked("debugging disabled"),
            "enroll-1",
            store(),
        )

        assertEquals("debugging disabled", (state as ManagedUiState.Blocked).reason)
    }

    @Test
    fun soloDeviceHasNoManagedGate() {
        assertNull(managedUiState(PolicyStatus(), ConnectionState.Idle, null, store()))
    }

    @Test
    fun configuredCorporateDeviceFallsThroughToHost() {
        val ack = store()
        ack.acknowledge("enroll-1")

        assertNull(managedUiState(corporate(missing = null), ConnectionState.Idle, "enroll-1", ack))
    }

    // The pairing code is hidden whenever this returns true.
    @Test
    fun isManagedDeviceSuppressesPairingCodeForCorporateManaged() {
        assertTrue(isManagedDevice(corporate(missing = null), ConnectionState.Idle, "enroll-1"))
    }

    @Test
    fun isManagedDeviceSuppressesPairingCodeForSoloWithEnrollmentToken() {
        assertTrue(isManagedDevice(PolicyStatus(), ConnectionState.Idle, "enroll-1"))
    }

    @Test
    fun isManagedDeviceSuppressesPairingCodeWhenCorporateFallsThroughToHost() {
        val ack = store()
        ack.acknowledge("enroll-1")
        val policy = corporate(missing = null)

        assertNull(managedUiState(policy, ConnectionState.Idle, "enroll-1", ack))
        assertTrue(isManagedDevice(policy, ConnectionState.Idle, "enroll-1"))
    }

    @Test
    fun isManagedDeviceIncludesTheReportedMissingField() {
        assertTrue(isManagedDevice(PolicyStatus(), ConnectionState.PolicyMissing("policy_json"), null))
    }

    @Test
    fun p07TransitionRendersNoSoloHostOrPairingCode() {
        render(ManagedUiState.Transition("Northstar QA"))

        compose.onNodeWithText("Your organization now manages this device").assertExists()
        compose.onNodeWithText("Northstar QA sent an enrollment token through Android device management.")
            .assertExists()
        assertNoSoloHostOrPairingCode()
    }

    @Test
    fun p07WaitingRendersMissingConfigurationAndNoPairingCode() {
        render(ManagedUiState.Waiting("Northstar QA", ManagedMissing.POLICY))

        compose.onNodeWithText("Waiting for IT policy configuration").assertExists()
        compose.onNodeWithText("Managed device").assertExists()
        compose.onNodeWithText("Missing: Device policy configuration").assertExists()
        compose.onAllNodesWithText("PolicyMissing").assertCountEquals(0)
        assertNoSoloHostOrPairingCode()
    }

    @Test
    fun p07WaitingRendersMissingEnrollmentToken() {
        render(ManagedUiState.Waiting("Northstar QA", ManagedMissing.ENROLLMENT_TOKEN))

        compose.onNodeWithText("Missing: Enrollment token").assertExists()
        assertNoSoloHostOrPairingCode()
    }

    @Test
    fun p07BlockedRendersItRecoveryCopyAndNoPairingCode() {
        render(ManagedUiState.Blocked("Northstar QA", "debugging disabled"))

        compose.onNodeWithText("Debugging is restricted").assertExists()
        compose.onNodeWithText("Policy enforced").assertExists()
        compose.onNodeWithText("debugging disabled").assertExists()
        compose.onNodeWithText("Recheck IT policy").assertExists()
        assertNoSoloHostOrPairingCode()
    }

    @Test
    fun configuredCorporateDeviceWithoutTokenMustWait() {
        val state = managedUiState(
            corporate(missing = null),
            ConnectionState.Idle,
            enrollmentToken = null,
            ackStore = store(),
            organization = "Northstar QA",
        )

        assertEquals(ManagedMissing.ENROLLMENT_TOKEN, (state as ManagedUiState.Waiting).missing)
    }

    @Test
    fun soloDeviceBlockedHasNoManagedGate() {
        assertNull(
            managedUiState(
                PolicyStatus(),
                ConnectionState.Blocked("debugging disabled"),
                enrollmentToken = null,
                ackStore = store(),
            ),
        )
    }

    @Test
    fun p07AcknowledgingTransitionShowsWaiting() {
        val ack = store()
        var acknowledged = 0
        val transition = managedUiState(
            corporate(),
            ConnectionState.PolicyMissing("policy_json"),
            "enroll-1",
            ack,
            "Northstar QA",
        ) as ManagedUiState.Transition

        compose.setContent {
            MaterialTheme {
                val holder = androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf<ManagedUiState>(transition)
                }
                ManagedContent(
                    state = holder.value,
                    actions = ManagedActions(
                        acknowledge = {
                            ack.acknowledge("enroll-1")
                            acknowledged++
                            holder.value = managedUiState(
                                corporate(),
                                ConnectionState.PolicyMissing("policy_json"),
                                "enroll-1",
                                ack,
                                "Northstar QA",
                            ) as ManagedUiState.Waiting
                        },
                    ),
                )
            }
        }

        compose.onNodeWithText("I understand").performClick()

        compose.onNodeWithText("Waiting for IT policy configuration").assertExists()
        assertEquals(1, acknowledged)
        assertTrue(ack.isAcknowledged("enroll-1"))
    }

    // #38: held sideways, the only button on the enrolment notice stays reachable.
    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun landscapeReachesTheAcknowledgeButton() {
        var acknowledged = 0
        render(
            ManagedUiState.Transition(DEFAULT_MANAGED_ORGANIZATION),
            ManagedActions(acknowledge = { acknowledged++ }),
        )

        compose.onNodeWithText("I understand").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, acknowledged)
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun landscapeReachesRecheckOnTheWaitingScreen() {
        var rechecks = 0
        render(
            ManagedUiState.Waiting("Northstar QA", ManagedMissing.POLICY),
            ManagedActions(recheckPolicy = { rechecks++ }),
        )

        compose.onNodeWithText("Recheck IT policy").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(1, rechecks)
    }

    // #38: without an organization name the sentence still starts with a capital letter.
    @Test
    fun transitionWithoutAnOrganizationNameStartsWithACapital() {
        render(ManagedUiState.Transition(DEFAULT_MANAGED_ORGANIZATION))

        compose.onNodeWithText("Your organization sent an enrollment token through Android device management.")
            .assertExists()
    }

    private fun render(state: ManagedUiState, actions: ManagedActions = ManagedActions()) {
        compose.setContent {
            MaterialTheme { ManagedContent(state, actions) }
        }
    }

    private fun assertNoSoloHostOrPairingCode() {
        compose.onAllNodesWithText("Start hosting").assertCountEquals(0)
        compose.onAllNodesWithText("Setu code", substring = true).assertCountEquals(0)
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }
}
