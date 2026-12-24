package dev.setu.mobile.feature.setup

import dev.setu.mobile.core.readiness.ReadinessReport
import dev.setu.mobile.core.readiness.SetupPath
import dev.setu.mobile.core.readiness.Step
import dev.setu.mobile.core.readiness.Tri
import org.junit.Assert.assertEquals
import org.junit.Test

class NextStepTest {
    @Test
    fun a02RequiredStepsComeBeforeRecommendedOnes() {
        val next = next(Step.NOTIFICATIONS to Tri.NO, Step.DEVELOPER_OPTIONS to Tri.NO)

        assertEquals(NextStep.Required(Step.DEVELOPER_OPTIONS), next)
    }

    // P06: denied notifications never block hosting.
    @Test
    fun p06NotificationsAreOnlyRecommended() {
        val next = next(Step.DEVELOPER_OPTIONS to Tri.YES, Step.NOTIFICATIONS to Tri.NO)

        assertEquals(NextStep.Recommended(Step.NOTIFICATIONS), next)
    }

    @Test
    fun a02AnUncheckedWirelessDebuggerDoesNotHoldHostingBack() {
        val next = next(Step.DEVELOPER_OPTIONS to Tri.YES, Step.AGENT_REACHES_ADBD to Tri.UNKNOWN)

        assertEquals(NextStep.StartHosting(usbUnconfirmed = false), next)
    }

    @Test
    fun p04UsbStepsStayUnconfirmedUntilHostingChecksThem() {
        val next = next(Step.DEVELOPER_OPTIONS to Tri.YES, Step.USB_TCPIP_ENDPOINT to Tri.UNKNOWN)

        assertEquals(NextStep.StartHosting(usbUnconfirmed = true), next)
    }

    // P10: a debugger that fails while hosting still comes first.
    @Test
    fun p10AnUnreachableDebuggerLeadsWhileHosting() {
        val next = next(Step.AGENT_REACHES_ADBD to Tri.NO, hosting = true)

        assertEquals(NextStep.Required(Step.AGENT_REACHES_ADBD), next)
    }

    // P04: ADB works through another address, so the card must not say the debugger can't be reached.
    @Test
    fun p04ADebuggerOnAnotherAddressNeedsNoUsbSteps() {
        val next = next(Step.USB_TCPIP_ENDPOINT to Tri.NO, Step.AGENT_REACHES_ADBD to Tri.YES, hosting = true)

        assertEquals(NextStep.Hosting, next)
    }

    @Test
    fun a02HostingHidesRecommendedSteps() {
        assertEquals(NextStep.Hosting, next(Step.BATTERY to Tri.NO, hosting = true))
    }

    private fun next(vararg steps: Pair<Step, Tri>, hosting: Boolean = false): NextStep =
        nextStep(ReadinessReport(SetupPath.WirelessDebugging, mapOf(*steps)), hosting)
}
