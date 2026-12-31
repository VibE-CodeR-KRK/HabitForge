# Habitforge

An open-source, offline-first, gamified Android habit tracker built with Kotlin, Jetpack Compose (Material 3), Room, and WorkManager.

## What It Does

- **Build & Quit Templates**: Start fast with Build habits (Study, Work out, Read, Sleep before midnight, Drink water) or private Quit habits (Quit smoking, Quit drinking, Quit junk food, Quit doomscrolling), or create custom habits with an emoji icon and daily reminder time.
- **Privacy Lock & Clean-Day Milestones**: Quit habits are always marked private, display live elapsed clean time (`days / hours / minutes`) with milestone progress, and can be masked behind a Privacy Lock toggle on the Home screen and in notifications.
- **Relapse Flow Without Shame**: Logging a relapse shows `"Day 0, start again."`, resets the habit's streak to `0`, saves an optional private note strictly on your phone, and leaves your total XP and level untouched.
- **Gamified Progression**: Earn `+10 XP` per completed habit, `+25 XP` daily bonus when completing all habits in a day (once per day), unlock milestone badges, and level up every `100 XP` (`level = floor(totalXP / 100) + 1`) with a celebration banner. XP never decreases.
- **Flame Streaks**: Consecutive daily streaks per habit with a flame icon at 3+ days.
- **Progress Screen**: Weekly 7-day completion bar chart drawn with pure Compose Canvas, best streaks per habit, and milestone badges.
- **WorkManager Daily Reminders**: One local reminder per habit at its chosen time, skipped automatically if that habit is already completed today. Requests `POST_NOTIFICATIONS` at runtime on Android 13+.
- **Personality Modes**: Switch between **Coach**, **Hype**, and **Chill** fixed string templates (no AI calls).
- **Theme**: Obsidian Dark with electric lime and amber accents by default, plus Forge Light in Settings.
- **Offline JSON Backup**: Export and import your full local data as JSON using Android's Storage Access Framework (no internet or broad storage permissions required).

## Privacy

- **Zero network access**: Habitforge does **not** declare the `INTERNET` permission and contains no network libraries, analytics, ads, login, or backend.
- **On-device only**: Habit names, quit-habit details, private relapse notes, streaks, and reminder times never leave your phone.
- Android automatic cloud backup is disabled (`android:allowBackup="false"` and excluded rules in `backup_rules.xml` / `data_extraction_rules.xml`).

## Screenshots

_Placeholder — add device screenshots here after your first build:_

- `docs/screenshots/today-dark.png` (Today screen — Obsidian Dark)
- `docs/screenshots/progress-chart.png` (Progress screen — 7-day Canvas chart & badges)
- `docs/screenshots/settings.png` (Settings — Personality, Theme, Privacy Lock, JSON Backup)

## Build With GitHub Actions & Install on Android

1. Push this repository to GitHub with branch `main`.
2. **Important**: Ensure `gradle/wrapper/gradle-wrapper.jar` is committed to the repository so `./gradlew` works on CI runners.
3. Go to the **Actions** tab, open the latest **Build Debug APK** run (or trigger it manually via **Run workflow**).
4. Download the `habitforge-debug-apk` artifact zip and extract the `.apk` file.
5. Transfer the APK to your Android phone, tap it, allow installation from your browser/file manager if prompted, and install.

## Build Locally With Android Studio

1. Clone this repository and open it in Android Studio.
2. Let Gradle sync (note: `gradle/wrapper/gradle-wrapper.jar` must be committed or regenerated via `gradle wrapper`).
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

## What It Does Not Do Yet

- No leaderboard
- No screen-time tracking
- No cloud sync
- No Play Store release
- No friends feature

## Roadmap

- Friends leaderboard (XP and level only, strictly opt-in)
- Screen-time habits via Android Usage Access permission
- Home screen widgets

## License

MIT License — Copyright (c) 2026 Rishi. See [LICENSE](LICENSE).
