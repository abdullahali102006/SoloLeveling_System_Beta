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

## Rules summary

- XP to next level = 100 + 50 × (level − 1). Each level: +1 stat points.
- Completing a quest: +5 XP.
  +1 stat point (+1 extra every 7th streak day), +1 to each quest's linked stat.
- Ranks: E 1–9, D 10–19, C 20–34, B 35–49, A 50–74, S 75+.
- Quest targets scale +4 % per level (max 3×). Editing a target manually freezes scaling.
- A day that ends without a Daily Clear (or skipped days) → streak resets to 0, Penalty
  Zone activates, today's quests are locked until the penalty is done.
