package dev.setu.mobile.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RelayAddressTest {
    @Test
    fun acceptsTheFormsTheAgentUnderstands() {
        listOf(
            "wss://relay.example.test/",
            "wss://relay.example.test:7000/path",
            "ws://192.168.1.20:8080",
            "relay.example.test:7000",
            "192.168.1.20:7000",
        ).forEach { assertEquals(it, normalizeRelayAddress("  $it ")) }
    }

    @Test
    fun blankMeansTheBuiltInRelay() {
        assertEquals("", normalizeRelayAddress("   "))
    }

    @Test
    fun rejectsWhatTheAgentCannotDial() {
        listOf(
            "relay.example.test",
            "https://relay.example.test",
            "wss://",
            "relay.example.test:0",
            "relay.example.test:70000",
            "relay example:7000",
            "relay.example.test:7000/path",
            // java.net.URI parses these two without a scheme or a host.
            "/ws://192.168.1.5:7000",
            "192.168.1.5/ws://x",
        ).forEach { assertNull(it, normalizeRelayAddress(it)) }
    }

    @Test
    fun rejectsCredentials() {
        val credentials = listOf("user", "pass").joinToString(":")
        assertNull(normalizeRelayAddress("wss://$credentials@relay.example.test"))
        assertNull(normalizeRelayAddress("user@relay.example.test:7000"))
    }
}
