package dev.setu.mobile.core.setu

import dev.genadb.sdk.ConnectionState

/** True while the agent can't reach adbd. The SDK reports its `adbd_unreachable` event only as this text. */
val ConnectionState.Online.adbdUnreachable: Boolean
    get() = warning?.startsWith("Wireless debugging unreachable") == true
