package dev.setu.mobile.feature.managed

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EnrollmentAckStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val preferences: SharedPreferences =
        context.getSharedPreferences("ack-${System.nanoTime()}", Context.MODE_PRIVATE)
    private val store = EnrollmentAckStore(preferences)

    // P07: the first enrollment transition is shown once per enrollment token.
    @Test
    fun p07TransitionIsShownOncePerToken() {
        assertTrue(store.shouldShowTransition("enroll-1"))

        store.acknowledge("enroll-1")

        assertFalse(store.shouldShowTransition("enroll-1"))
        assertTrue(store.shouldShowTransition("enroll-2"))
    }

    @Test
    fun p07BlankTokenNeverShowsTransition() {
        assertFalse(store.shouldShowTransition(""))

        store.acknowledge("")

        assertFalse(store.isAcknowledged(""))
    }

    // The ticket asks for a hash of enroll_token, not the raw EMM token.
    @Test
    fun p07StoresOnlyAHashOfTheToken() {
        val token = "enroll-secret-token"
        store.acknowledge(token)

        val values = preferences.all.mapValues { it.value.toString() }
        assertEquals(1, values.size)
        assertFalse(values.containsValue(token))
        assertFalse(values.keys.contains(token))
        assertEquals(64, values.values.single().length)
    }
}
