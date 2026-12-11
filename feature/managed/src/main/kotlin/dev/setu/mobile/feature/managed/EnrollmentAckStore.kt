package dev.setu.mobile.feature.managed

import android.content.Context
import android.content.RestrictionsManager
import android.content.SharedPreferences
import java.security.MessageDigest

/**
 * Remembers which enrollment token the person has already acknowledged. Only a
 * hash is stored so the raw [ENROLLMENT_TOKEN_RESTRICTION] value never lands in
 * app storage. A new token shows the corporate transition again.
 */
class EnrollmentAckStore(
    private val read: (String) -> String?,
    private val write: (String, String) -> Unit,
) {
    constructor(context: Context) : this(
        read = { key -> preferences(context).getString(key, null) },
        write = { key, value -> preferences(context).edit().putString(key, value).apply() },
    )

    constructor(preferences: SharedPreferences) : this(
        read = { key -> preferences.getString(key, null) },
        write = { key, value -> preferences.edit().putString(key, value).apply() },
    )

    fun isAcknowledged(enrollmentToken: String): Boolean =
        enrollmentToken.isNotBlank() && read(KEY_ACKNOWLEDGED) == hash(enrollmentToken)

    fun shouldShowTransition(enrollmentToken: String): Boolean =
        enrollmentToken.isNotBlank() && !isAcknowledged(enrollmentToken)

    fun acknowledge(enrollmentToken: String) {
        if (enrollmentToken.isBlank()) return
        write(KEY_ACKNOWLEDGED, hash(enrollmentToken))
    }

    companion object {
        internal const val ENROLLMENT_TOKEN_RESTRICTION = "enroll_token"
        private const val PREFERENCES = "setu.managed.enrollment"
        private const val KEY_ACKNOWLEDGED = "acknowledged_enrollment_sha256"
        private const val BYTE_MASK = 0xff

        /** The EMM-provided enrollment token, or null when the device is not enrolled. */
        fun currentEnrollmentToken(context: Context): String? =
            context.getSystemService(RestrictionsManager::class.java)
                ?.applicationRestrictions
                ?.getString(ENROLLMENT_TOKEN_RESTRICTION)
                ?.takeUnless { it.isBlank() }

        private fun preferences(context: Context): SharedPreferences =
            context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

        private fun hash(enrollmentToken: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(enrollmentToken.toByteArray(Charsets.UTF_8))
                .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and BYTE_MASK) }
    }
}
