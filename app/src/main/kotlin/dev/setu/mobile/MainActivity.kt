package dev.setu.mobile

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.setu.mobile.feature.host.HostingActions
import dev.setu.mobile.feature.setup.AndroidDeviceProbe
import dev.setu.mobile.feature.setup.SetupScreen
import dev.setu.mobile.feature.setup.SetupViewModel
import dev.setu.mobile.service.HostingRegistry
import dev.setu.mobile.service.HostingService

private const val PREPARE_TAB = 0
private const val HOST_TAB = 1
private const val DEVICE_PAGE = 0
private const val SETTINGS_PAGE = 1

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app has only a light theme, so the system bar icons stay dark.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val relayStore = RelayStore(applicationContext)
        val actions = ActivityHostingActions(applicationContext, relayStore)
        setContent {
            MaterialTheme { SetuApp(actions, relayStore) }
        }
    }
}

/** Device and Settings at the bottom; Prepare and Host inside Device (docs/SCREENS.md). */
@Composable
private fun SetuApp(actions: HostingActions, relayStore: RelayStore) {
    var page by rememberSaveable { mutableIntStateOf(DEVICE_PAGE) }
    var tab by rememberSaveable { mutableIntStateOf(PREPARE_TAB) }
    val showReadiness = {
        page = DEVICE_PAGE
        tab = PREPARE_TAB
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar {
                PageItem(page == DEVICE_PAGE, R.drawable.ic_device, stringResource(R.string.nav_device)) {
                    page = DEVICE_PAGE
                }
                PageItem(page == SETTINGS_PAGE, R.drawable.ic_settings, stringResource(R.string.nav_settings)) {
                    page = SETTINGS_PAGE
                }
            }
        },
    ) { insets ->
        Column(
            // The bottom bar sets the bottom inset, so the keyboard needs its own padding.
            modifier = Modifier
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Setu")
            if (page == SETTINGS_PAGE) {
                SettingsTab(relayStore, onOpenReadiness = showReadiness)
            } else {
                DevicePage(tab, onTab = { tab = it }) {
                    val customRelay by relayStore.custom.collectAsStateWithLifecycle()
                    HostTab(
                        actions = actions,
                        relayConfigured = relayStore.effective(customRelay).isNotBlank(),
                        onFixDebugger = showReadiness,
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.PageItem(selected: Boolean, @DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = { Text(label) },
    )
}

@Composable
private fun DevicePage(tab: Int, onTab: (Int) -> Unit, hostTab: @Composable () -> Unit) {
    TabRow(selectedTabIndex = tab) {
        Tab(
            selected = tab == PREPARE_TAB,
            onClick = { onTab(PREPARE_TAB) },
            text = { Text(stringResource(R.string.tab_prepare)) },
        )
        Tab(
            selected = tab == HOST_TAB,
            onClick = { onTab(HOST_TAB) },
            text = { Text(stringResource(R.string.tab_host)) },
        )
    }
    if (tab == PREPARE_TAB) PrepareTab() else hostTab()
}

@Composable
private fun PrepareTab() {
    val context = LocalContext.current.applicationContext
    val setupViewModel = viewModel {
        SetupViewModel(
            probe = AndroidDeviceProbe(context),
            // Placeholder until AT-09 supplies the EMM policy (AD-12).
            usbFallbackAllowed = true,
            connectionState = HostingRegistry.connectionState,
        )
    }
    SetupScreen(setupViewModel)
}

/** The app-side adapter for the feature's ports; only HostingService starts or stops the SDK (AD-1). */
private class ActivityHostingActions(
    private val context: Context,
    private val relayStore: RelayStore,
) : HostingActions {
    override fun start() = HostingService.start(context, relayStore.effective())

    override fun stop() = HostingService.stop(context)

    override suspend fun pair(): String = HostingRegistry.pair()

    override fun endSession(id: String): Boolean = HostingRegistry.endSession(id)
}
