# SYSTEM — Hunter Daily Quest Tracker

Kotlin + Jetpack Compose (Material 3) habit/quest tracker with a Penalty Zone.
MVVM (`ViewModel` + `StateFlow`), DataStore Preferences + kotlinx.serialization,
WorkManager, synthesised `AudioTrack` chimes. No KSP/KAPT, no audio assets.

## Project tree

```
SystemHunter/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/ (gradle-wrapper.jar, gradle-wrapper.properties → Gradle 8.11.1)
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        │   ├── values/ (strings.xml, colors.xml, themes.xml)
        │   ├── drawable/ (ic_launcher_foreground.xml, ic_stat_system.xml)
        │   └── mipmap-anydpi-v26/ (ic_launcher.xml, ic_launcher_round.xml)
        └── java/com/hunter/system/
            ├── SystemApplication.kt      channels + WorkManager scheduling
            ├── MainActivity.kt           edge-to-edge, POST_NOTIFICATIONS request
            ├── SystemViewModel.kt        all UI actions, 1 s ticker, event queue
            ├── data/
            │   ├── SystemModels.kt       @Serializable models + defaults
            │   ├── SystemEngine.kt       pure game rules (XP, ranks, rollover, penalty)
            │   └── SystemRepository.kt   DataStore JSON save, import/export
            ├── system/
            │   ├── PenaltyCheckWorker.kt worker (hourly / 00:00:30 / 22:00) + scheduler
            │   ├── NotificationHelper.kt channels + warning/penalty notifications
            │   └── SystemFeedback.kt     AudioTrack chimes + vibration patterns
            └── ui/
                ├── SystemApp.kt          scaffold, top bar, bottom nav, penalty border
                ├── theme/Theme.kt        palette, animated accent (blue → crimson)
                ├── components/SystemComponents.kt  chamfer GenericShape, holo grid, panels…
                └── screens/ (StatusScreen, QuestsScreen, PenaltyScreen,
                              SettingsScreen, SystemDialogs)
```

## Build & install (Android Studio)

1. Install Android Studio (Ladybug 2024.2 or newer) with Android SDK Platform 35.
2. **File → Open** and choose the `SystemHunter` folder. Let Gradle sync finish
   (first sync downloads Gradle 8.11.1, AGP 8.7.3 and dependencies).
   If prompted for a JDK, pick the bundled JBR 17+.
3. On the phone: **Settings → About phone → tap Build number 7 times**, then
   **Developer options → USB debugging = ON**. Connect by USB and accept the prompt.
4. Select the phone in the device dropdown and press **Run ▶** (or **Shift+F10**).
5. To get a standalone APK: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
   Output: `app/build/outputs/apk/debug/app-debug.apk` — copy it to the phone and install
   (allow "Install unknown apps" for your file manager).
6. On first launch allow notifications (Android 13+). On some phones (Xiaomi, Oppo,
   Samsung) also set the app's battery mode to **Unrestricted** so the 10 PM warning
   and midnight check aren't delayed.

Command line alternative: `./gradlew assembleDebug` then
`adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Testing the Penalty Zone

Settings tab → **[DEBUG: SIMULATE MIDNIGHT FAILURE]**. This rewinds the quest day to
yesterday with one incomplete quest and runs the real rollover: the UI shifts to crimson,
a penalty quest is drawn from the pool, and a notification fires.
**[DEBUG: SEND 10 PM WARNING NOW]** tests the warning notification.

## Rules summary

- XP to next level = 100 + 50 × (level − 1). Each level: +3 stat points.
- Completing a quest: +15 XP. Daily Clear: 100 + 10 × level + 5 × streak (max 30) XP,
  +1 stat point (+2 extra every 7th streak day), +1 to each quest's linked stat.
- Ranks: E 1–9, D 10–19, C 20–34, B 35–49, A 50–74, S 75+.
- Quest targets scale +4 % per level (max 3×). Editing a target manually freezes scaling.
- A day that ends without a Daily Clear (or skipped days) → streak resets to 0, Penalty
  Zone activates, today's quests are locked until the penalty is done.
