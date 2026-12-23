# Setu for Android

The native Android companion of Setu Desktop: it hosts this phone so a paired computer can reach it with ADB. It uses Setu-SDK v1.1.0 ([921aded](https://github.com/SumukhaK/Setu/commit/921aded)). This repository also holds the browser wireframes. The selected design uses Field's guided setup and Relay's bottom navigation. The host decides the setup path using Android version, network and managed policy.

[Current setup preview](docs/previews/current.png) · [Screen inventory and wireframes](docs/SCREENS.md) · [Canonical journeys and TDD acceptance tests](https://github.com/SumukhaK/Setu-Desktop/blob/main/docs/JOURNEYS.md)

## Branches and merging

**Start every change from `develop` and open its pull request into `develop`.**

```
git checkout develop && git pull
git checkout -b feature/<ticket>-<short-name>   # or bugfix/, upkeep/
# ... commit, push, open a PR with base: develop
```

| Branch | Purpose | How changes get in |
|---|---|---|
| `develop` | Integration branch. All feature, bugfix and upkeep work lands here. | Pull request only |
| `main` | Default branch and releases. Moves only by a release PR from `develop`. | Pull request only (`develop` → `main`) |

GitHub rulesets (`protect-develop`, `protect-main`) enforce this on both branches. Nobody can bypass them, the owner included:

- **A pull request is required.** Direct pushes are rejected. No approving review is needed, so you can merge your own PR.
- **CI must be green before merge:** `Android CI`. Your branch does not have to be up to date with its base.
- **No force-pushes and no deleting the branch.**

A `Closes #N` line in a PR into `develop` does not close the issue when that PR merges. GitHub closes issues automatically only for PRs into the default branch (`main`), so close the issue by hand or list it in the release PR.

## Open the current prototype

Open `index.html` in a browser. The scenario selector in the desktop review pane and the phone's three-dot menu can load Wireless debugging setup, the USB fallback, notification denial, managed policy waiting, and host recovery. Solo shows a current numeric Setu code only inside the app. Corporate uses EMM enrollment and grants, and **Stop hosting** controls the whole device agent. **End** closes one connected computer’s session. Its displayed name is unverified.

The wireframe uses fixtures. The canonical journeys distinguish Android and SDK capabilities from planned integration, including the separate Android system pairing step.

## Build the app

The Android app lives in `:app` and `:core:setu` and uses the vendored Setu SDK 1.1.0 in `third_party/setu-android/`. You need JDK 17 and the Android SDK (API 35).

```sh
./gradlew testDebugUnitTest detekt lint   # unit tests and static analysis
./gradlew :app:assembleDebug              # debug APK
```

Work is tracked in GitHub Issues; [docs/TDD_TICKETS.md](docs/TDD_TICKETS.md) is the index. Builders start from the selected issue.

<details>
<summary>Historical walkthrough from before the SDK audit</summary>

This earlier recording includes concepts superseded by the current wireframes, including email verification, phone approval, and evidence sharing.

https://github.com/user-attachments/assets/92c42a6c-374a-443c-98e2-ba494b75ef8b

[Chapters and transcript](docs/walkthrough/TRANSCRIPT.md) · [English captions](docs/walkthrough/setu-walkthrough.en.vtt) · [Download MP4](docs/walkthrough/setu-walkthrough.mp4)

</details>
