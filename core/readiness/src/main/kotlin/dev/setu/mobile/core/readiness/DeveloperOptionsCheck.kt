package dev.setu.mobile.core.readiness

import android.content.Context
import android.os.Build
import android.provider.Settings

class DeveloperOptionsCheck(
    private val context: Context,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) {
    fun enabled(): Tri {
        val enabled = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
            0,
        ) == 1
        return when {
            enabled -> Tri.YES
            // Android 17 tells every app that Developer options are off, so "off" means nothing there.
            sdkInt >= ANDROID_17 -> Tri.UNKNOWN
            else -> Tri.NO
        }
    }

    private companion object {
        const val ANDROID_17 = 37
    }
}
