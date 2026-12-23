package dev.setu.mobile.feature.setup

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dev.setu.mobile.core.readiness.ReadinessReport
import dev.setu.mobile.core.readiness.SetupPath
import dev.setu.mobile.core.readiness.Step
import dev.setu.mobile.core.readiness.Tri
import dev.setu.mobile.core.readiness.oem.Oem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SystemPairingGuideTest {
    @get:Rule
    val compose = createComposeRule()

    // P05 phone half: the developer types the code on the desktop; this app never takes it.
    @Test
    fun p05WirelessPathExplainsTheSystemDialogWithoutAskingForTheCode() {
        render(SetupPath.WirelessDebugging, Step.WIRELESS_DEBUGGING)

        compose.onNodeWithText("Pair device with pairing code", substring = true).assertExists()
        compose.onNodeWithText("types them in Setu Desktop", substring = true).assertExists()
        compose.onNodeWithText("This is not the Setu code", substring = true).assertExists()
        compose.onNodeWithText("never asks for or stores", substring = true).assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun p05UsbPathHasNoSystemDialogGuide() {
        render(SetupPath.UsbTcpip, Step.USB_TCPIP_ENDPOINT)

        compose.onAllNodesWithText("Pair device with pairing code", substring = true).assertCountEquals(0)
    }

    private fun render(path: SetupPath, step: Step) {
        val state = SetupUiState(ReadinessReport(path, mapOf(step to Tri.NO)), Oem.OTHER, canUnplugUsb = false)
        compose.setContent {
            MaterialTheme { SetupContent(state, emptyList(), SetupActions({}, {}, {}, {})) }
        }
    }
}
