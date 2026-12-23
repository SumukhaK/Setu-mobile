package dev.setu.mobile.feature.setup

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Asks for the notification permission. After two refusals Android answers "no"
 * without showing its dialog, so the app's notification settings open instead.
 */
@Composable
fun rememberNotificationRequest(onAnswered: () -> Unit): () -> Unit {
    val activity = LocalActivity.current
    var couldExplain by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Android asks for a rationale after the first refusal and stops once it no longer asks.
        val dialogSkipped = !granted && !couldExplain && activity?.canExplainNotifications() == false
        if (dialogSkipped) activity.startActivity(appNotificationSettingsIntent(activity.packageName))
        onAnswered()
    }
    return {
        couldExplain = activity?.canExplainNotifications() == true
        launcher.launch(NOTIFICATION_PERMISSION)
    }
}

private fun Activity.canExplainNotifications(): Boolean =
    shouldShowRequestPermissionRationale(NOTIFICATION_PERMISSION)

// Manifest.permission.POST_NOTIFICATIONS exists only from API 33; the caller checks the version.
private const val NOTIFICATION_PERMISSION = "android.permission.POST_NOTIFICATIONS"
