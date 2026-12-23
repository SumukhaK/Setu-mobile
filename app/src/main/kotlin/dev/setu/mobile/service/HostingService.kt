package dev.setu.mobile.service

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.content.ContextCompat
import dev.genadb.sdk.GenAdbException
import dev.genadb.sdk.SetuConfig
import dev.genadb.sdk.SetuManager
import dev.genadb.sdk.SetuNotifications
import dev.setu.mobile.BuildConfig
import dev.setu.mobile.ManagedRestrictions
import dev.setu.mobile.core.setu.SetuHost
import dev.setu.mobile.core.setu.SetuManagerHost
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Owns the agent's lifecycle (AD-1): it is the only place that starts or stops
 * the SDK, and it keeps a lock-screen-safe notification in sync (AD-2).
 */
open class HostingService : Service() {
    private val scope = MainScope()
    private lateinit var host: SetuHost

    private val restrictionsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            host.refreshPolicy()
            // The last start may have used a relay saved in Solo; a managed phone must drop it.
            val managed = ManagedRestrictions.read(context).managed
            startHost(relayUrl = if (managed) BuildConfig.SETU_RELAY_URL else null)
        }
    }

    /** The only [SetuManager.initialize] call in the app; tests override this. */
    protected open fun createHost(): SetuHost =
        SetuManagerHost(SetuManager.initialize(SetuManager.Builder(this)))

    override fun onCreate() {
        super.onCreate()
        host = createHost()
        HostingRegistry.attach(host)
        HostingNotification.ensureChannel(this)
        ContextCompat.registerReceiver(
            this,
            restrictionsReceiver,
            IntentFilter(Intent.ACTION_APPLICATION_RESTRICTIONS_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        scope.launch {
            combine(host.connectionState, host.sessions, SetuNotifications::content).collect { content ->
                notificationManager().notify(
                    HostingNotification.NOTIFICATION_ID,
                    HostingNotification.build(this@HostingService, content),
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(
            HostingNotification.NOTIFICATION_ID,
            HostingNotification.build(
                this,
                SetuNotifications.content(host.connectionState.value, host.sessions.value),
            ),
            // The manifest declares specialUse; the sentinel keeps minSdk 29 happy.
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
        )
        startHost(intent?.getStringExtra(EXTRA_RELAY_URL))
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        host.stop()
        HostingRegistry.detach(host)
        unregisterReceiver(restrictionsReceiver)
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startHost(relayUrl: String?) {
        // Without a token the SDK would host in Solo, which a managed phone never may (P07).
        if (ManagedRestrictions.read(this).needsEnrollmentToken) {
            stopSelf()
            return
        }
        try {
            if (relayUrl != null) {
                host.start(SetuConfig(relayUrl = relayUrl))
            } else {
                host.start()
            }
        } catch (ignored: GenAdbException.NotConfigured) {
            // Neither the app nor device management supplied a relay.
            stopSelf()
        }
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(NotificationManager::class.java)

    companion object {
        const val EXTRA_RELAY_URL = "dev.setu.mobile.extra.RELAY_URL"
        private const val ACTION_STOP = "dev.setu.mobile.action.STOP_HOSTING"

        fun start(context: Context, relayUrl: String) {
            val intent = Intent(context, HostingService::class.java)
                .putExtra(EXTRA_RELAY_URL, relayUrl)
            context.startForegroundService(intent)
        }

        /** Stops hosting from the notification, which can only send an intent. */
        fun stopIntent(context: Context): Intent =
            Intent(context, HostingService::class.java).setAction(ACTION_STOP)

        fun stop(context: Context) {
            val intent = Intent(context, HostingService::class.java)
            context.stopService(intent)
        }
    }
}
