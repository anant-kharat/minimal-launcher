# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Minimal Launcher — a text-based Android launcher that reduces screen time via app blocking, focus sessions, and bedtime mode. Kotlin 2.0, Jetpack Compose, Hilt DI, Room DB. Compile/Target SDK 35, Min SDK 26, Java 17.

## Build Commands

```bash
./gradlew assembleDebug          # Build debug APK
./gradlew assembleRelease        # Build release APK (minified)
./gradlew test                   # Run all unit tests
./gradlew testDebugUnitTest      # Run debug unit tests only
# Single test class:
./gradlew testDebugUnitTest --tests "com.minimalauncher.util.AppBlockManagerTest"
# Single test method:
./gradlew testDebugUnitTest --tests "com.minimalauncher.util.AppBlockManagerTest.permanent block returns HARD_BLOCK"
```

No linter or formatter is configured. Gradle wrapper may need to be regenerated (`gradle wrapper`) if `./gradlew` is missing.

## Architecture

**Event-driven blocking pipeline:**
1. `AppBlockingService` (AccessibilityService) detects foreground app changes
2. Fires coroutine on Default dispatcher → calls `AppBlockManager.getDecision(pkg)`
3. Decision engine checks in priority order: essential packages → bedtime → focus session → block rules (permanent/timed/scheduled) → intention prompt → delay timer → allow
4. Routes to overlay activity: `BlockWallActivity`, `IntentionPromptActivity`, or `DelayTimerActivity`

**Key singletons (Hilt `@Singleton`):**
- `AppBlockManager` — decision engine with in-memory rule cache (`ConcurrentHashMap`) and usage stats cache (60s TTL). Cache invalidated explicitly on rule changes.
- `AppRepository` — single source of truth wrapping `BlockDao`. Exposes `Flow`s for reactive UI updates.
- `UserPreferences` — DataStore-backed preferences (delay seconds, onboarding flag, bedtime active state, focus presets)
- `AlarmScheduler` — wraps AlarmManager. Converts minutes-since-midnight to next occurrence timestamp.
- `FocusSessionManager` / `BedtimeModeManager` — orchestrate sessions/schedules, schedule alarms, invalidate block cache

**Database:** Room (`launcher.db`, version 1) with 6 tables: `block_rules`, `pinned_apps`, `app_open_log`, `intention_log`, `focus_sessions`, `bedtime_schedule`. Uses destructive migration fallback.

**Navigation:** Single `MainActivity` with Compose `NavHost` (home → drawer → settings). Overlay activities (`BlockWall`, `IntentionPrompt`, `DelayTimer`) launch as `FLAG_ACTIVITY_NEW_TASK` from the AccessibilityService.

**Receivers:** `BootReceiver` reschedules all alarms on reboot. `PackageChangeReceiver` refreshes app list on install/uninstall. `AlarmReceiver` handles bedtime start/end, focus end, midnight reset.

## Testing

Tests use **JUnit 4 + MockK + kotlinx-coroutines-test**. Pattern:

```kotlin
@Before fun setUp() {
    repo = mockk(relaxed = true)
    // wire up manager with mocked deps
}

@Test fun `description`() = runTest {
    coEvery { repo.getTodayOpenCount(any()) } returns 7
    val decision = manager.getDecision(pkg)
    assertEquals(BlockAction.HARD_BLOCK, decision.action)
}
```

Unit test config enables `isReturnDefaultValues = true` and `isIncludeAndroidResources = true` in `build.gradle.kts`.

## Key Design Decisions

- **Essential package protection:** Both `AppBlockingService.shouldIgnore()` and `AppBlockManager.isEssential()` maintain allowlists. Phone, dialer, systemui, bluetooth, wifi, settings, GMS, and input methods are never blocked. Changes to either list should be mirrored.
- **Zero polling:** All scheduling uses `AlarmManager` exact alarms. No background polling or periodic services.
- **Time representation:** Schedules use minutes-since-midnight (0–1439). Overnight blocks (start > end, e.g., 22:00–07:00) are handled with `nowMinutes >= start || nowMinutes < end`.
- **Block decision priority matters:** Bedtime > focus session > permanent > timed > scheduled > intention prompt > delay timer. Intention prompt fires before delay timer if both are set on a rule.
- **Cache invalidation:** `AppBlockManager.invalidateCache()` must be called whenever rules change (done in `SettingsViewModel`/managers). Missing this causes stale blocking decisions.
