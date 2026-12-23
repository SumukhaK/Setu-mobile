package dev.setu.mobile.feature.settings

import java.net.URI
import java.net.URISyntaxException

private const val MAX_PORT = 65535
private val WEB_SOCKET_SCHEMES = setOf("ws", "wss")

/**
 * The relay address in the form the agent accepts (host:port, ws:// or wss://),
 * or null when it can't be one. Blank means "use the built-in relay". Addresses
 * with a user name or password are rejected: they would end up in app storage.
 */
fun normalizeRelayAddress(input: String): String? {
    val address = input.trim()
    return address.takeIf { it.isEmpty() || isRelayAddress(it) }
}

private fun isRelayAddress(address: String): Boolean {
    val webSocket = "://" in address
    val uri = parse(if (webSocket) address else "tcp://$address") ?: return false
    val validHost = !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    val validShape = if (webSocket) {
        uri.scheme?.lowercase() in WEB_SOCKET_SCHEMES && (uri.port == -1 || uri.port in 1..MAX_PORT)
    } else {
        uri.port in 1..MAX_PORT && uri.rawPath.isEmpty() && uri.rawQuery == null && uri.rawFragment == null
    }
    return validHost && validShape
}

private fun parse(address: String): URI? = try {
    URI(address)
} catch (ignored: URISyntaxException) {
    null
}
