# Development log

## 2026-12-28: Phase 1

### Analysis
- No existing code or workspace was supplied; a new project was created.
- Available: JDK 21, system Gradle 8.14.9. Not available: Android SDK, Android Studio, Android package repositories.
- Gradle wrapper generated offline for 9.5.1. The wrapper JAR checksum (from 8.14.9) and the distribution checksum match gradle.org/release-checksums.

### Design decisions
- AGP built-in Kotlin, so the `kotlin-android` plugin is not applied.
- Stable Kotlin 2.4.21 instead of 2.5.0, because Hilt's metadata reader is reported to stop at 2.4.0 (google/dagger issue 5415).
- AGP 9.3 line instead of 9.5, to stay within Kotlin 2.4.21's documented AGP and Gradle range.
- compileSdk 37.1 is required by Compose 1.13. minSdk 24 is required by Navigation 2.10.
- No core-ktx, icon library, Room, Retrofit or Firebase: Phase 1 does not use them.
- String routes are enough for five tabs, so no serialization plugin.

### Version verification (from published pages; no dependency was downloaded or resolved)
| Item | Version | Checked against | Confidence |
|---|---|---|---|
| AGP | 9.3.3 (raised from 9.3.1 after QA; see D1) | developer.android.com: AGP release notes and API level table | Documented |
| Gradle | 9.5.1 | AGP 9.3 requires 9.5.0+; checksum on gradle.org | Documented |
| Kotlin / Compose compiler plugin | 2.4.21 | kotlinlang.org releases and compatibility table (Gradle to 9.7.0, AGP to 9.3.1) | Documented |
| compileSdk | 37.1 | Compose UI release notes; package `platforms;android-37.1` seen only in a third-party pull request | Partly |
| Compose BOM | 2026.12.00 | Shown on the official BOM page. Its mapping to Compose 1.13.1 / Material 3 1.5.0 could **not** be read | Partly |
| KSP | 2.3.13 | github.com/google/ksp releases. No compatibility matrix for this Kotlin/AGP pair | Partly |
| Hilt | 2.61 | dagger.dev setup page | Partly: no statement on Kotlin 2.4.21 |
| androidx.hilt | 1.4.0 | AndroidX release notes | Documented |
| Activity, Lifecycle, Navigation, SplashScreen, test libraries | see catalog | AndroidX stable channel and release notes | Documented as released |
| Coroutines | 1.11.0 | GitHub releases | Documented as released |
| JUnit | 4.13.2 | Present in the local Gradle distribution | Known |
| GitHub actions | checkout v7, setup-java v6, setup-gradle v6, upload-artifact v7, emulator-runner v2 | Each action's README | Documented |

Not verified: whether these versions resolve and work **together**. Only a real build can show that.

## 2026-12-28: Phase 1 verified
CI run #1 (commit 2ce00dd, branch phase1) succeeded, including instrumented tests on API 24, 34 and 36. The user installed the APK on a phone; Home and Learn worked. The version table above predates that run.

## 2026-12-28: Phase 2
- Added `androidx.appcompat:appcompat:1.8.0` and `androidx.datastore:datastore-preferences:1.3.0` (versions read from the AndroidX release pages; not resolved or built here).
- Language uses `AppCompatDelegate.setApplicationLocales`, following developer.android.com/guide/topics/resources/app-languages. This needs `AppCompatActivity`, an AppCompat window theme and the `autoStoreLocales` service.
- Theme is stored in DataStore and applied by Compose, so changing it does not recreate the activity.
- Onboarding is shown outside the navigation graph, so the graph's start destination is always Home.
- Passwords are not placed in saved instance state.
- App bundle language splits are disabled so every language is installed.

## 2026-12-28: Phase 2 verified
Reported by the user: CI run #2 (branch phase2) green and phone checks passed.

## 2026-12-28: Phase 3
| Item | Version | Checked against |
|---|---|---|
| Firebase BoM (Auth 25.0.0, Firestore 27.3.0, App Check 20.1.1) | 35.3.0 | firebase.google.com/support/release-notes/android |
| google-services plugin | 4.6.0 | same page and docs/android/setup |
| coroutines-play-services | 1.11.0 | same version as the existing coroutines libraries |
| firebase-tools, firebase, rules-unit-testing | 16.0.1, 13.5.1, 6.0.0 | npm registry; lock file committed |
| actions/setup-node | v7 | a search showing the 7.0.0 release |

- The Firestore emulator needs Java 25 (docs/emulator-suite/install_and_configure and firebase-tools source), so CI installs it next to Java 17.
- KTX Firebase modules are discontinued; the main modules are used.
- The google-services plugin is applied only when `app/google-services.json` exists.
- Domain interfaces hide Firebase, so ProfileSync is tested on the JVM and an unconfigured build uses stubs that always fail.
- Cleartext traffic is allowed only in debug builds and only to 10.0.2.2.

## 2026-12-28: Phases 4 and 5
- The user asked to finish all phases before testing, waiving the per-phase gate.
- Room 2.8.5: latest stable 2.x on developer.android.com/jetpack/androidx/releases/room. The page states Kotlin 2.0+ and KSP2 support; it says nothing about Kotlin 2.4 specifically. Room 3.0 was not adopted.
- kotlinx-serialization-json 1.12.0: latest stable on the project's GitHub releases, built with Kotlin 2.4.10. Only the runtime is used.
- Schemas are exported with the `room.schemaLocation` KSP argument rather than the Room Gradle plugin, to avoid another build plugin.
- Kotlin and AGP versions are unchanged.

## 2026-12-28: Phases 6 and 7
| Item | Version | Checked against |
|---|---|---|
| Media3 (exoplayer, session) | 1.11.2 | developer.android.com/jetpack/androidx/releases/media3; signatures in the 1.11.2 source |
| firebase-functions (Android) | 23.0.1 from BoM 35.3.0 | Firebase Android release notes; source on GitHub (main branch) |
| @anthropic-ai/sdk, firebase-functions, firebase-admin | 1.25.0, 7.4.1, 14.7.0 | npm registry; lock file committed |
| Model and request shape | claude-opus-5-6, `output_config.format` and `effort` | platform.claude.com models, structured outputs and migration pages; SDK types |

- Thinking is always on for this model and it rejects `temperature`, so neither is sent.
- TTS is Android `TextToSpeech.synthesizeToFile`: no key, offline after the voice is installed.
- Database version 3: the two audio tables (never written before) were recreated without a chapter foreign key, so download records survive a content update; listening tables added.
- Sample pack version 2 adds explanations for the quiz.

## 2026-12-28: Phases 8 and 9
- No dependency or plugin versions changed or added. New permission: ACCESS_NETWORK_STATE.
- Examination patterns are Kotlin data checked against docs/pyq/exam_patterns.json by a unit test; the PYQ catalogue asset is checked to equal docs/pyq.
- Attempts keep a snapshot of their questions, so a content update cannot change a review.
- Timing uses elapsedRealtime within a boot (BOOT_COUNT) and the wall clock after a restart, with a high-water mark.
- Sync pulls before pushing; rules refuse an older change, a changed result or less study time.
- The Firestore emulator download (storage.googleapis.com) is blocked in the development session, so the rules tests were not run.
