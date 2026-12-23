package dev.setu.mobile.feature.setup

import android.Manifest
import android.app.Application
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationRequestTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var answers = 0

    // P06: once Android stops asking, the button leads to the app's notification settings.
    @Test
    fun p06PermanentDenialOpensNotificationSettings() {
        press(granted = false, canExplainAfter = false)

        val opened = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, opened?.action)
        assertEquals(1, answers)
    }

    // P06: a first refusal in Android's dialog is respected, without opening Settings.
    @Test
    fun p06FirstDenialStaysInSetu() {
        press(granted = false, canExplainAfter = true)

        assertNull(shadowOf(compose.activity).nextStartedActivity)
        assertEquals(1, answers)
    }

    @Test
    fun p06GrantStaysInSetu() {
        press(granted = true, canExplainAfter = false)

        assertNull(shadowOf(compose.activity).nextStartedActivity)
        assertEquals(1, answers)
    }

    private fun press(granted: Boolean, canExplainAfter: Boolean) {
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?,
            ) {
                setCanExplain(canExplainAfter)
                dispatchResult(requestCode, granted)
            }
        }
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry: ActivityResultRegistry = registry
        }
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                val request = rememberNotificationRequest(onAnswered = { answers += 1 })
                Button(onClick = request) { Text("Ask") }
            }
        }
        compose.onNodeWithText("Ask").performClick()
        compose.waitForIdle()
    }

    private fun setCanExplain(value: Boolean) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app.packageManager)
            .setShouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS, value)
    }
}
