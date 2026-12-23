package dev.setu.mobile

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The relay address saved on this phone. Blank means the build's own relay ([builtIn]) applies. */
class RelayStore(context: Context, private val builtIn: String = BuildConfig.SETU_RELAY_URL) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val saved = MutableStateFlow(preferences.getString(KEY_RELAY, null).orEmpty())

    val custom: StateFlow<String> = saved.asStateFlow()

    val hasBuiltIn: Boolean get() = builtIn.isNotBlank()

    fun save(address: String) {
        preferences.edit { putString(KEY_RELAY, address) }
        saved.value = address
    }

    /** What the next start uses; blank when no relay is known. */
    fun effective(custom: String = saved.value): String = custom.ifBlank { builtIn }

    private companion object {
        const val PREFERENCES = "setu.settings"
        const val KEY_RELAY = "relay"
    }
}
