# allblue · Native Kotlin Android Starter

Native Jetpack Compose + Material 3 starter project for **allblue**, modeled directly after the web app architecture in `../app/`.

## Structure

- `app/src/main/java/com/allbluehealth/app/model/AllblueModels.kt` — Personas (`FAMILY_NRI`, `PARENT_ELDER`), languages (`EN`, `HI`, `TE`), medications, vitals, lab reports, care notes, visits, feed posts, habits, and SOS states.
- `app/src/main/java/com/allbluehealth/app/data/` — Fixtures (`AllblueFixtures.kt`) and localized copy (`AppCopy.kt`).
- `app/src/main/java/com/allbluehealth/app/ui/state/AllblueViewModel.kt` — Unidirectional `StateFlow` state management for both roles.
- `app/src/main/java/com/allbluehealth/app/ui/theme/` — Brand colors (`#F3F5F8`, `#0B1020`, `#1A6BBF`, `#4E86B5`, `#C81E3A`) and Material 3 theme.
- `app/src/main/java/com/allbluehealth/app/ui/screens/` — Compose screens with `@Preview` functions:
  - `RoleSelectScreen` (Priya Mehta vs. Kamala Mehta + EN/हिं/తె switcher)
  - `FamilyHomeScreen`, `HealthRecordsScreen`, `VisitsScreen` (NRI Family tabs)
  - `ParentHomeScreen`, `FamilyFeedScreen` (Parent large-type Today & Photos tabs)
  - `MedicinesScreen` & `EmergencyScreen` (shared across roles with `elderMode` adaptation)

## Requirements to Build

- **JDK 17 or 21** (set `JAVA_HOME`, e.g., to Android Studio's bundled `jbr` directory; Java 8 will fail AGP 8.7.3)
- **Android SDK** (`compileSdk 35`, `minSdk 26`, configured in `local.properties`)
- Internet access on first Gradle sync to download Jetpack Compose & AndroidX artifacts

> **Deployment note:** This directory lives inside `allblue-site` for workspace convenience. Exclude `allblue-android/` (or move it to a sibling folder) before uploading `allblue-site` to Netlify.
