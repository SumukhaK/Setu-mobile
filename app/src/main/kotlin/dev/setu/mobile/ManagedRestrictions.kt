package dev.setu.mobile

import android.content.Context
import android.content.RestrictionsManager
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.genadb.sdk.PolicyStatus

/**
 * What the app itself needs from device management (EMM). The SDK reads the same
 * keys but reports them only while hosting; the policy JSON is never kept (AD-4).
 */
data class ManagedRestrictions(
    val enrollmentToken: String? = null,
    /** True when device management set any of the SDK's keys: solo hosting is then off. */
    val managed: Boolean = false,
    val hasRelay: Boolean = false,
    val usbFallbackAllowed: Boolean = true,
) {
    /** True when device management configured Setu but sent no enrollment token yet. */
    val needsEnrollmentToken: Boolean get() = managed && enrollmentToken == null

    /** The SDK's status, which knows nothing about device management before the first start. */
    fun applyTo(policy: PolicyStatus): PolicyStatus = policy.copy(managed = policy.managed || managed)

    companion object {
        fun read(context: Context): ManagedRestrictions {
            val values = context.getSystemService(RestrictionsManager::class.java)?.applicationRestrictions
                ?: Bundle.EMPTY
            fun text(key: String): String? = values.getString(key)?.takeUnless { it.isBlank() }
            val token = text("enroll_token")
            val hasRelay = text("relay_url") != null
            return ManagedRestrictions(
                enrollmentToken = token,
                managed = token != null || hasRelay || text("policy_json") != null,
                hasRelay = hasRelay,
                usbFallbackAllowed = values.getBoolean("allow_usb_fallback", true),
            )
        }
    }
}

/** The current restrictions, read again each time the person returns to the app. */
@Composable
fun rememberManagedRestrictions(): MutableState<ManagedRestrictions> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val restrictions = remember { mutableStateOf(ManagedRestrictions.read(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                restrictions.value = ManagedRestrictions.read(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return restrictions
}
