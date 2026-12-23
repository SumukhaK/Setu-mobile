package dev.setu.mobile.feature.setup

import dev.setu.mobile.core.readiness.ReadinessReport
import dev.setu.mobile.core.readiness.Step
import dev.setu.mobile.core.readiness.Tri

/** The one thing to do next on the setup page (A02). */
sealed interface NextStep {
    /** Hosting can't work without this step. */
    data class Required(val step: Step) : NextStep

    /** Hosting works without it, so starting is offered too (P06). */
    data class Recommended(val step: Step) : NextStep

    /** [usbUnconfirmed]: the USB steps can't be seen from here; only hosting shows whether they worked. */
    data class StartHosting(val usbUnconfirmed: Boolean) : NextStep

    data object Hosting : NextStep
}

private val requiredSteps = listOf(
    Step.DEVELOPER_OPTIONS,
    Step.WIRELESS_DEBUGGING,
    Step.USB_TCPIP_ENDPOINT,
    Step.AGENT_REACHES_ADBD,
)

private val recommendedSteps = listOf(Step.NOTIFICATIONS, Step.BATTERY)

/**
 * Only a known NO asks for work: the debugger can't be checked before hosting starts.
 * Once it answers, on any address, nothing is required any more.
 */
fun nextStep(report: ReadinessReport, hosting: Boolean): NextStep {
    fun firstMissing(steps: List<Step>): Step? = steps.firstOrNull { report.steps[it] == Tri.NO }
    val debuggerAnswers = report.steps[Step.AGENT_REACHES_ADBD] == Tri.YES
    val required = if (debuggerAnswers) null else firstMissing(requiredSteps)
    val recommended = firstMissing(recommendedSteps)
    return when {
        required != null -> NextStep.Required(required)
        hosting -> NextStep.Hosting
        recommended != null -> NextStep.Recommended(recommended)
        else -> NextStep.StartHosting(report.steps[Step.USB_TCPIP_ENDPOINT] == Tri.UNKNOWN)
    }
}
