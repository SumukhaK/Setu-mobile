# Setu-mobile · technical reference

The technical picture and decisions for `SumukhaK/Setu-mobile`.

Work status is not here. GitHub Issues are the tracker; the builder prompt is generated
from the selected issue. Process history: `docs/PROCESS_MIGRATION.md`.

SDK baseline: Setu-SDK v1.1.0 (`SumukhaK/Setu` tag `v1.1.0`, commit `921aded`)

## Pipeline

- Architect/reviewer: Claude. Builders: one issue per PR, branch from latest `develop` and open the PR into `develop`. `main` moves only by a release PR from `develop`; see README "Branches and merging".
- Builder prompt: generated from the selected issue. Desktop runs in parallel with its own prompt.
- Acceptance tests: Setu-Desktop `docs/JOURNEYS.md` P01–P22 (canonical for both apps). Screens: `docs/SCREENS.md` here.
- SDK contract: https://github.com/SumukhaK/Setu/blob/v1.1.0/API_SPEC.md (§4 Android SDK, §4.4 notifications, §1.5 events).

## Stack and gates

- Kotlin 2.1.21, AGP 8.9.3, Gradle 8.14.3, JVM 17, compileSdk/targetSdk 35, minSdk 29, Compose BOM 2025.05.01, detekt 1.23.8 (generated `config/detekt/detekt.yml`).
- Layers: `ui` (Compose + ViewModel, `StateFlow` UDF) → `domain/usecase` → `data/repository` (`SetuHost`) → SDK. Only create a layer when a ticket needs it.
- Gates: `./gradlew testDebugUnitTest detekt lint` and `./gradlew :app:assembleDebug`. Lint `warningsAsErrors` + `abortOnError`.
- Tests: JUnit 4, Robolectric 4.15.1 (`@Config(sdk = [35])`), Turbine, coroutines-test. PR CI runs the Android checks (`Android CI`), and the `protect-develop` and `protect-main` rulesets require it to be green before merge. The builder also pastes gate output.
- Claude's cloud session can build once its environment allows `dl.google.com`; without that, the reviewer relies on the builder's pasted gate output.

## Directory map

```
settings.gradle.kts build.gradle.kts gradle.properties gradle/libs.versions.toml   build (detekt on all subprojects)
config/detekt/detekt.yml        generated defaults
third_party/setu-android/       vendored setu-android-1.1.0.aar + README (sha256 c5d3b368…cf94c)
app/                            :app, namespace dev.setu.mobile
  src/main/kotlin/dev/setu/mobile/MainActivity.kt   Device / Settings pages, Prepare / Host tabs; edge to edge
  src/main/kotlin/dev/setu/mobile/HostTab.kt, SettingsTab.kt      wire the feature screens to live HostingRegistry state
  src/main/kotlin/dev/setu/mobile/RelayStore.kt     relay address saved on this phone, else the build's
  src/main/kotlin/dev/setu/mobile/AuditExport.kt    copies the audit log to the cache and shares the copy
  src/main/kotlin/dev/setu/mobile/service/HostingService.kt       FGS (specialUse), owns SDK lifecycle
  src/main/kotlin/dev/setu/mobile/service/HostingRegistry.kt      process-wide attached host state (AD-15)
  src/main/kotlin/dev/setu/mobile/service/HostingNotification.kt  publicText-only, VISIBILITY_SECRET
  src/main/res/values/strings.xml                                 channel name, FGS subtype
  src/test/.../service/FakeSetuHost.kt, HostingServiceTest.kt, HostingNotificationTest.kt, HostingRegistryTest.kt
  src/main/res/xml/             backup_rules, data_extraction_rules (exclude everything), file_paths (audit export only)
  src/test/.../MainActivityTest.kt                  P01 UI (Robolectric)
core/setu/                      :core:setu, namespace dev.setu.mobile.core.setu
  src/main/.../SetuHost.kt, SetuManagerHost.kt      SDK seam
  src/test/.../FakeAgentLauncher.kt, FakePolicyProvider.kt, SetuManagerHostTest.kt
core/readiness/                 :core:readiness, namespace dev.setu.mobile.core.readiness (deps :core:setu; wired into :app in AT-05)
  src/main/.../SetupPath.kt, SetupPathDetector.kt (+NetworkReader), Readiness.kt   pure domain
  src/main/.../DeveloperOptionsCheck.kt, WirelessDebuggingCheck.kt, NotificationCheck.kt, RecheckOnResume.kt
  src/main/.../BatteryCheck.kt, oem/Oem.kt, oem/OemIntents.kt                    AT-04
  src/main/AndroidManifest.xml  ACCESS_NETWORK_STATE, <queries> (5 vendor packages + battery settings action)
feature/setup/                  :feature:setup (AT-05): DeviceProbe, SetupViewModel, SetupScreen/SetupContent, steps/, MiuiInstallHelp, SettingsIntents
feature/host/                   :feature:host (AT-06): HostViewModel, HostScreen/HostContent; no SetuHost dependency
feature/settings/               :feature:settings (AT-10): SettingsContent, RelayAddress, DeviceAuditContent; no SetuHost dependency
index.html prototype.*          browser wireframe prototype (not app code)
docs/                           SCREENS, TDD_TICKETS (index), TECHNICAL, PROCESS_MIGRATION, adr/, prompts/
```

## Key public interfaces

- `dev.setu.mobile.core.setu.SetuHost`: `connectionState: StateFlow<ConnectionState>`, `policyStatus: StateFlow<PolicyStatus>`, `sessions: StateFlow<List<DeviceSession>>`, `start(config: SetuConfig? = null)` (null reuses the last config), `stop()`, `refreshPolicy(): PolicyStatus`, `suspend fun pair(timeoutMs: Long = 30_000): String`.
- `dev.setu.mobile.service.HostingRegistry` (object, AD-15): `connectionState: StateFlow<ConnectionState>` (attached host, else `Idle`), `sessions`, `policyStatus`, `recentAuditEvents`, `endSession(id)`; `attach`/`detach` are internal and called only by `HostingService`.
- `dev.setu.mobile.feature.host.HostViewModel(connectionState, actions: HostingActions, relayConfigured)` → `uiState: StateFlow<HostUiState>`; `HostScreen`/`HostContent` render it.
- `dev.setu.mobile.service.HostingService` (open): `HostingService.start(context, relayUrl)`, `HostingService.stop(context)`, `EXTRA_RELAY_URL`. `protected open fun createHost(): SetuHost` is the only `SetuManager.initialize` call. Restrictions broadcast → `refreshPolicy()` + `start(null)`. `NotConfigured` → `stopSelf()`. `START_NOT_STICKY`.
- `HostingNotification.build(context, NotificationContent)`, `ensureChannel(context)`, `NOTIFICATION_ID = 1`, `CHANNEL_ID = "hosting"`.
- App test double: `FakeSetuHost` (MutableStateFlows, `calls`, `starts`, `stopCount`, `startError`). Service tests subclass `HostingService` and override `createHost()`.
- `SetuManagerHost(manager: SetuManager) : SetuHost`: delegation only.
- Readiness (AT-03, pure): `enum Tri { YES, NO, UNKNOWN }`; `SetupPath` = `WirelessDebugging | UsbTcpip | Unsupported(Reason.USB_FALLBACK_FORBIDDEN)`; `detectSetupPath(sdkInt, onWifi, usbFallbackAllowed)`; `readiness(path, checks: DeviceChecks(developerOptions, wirelessDebugging, notifications, battery), state): ReadinessReport(path, steps: Map<Step, Tri>)` with `ready` = supported path and no step NO. `Step` = DEVELOPER_OPTIONS, WIRELESS_DEBUGGING, USB_TCPIP_ENDPOINT, NOTIFICATIONS, BATTERY, AGENT_REACHES_ADBD.
- SDK evidence rules: warning starting `Wireless debugging unreachable` (check it with `ConnectionState.Online.adbdUnreachable` in `:core:setu`) → NO (wins over any endpoint); endpoint → YES; Online without either → UNKNOWN; non-Online → UNKNOWN. USB step YES only for `127.0.0.1:5555`. Agent YES overrides the wireless setting.
- Readers (thin, Context-taking): `NetworkReader.onWifi()`, `DeveloperOptionsCheck.enabled()` (missing → NO), `WirelessDebuggingCheck.enabled()` (`adb_wifi_enabled`, UNKNOWN if missing or < API 30), `NotificationCheck.granted()`, `BatteryCheck.ignoringOptimizations()`. `RecheckOnResume(onRecheck): DefaultLifecycleObserver`.
- Setup (AT-05): `DeviceProbe.read(): DeviceSnapshot(sdkInt, onWifi, checks, oem)`, `AndroidDeviceProbe(context)`. `SetupViewModel(probe, usbFallbackAllowed, connectionState: StateFlow<ConnectionState>)` → `uiState: StateFlow<SetupUiState(report, oem, canUnplugUsb)>`, `recheck()`. `SetupScreen(vm)` attaches `RecheckOnResume`; `SetupContent(state, destinations, SetupActions)` is what tests render. UI contract classes (`SetupActions`, `StepAction`) sit in `SetupViewModel.kt` because detekt `MatchingDeclarationName` rejects them beside composables.
- OEM (AT-04): `oemOf(manufacturer, brand): Oem` (XIAOMI, SAMSUNG, COLOROS, OTHER; pure). `OemIntents(context).destinations(oem): List<SettingsDestination(purpose: AUTOSTART|BATTERY|APP_DETAILS, intent, vendorSpecific)>`: resolvable vendor entries, then system battery list if resolvable, then app details (always). Filters with `queryIntentActivities(MATCH_DEFAULT_ONLY)` because Robolectric's `resolveActivity` resolves any explicit component.
- Test seam (core/setu test source set): `FakeAgentLauncher` (`awaitLaunch()`, `launches`, `launchCount`), `FakeAgentProcess` (`emit(json)`, `exit(code)`, `destroyed`), `FakePolicyProvider(policy)`. Real manager: `SetuManager.Builder(ctx).agentLauncher().policyProvider().networkInfoProvider { emptyList() }.stateDir(tmp).scope(realScope).build()`.

## Wired SDK v1.1.0 bindings

| SDK API | Wired in | Ticket |
| --- | --- | --- |
| `SetuManager.Builder(...)` injection points | `SetuManagerHostTest` | AT-01 |
| `connectionState`, `policyStatus`, `start(config)`, `stop()` | `SetuManagerHost` | AT-01 |
| `sessions`, `refreshPolicy()`, `start(null)` | `SetuManagerHost`, `HostingService` | AT-02 |
| `SetuManager.initialize`, `SetuNotifications.content(...).publicText` | `HostingService`, `HostingNotification` | AT-02 |
| `ACTION_APPLICATION_RESTRICTIONS_CHANGED` | `HostingService` receiver | AT-02 |
| `ConnectionState.Online.adbdEndpoint`, `.warning` (`Wireless debugging unreachable: …`, read through `.adbdUnreachable` in `:core:setu`) | `readiness()` | AT-03 |
| `SetuManager.pair(timeoutMs)`, `ConnectionState.Online(deviceId, pairingCode, warning, path)`, `Reconnecting` | `SetuManagerHost`, `HostingRegistry`, `HostViewModel` | AT-06 |

The SDK's permissions (INTERNET, network/wifi state, multicast) come in through the AAR manifest merge.

## Architecture decisions (binding on builders)

- AD-1: `HostingService` (AT-02) is the only caller of `SetuManager.initialize`, `start`, `stop` and `refreshPolicy`.
- AD-2: Notifications use `SetuNotifications.content(...).publicText` for both the private and public versions, with `VISIBILITY_SECRET`; `text` is never posted (P06, TDD_TICKETS §2.6).
- AD-3: `peerLabel` is shown under "Connected as (unverified)", never "Computer name": the SDK fills it from the desktop's `--label`, else the corporate user, else `desktop-<key fingerprint>`. It stays unverified until the SDK exposes `peer_user` and `peer_fingerprint` (P22). "Unnamed computer" is only a defensive fallback for a blank label.
- AD-4: Never cache the unscoped corporate policy JSON (P07).
- AD-5: The SDK is vendored (not on Maven) and consumed with `api(files(...))` plus an explicit `kotlinx-coroutines-android` 1.10.2. Checksum verified against the v1.1.0 release asset.
- AD-6: applicationId and namespace `dev.setu.mobile`; modules `dev.setu.mobile.core.<name>`, `dev.setu.mobile.feature.<name>`.
- AD-7: `SetuHost` is the only seam to the SDK and exposes SDK model types directly. Add domain models and mappers only when a feature needs them.
- AD-8: Toolchain matches the SDK. No detekt or lint baselines and no `@Suppress`. Lint's version-currency checks `GradleDependency`, `AndroidGradlePluginVersion` and `OldTargetApi` are disabled per module, because the pinned toolchain would otherwise fail every build (ratified in the AT-01 review). No other lint check may be disabled.
- AD-9: Composables are written inline or as named `@Composable` functions with detekt's `FunctionNaming` configured for Compose (`ignoreAnnotated: ['Composable']`) once the first named composable is needed. AT-01 used inline content only.
- AD-10 (AT-02): App tests that need SDK state use a `FakeSetuHost` (MutableStateFlows) in `app/src/test`. Only `:core:setu` tests run the real SDK with the fake agent.
- AD-11 (AT-02): `startForeground(..., ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST)`, not `..._SPECIAL_USE` (API 34 constant trips lint at minSdk 29). The manifest declares `specialUse`, so behaviour is identical.
- AD-12 (AT-03): No SDK or policy field controls the USB fallback. Readiness takes `usbFallbackAllowed: Boolean` as an input (default true). AT-09 supplies it from an app EMM restriction (`allow_usb_fallback`, default true).
- AD-19: `SetuTheme` (app) holds the palette of the selected design (`prototype.css`), light only. Screens read `MaterialTheme` and never name a colour; `res/values/colors.xml` repeats only the two values Android needs before Compose runs. The mark is the design's wave (`ic_setu`), used by the header, the launcher icon and the notification.
- AD-20 (A02): `nextStep()` (`:feature:setup`) picks the one step that leads Prepare. Only a known NO asks for work. Notifications and battery are recommended and never block **Start hosting**. Start hosting there runs only what the Host page allows (relay, enrollment); otherwise it just opens that page.
- AD-21: Android 17 reports `development_settings_enabled` as 0 to every app, so on API 37+ a 0 is UNKNOWN, not NO. `adb_wifi_enabled` is still readable. A debugger that answers settles both.
- AD-18: The Host tab has no control to renew the code (P01, P03). The agent changes it after each pairing and after three wrong tries. `SetuManager.pair()` only returns the current code, so a button on it did nothing.
- AD-17 (AT-09): `ManagedRestrictions` (app) is the one place the app reads EMM restrictions; `res/xml/app_restrictions.xml` declares them. Any SDK key makes the phone managed even before the first start. A managed phone uses the EMM relay, else the build's, and never the relay saved in Solo, including when it is enrolled while hosting.
- AD-13 (AT-04): `:core:readiness` has no UI. The MIUI install-recovery sheet moves to AT-05; AT-04 only detects `Oem.XIAOMI`. OEM switches (autostart, Never sleeping apps) can't be read, so they are not readiness steps: AT-05 shows them as guidance only (no confirm state). Only `Step.BATTERY` (from `isIgnoringBatteryOptimizations`) joins the report; the device checks travel as `DeviceChecks(developerOptions, wirelessDebugging, notifications, battery)` because detekt `LongParameterList` fires at 6 params. Vendor intents are offered only when they resolve; app details is always the last fallback. Never use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- AD-14 (AT-05): Feature modules are `:feature:<name>` with a stateless `XContent(state, actions)` composable plus a thin stateful `XScreen`. ViewModels are built with `viewModel { }` initializers (no DI) and take their inputs as constructor params: `SetupViewModel` gets a `DeviceProbe`, `usbFallbackAllowed` and a `StateFlow<ConnectionState>`. AT-06 replaces the constant `Idle` with the live `HostingRegistry.connectionState`.
- AD-15 (AT-06): Live SDK state reaches the UI through `HostingRegistry` (app, process-wide): `HostingService` attaches its `SetuHost` after `createHost()` and detaches in `onDestroy`; `connectionState` is the attached host's state or `Idle`. UI never calls `SetuManager.getInstance` (it would create a second default instance). Feature modules don't depend on `SetuHost`: they take `StateFlow<ConnectionState>` plus an actions interface, and `:app` adapts. Start/stop still go only through `HostingService` (AD-1). The Solo relay is the address saved in Settings (`RelayStore`), else the build's (`setu.relayUrl` Gradle property → `BuildConfig.SETU_RELAY_URL`).
- AD-16 (AT-10): The app keeps the SDK's audit default (`AuditMode.AUTO`): the log is on in Corporate and off in Solo. The audit screen says so, shows records read-only and never claims the log is intact; that check is `setu audit verify` on the exported file. Export shares a copy in the cache, so no other app can reach the SDK's state directory.

## Known technical debt

- `HostingNotificationTest` uses deprecated `Bundle.get` (warning only); replace when touched.
- `NetworkReaderTest` uses deprecated `NetworkInfo` shadows; leave unless touched.
- SDK v1.1.1 asks (`peer_user`/`peer_fingerprint`, solo trusted desktops/revoke) and the
  device-lab gate are tracked in Issues.
