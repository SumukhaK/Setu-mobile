package dev.setu.mobile.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved = mutableListOf<String>()

    @Test
    fun savesAValidRelay() {
        render(state())

        compose.onNode(hasSetTextAction()).performTextReplacement(" ws://192.168.1.20:8080 ")
        compose.onNodeWithText("Save relay").performScrollTo().performClick()

        assertEquals(listOf("ws://192.168.1.20:8080"), saved)
    }

    @Test
    fun explainsAnInvalidRelayAndDoesNotSaveIt() {
        render(state())

        compose.onNode(hasSetTextAction()).performTextReplacement("https://relay.example.test")
        compose.onNodeWithText("Save relay").performScrollTo().performClick()

        compose.onNodeWithText("without a user name or password", substring = true).assertExists()
        assertTrue(saved.isEmpty())
    }

    @Test
    fun anUnchangedRelayCannotBeSaved() {
        render(state(customRelay = "relay.example.test:7000"))

        compose.onNodeWithText("Save relay").assertIsNotEnabled()
    }

    @Test
    fun saysThatANewRelayWaitsForTheNextStartWhileHosting() {
        render(state(hosting = true))

        compose.onNodeWithText("A new relay is used the next time you start hosting.").assertExists()
    }

    // P07: a managed phone can't be pointed at another relay from the app.
    @Test
    fun p07ManagedPhoneHasNoRelayField() {
        render(state(managed = true))

        compose.onNodeWithText("Your organization sets the relay for this phone.").assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun landscapeReachesReadinessAndAudit() {
        val opened = mutableListOf<String>()
        render(
            state(),
            SettingsActions(openReadiness = { opened += "readiness" }, openAudit = { opened += "audit" }),
        )

        listOf("Open readiness checks", "Open device audit").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed().performClick()
        }

        assertEquals(listOf("readiness", "audit"), opened)
    }

    private fun render(
        state: SettingsUiState,
        actions: SettingsActions = SettingsActions(saveRelay = { saved += it }),
    ) {
        compose.setContent { MaterialTheme { SettingsContent(state, actions) } }
    }

    private fun state(customRelay: String = "", managed: Boolean = false, hosting: Boolean = false) =
        SettingsUiState(customRelay, hasBuiltInRelay = false, managed = managed, hosting = hosting)
}
