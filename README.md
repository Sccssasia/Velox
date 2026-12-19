# Velox

Velox is a small Android app that runs common ADB optimization commands directly on your phone through [Shizuku](https://shizuku.rikka.app/). No computer or USB cable is needed after Shizuku is running.

- **Package name:** `com.velox.sccss`
- **Requires:** Android 8.0 (API 26) or newer, and Shizuku
- **UI:** Material 3, pure black (AMOLED) theme, English

## Features

- One-tap tasks for compiling apps, cleaning cache, tuning animations and stopping background scans
- Per-app tools: check dexopt state and restrict or restore background activity
- **Live log** tab that streams command output while a task runs
- Progress bar with step counter and elapsed time
- Screen stays on while a task runs, then returns to your normal timeout
- No charger required

## Tasks

| Group | Task | What it does |
|---|---|---|
| Compile | Compile reset | `cmd package compile --reset -a` |
| Compile | Full compile (speed-profile) | `cmd package compile -m speed-profile -f -a` (about 5-15 minutes) |
| Compile | Full compile (speed) | `cmd package compile -m speed -f -a` (needs more than 10 GB free) |
| Compile | Secondary dex compile | `cmd package compile -m speed-profile --secondary-dex -a` |
| Cache and background | Clean cache and background apps | `pm trim-caches 999G` and `cmd activity kill-all` |
| Animations | Animations 0.5x / normal (1x) | Sets window, transition and animator scales |
| Scanning | Stop / restore background scanning | Toggles `wifi_scan_always_enabled` and `ble_scan_always_enabled` |
| Single app | Check dexopt state | `dumpsys package <pkg> \| grep -A3 "Dexopt state"` |
| Single app | Restrict / remove restriction | `RUN_ANY_IN_BACKGROUND` app op and standby bucket |

## How to use

1. Install and start **Shizuku** (Wireless debugging or root).
2. Open Velox and tap **Grant permission** when asked.
3. Pick a task on the **Tasks** tab and tap **Run**.
4. Watch progress on the **Live log** tab.
5. Restart your phone when you are finished.

## Build

The whole project is generated and built by a single GitHub Actions workflow, so you only need one file in your repository:

```
.github/workflows/build.yml
```

1. Create a repository and add `build.yml` at the path above.
2. Open the **Actions** tab. The **Build Velox APK** workflow runs on push, or start it with **Run workflow**.
3. When it finishes, download the **Velox** artifact and install the APK.
4. Push a tag such as `v1.1` to also publish the APK to the repository's **Releases**.

The release APK is signed with the debug key, so it installs normally but is not suitable for the Play Store.

## Notes

- Do not disable system apps you do not recognise.
- Restricted apps may deliver notifications late.
- Do not use the `everything` compile profile. It uses a lot of storage for little benefit.
- If you leave the app, commands keep running inside Shizuku, but Android may stop the app and the log will no longer update.
