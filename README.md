# Minimal Launcher

A minimal, text-based Android launcher designed to reduce screen time.

## Features

- **Minimal home screen** — clock, pinned apps with open counts, swipe-up drawer
- **App blocking** — permanent, daily time limit, or scheduled time window
- **Intention prompt** — type *why* you're opening an app before it launches
- **Delay timer** — configurable 5–30 sec countdown before a monitored app opens
- **Daily open counter** — shows "12 opens today" next to every app
- **Focus session** — one tap blocks all distracting apps for 15–60 min
- **Bedtime mode** — hard nightly lock from your configured time until morning
- **Battery optimised** — event-driven, zero polling, near-zero idle cost

## How to build

### Requirements
- Android Studio Hedgehog or newer
- Android SDK 35
- JDK 17

### Steps
1. Open Android Studio → **File → Open** → select this folder
2. Let Gradle sync finish (first sync downloads ~500MB of dependencies)
3. Connect an Android device (Android 8+) or start an emulator
4. Click **Run ▶**

### First launch
The app will walk you through three permission screens:
1. **Accessibility** — required for app blocking to work
2. **Usage Stats** — required for daily time limits
3. **Display Over Other Apps** — required for the block overlay

All three must be granted for full functionality. Each can be skipped but the related feature won't work.

### Setting this as your default launcher
After install, press **Home** — Android will ask you to choose a default launcher. Select **Minimal Launcher** and tap **Always**.

### Switching back to your old launcher
Settings → scroll to bottom → **Change default launcher** → pick your previous launcher.

## Project structure

```
app/src/main/java/com/minimalauncher/
├── LauncherApplication.kt       Application class (Hilt, alarm init)
├── MainActivity.kt              Compose NavHost
├── OnboardingActivity.kt        Permission wizard (first run)
├── ui/                          All Compose screens + Activities
├── service/                     AccessibilityService
├── receiver/                    Boot, Package change, Alarm receivers
├── data/                        Room entities + DAO
├── repository/                  AppRepository (single source of truth)
├── viewmodel/                   Hilt ViewModels
├── util/                        AppBlockManager, AlarmScheduler, etc.
└── worker/                      WorkManager cleanup job
```
