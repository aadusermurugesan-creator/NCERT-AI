# QA test results

## Phase 2: passed (reported by the user)
The development agent did not observe these runs. The "not executed" sections further down record the state before them.

| Check | Result |
|---|---|
| Android CI run #2 (branch phase2) | PASS (green) |
| Phone: language persists after restart | PASS |
| Phone: light and dark themes | PASS |
| Phone: all tabs and Back | PASS |
| Phone: Tamil at the largest font size | PASS |

## Phase 3: development agent checks
| Check | Result |
|---|---|
| ProfileSyncTest, AuthErrorsTest, InputValidationTest (14 tests), compiled with Kotlin 2.0.21 outside Gradle | PASS (not a Gradle run) |
| AuthViewModel and AccountViewModel type-check against stubbed AndroidX/Hilt types | PASS (stubs only) |
| No syntax errors reported for `app/src` (Android and Firebase types unresolved) | PASS (syntax only) |
| English and Tamil: 189 keys and placeholders match; no missing or unused string; XML, YAML and JSON parse | PASS (static) |
| Auth emulator, REST only: wrong password and unknown user both return INVALID_LOGIN_CREDENTIALS with protection on; reset for an unknown address succeeds; reset code is listed by the emulator | PASS (does not exercise app code) |
| Firestore rules tests | BLOCKED here (emulator download not permitted); JavaScript syntax check only |
| Gradle build, lint, instrumented tests, account tests | BLOCKED here; run in CI |
| Live Firebase project | BLOCKED (not created yet) |

### Manual checks for Phase 3
1. Without the config file: Profile, Sign in shows "not configured" and nothing is sent.
2. Register with a new email; the Profile screen shows it and says the profile is saved.
3. Firebase console: `users/{uid}` holds name, language, class, target and speed.
4. Sign out; name, class and bookmarks disappear from the device.
5. Sign in again; name, class, target, speed and language return.
6. Wrong password, existing email and airplane mode show a clear message, in Tamil too.
7. Forgot password: the email arrives and the new password works.
8. Close the app fully and reopen: still signed in.

## Phase 1: passed (CI)
CI run #1 (commit 2ce00dd, branch phase1): build, unit tests, lint and instrumented tests on API 24, 34 and 36 succeeded.

| Manual phone check | Result |
|---|---|
| Install and launch; Home | PASS (reported by the user) |
| Learn tab | PASS (reported by the user) |
| Listen, Practice and Profile tabs | Not reported |
| Back button | Not reported |
| Tamil | Not reported |
| Dark mode | Not reported |
| Large font | Not reported |

Defect found by the user's QA: placeholder screens showed internal wording such as "Phases 4 and 5". Changed to "Coming soon" wording in the Phase 2 source; not yet verified in a build.

## Phase 2: not executed
| Check | Result |
|---|---|
| Build, unit tests, lint, instrumented tests | NOT RUN |
| XML parses, resource references resolve, English/Tamil keys and placeholders match (172 each) | PASS (static) |
| Kotlin parse with the 2.0.21 compiler | No syntax errors. Android libraries absent, so **not** a type check |

### Manual checks for Phase 2
1. First launch: onboarding, Skip and Get started.
2. All five tabs, the screens below them, and the Back button.
3. Settings: Tamil, English and System default; close and reopen the app.
4. Settings: Light, Dark and System; check status bar icons.
5. Largest font size and a small screen, in Tamil.
6. Keyboard does not hide the form fields on Login and Registration.
7. Rotate the device during the sample quiz.
8. Listen, Offline downloads, then "Audio learning": the Listen screen opens.

---

## Phase 2 independent QA (2026-12-28)
**Verdict: Phase 2 is NOT VERIFIED.** No Gradle build, lint or instrumented test has run on this source. One defect was found by review and fixed.

### Checks
| Check | Result |
|---|---|
| English and Tamil: 172 translatable keys and their placeholders match; no missing or unused string | PASS (static) |
| 10 unit tests (curriculum repository, sample content, input validation, tab order, string resources), compiled with Kotlin 2.0.21 outside Gradle with stubbed annotations and `runTest` | PASS (not a Gradle run) |
| `HomeViewModel` and `AppViewModel` type-check against stubbed AndroidX/Hilt types | PASS (stubs only) |
| No syntax errors reported for `app/src` by the 2.0.21 compiler | PASS (syntax only) |
| Source review of Kotlin imports, Android/Compose API use, Hilt wiring, likely lint errors: no compile blocker found | PASS (review only, not a type check) |
| appcompat 1.8.0 (stable, minSdk 23) and DataStore 1.3.0 (stable) exist; v2 `createEmptyComposeRule` exists (developer.android.com) | PASS (documentation) |
| Dependency resolution and version compatibility together | BLOCKED |
| `assembleDebug`, `testDebugUnitTest` (12 tests), `lintDebug` | BLOCKED |
| Instrumented tests (14 tests) on API 24, 34, 36 | BLOCKED |
| Device checks: Tamil layout, large font, theme, rotation, keyboard, TalkBack | BLOCKED |

### Fixed
| ID | Severity | Defect | Fix |
|---|---|---|---|
| P2-1 | High | The "Audio learning" button on Offline downloads did nothing: `openTab` restored the Listen tab's saved screens, which included Downloads. Found by review, not reproduced | `PathshalaApp.kt`: after opening a tab from a button, pop to that tab's first screen. Added `audioButtonOnDownloadsReturnsToListen` in `AppNavigationTest` (NOT RUN) |

### Open, not fixed (from review; none reproduced)
| ID | Severity | Issue |
|---|---|---|
| P2-2 | Low | A fast double tap on Finish or Submit may stack two result screens. |
| P2-3 | Low | After rotating Login or Registration post-submit, passwords are cleared (intended) but password errors appear. |
| P2-4 | Low | Quiz feedback and form result messages are not announced to TalkBack (no live region). |
| P2-5 | Low | Registration has two identical "Show password" buttons; a screen reader cannot tell which field each controls. |
| P2-6 | Low | The preferred class cannot be cleared once chosen. |
| P2-7 | Low | Screens opened from the Home tab are dropped when switching tabs; other tabs keep theirs. |
| P2-8 | Low (risk) | `SettingsSwitchingTest` teardown resets the language and closes the activity at once; an asynchronous relaunch could make it flaky. |
| P2-9 | Low (risk) | Screens inside the bottom-bar scaffold may sit under a display cutout in landscape. |

---

# Phase 1 history (written before the first build)

## Executed by the development agent (static checks, not a build)
| Check | Result |
|---|---|
| 15 XML files under app/src are well-formed | PASS |
| English and Tamil string keys match (29 translatable) | PASS |
| Resource references resolve to a declared resource | PASS |
| Version catalog references resolve; no unused library entry | PASS |
| Workflow YAML parses (2 jobs) | PASS |
| Kotlin parse with the Gradle-bundled 2.0.21 compiler: no syntax errors. Android types were unresolved, so this is **not** a type check | PASS (syntax only) |
| Scratch harness for the domain and repository logic, compiled outside Gradle. This is **not** the JUnit test | PASS |

## Project tests
| Suite | Tests | Status |
|---|---|---|
| StaticCurriculumRepositoryTest (unit) | 2 | NOT RUN |
| HomeViewModelTest (unit) | 1 | NOT RUN |
| TopLevelDestinationTest (unit) | 1 | NOT RUN |
| AppNavigationTest (instrumented) | 4 | NOT RUN |
| TamilLocalisationTest (instrumented) | 2 | NOT RUN |
| Android lint | | NOT RUN |

## Manual checks to run once an APK exists
1. Install on a phone; app opens through the splash screen to Home.
2. Each bottom tab opens its screen; Back from another tab returns to Home.
3. "Go to Learn" opens the Learn tab.
4. Switch the phone to dark mode; all screens stay readable.
5. Switch the app to Tamil; check wording, wrapping and bottom bar labels on a small screen.
6. Rotate the device and use the largest font size; content stays reachable.
7. Check the launcher icon and splash icon are not clipped.

## Independent QA

Reviewer: independent QA pass, 2026-12-28. No source, build or workflow file was changed.
**Verdict: Phase 1 is NOT VERIFIED. No APK exists.** A static PASS below says nothing about whether the app builds or runs.

### Static and documentation checks (executed)
| # | Check | Result |
|---|---|---|
| S1 | 15 XML files under app/src parse | PASS |
| S2 | String keys: 29 translatable in English and Tamil, none missing or extra; `R.string` / `@string` references declared, none unused | PASS |
| S3 | Version catalog references resolve, no unused entry; workflow YAML parses (2 jobs) | PASS |
| S4 | All Kotlin files through the 2.0.21 compiler: no syntax errors. Android/Compose types unresolved, so not a type check | PASS (syntax only) |
| S5 | Own harness with stubbed ViewModel/Hilt/inject annotations: repository data, HomeViewModel Loading then Ready. Not the project's JUnit tests | PASS |
| S6 | Source review of imports and APIs (splash screen, navigation, hiltViewModel, built-in Kotlin, compileSdk DSL, Compose v2 test rules, LocalContext override in the Tamil test): no error found. Review only | PASS (review) |
| S7 | AGP 9.3.1 supports API 37.1 (developer.android.com/build/releases/about-agp) | PASS |
| S8 | Compose compiler plugin 2.4.21 lifts built-in Kotlin from 2.2.10 to 2.4.21 (developer.android.com/build/migrate-to-built-in-kotlin) | PASS |
| S9 | Hilt 2.61 reads Kotlin 2.4 metadata (inferred from google/dagger issue 5415) | PASS (documentation) |
| S10 | Listed stable: activity 1.13.1, lifecycle 2.11.1, navigation 2.10.2, androidx.hilt 1.4.0, Compose UI 1.13.1, Material 3 1.5.0; KSP 2.3.13 released | PASS |
| S11 | BOM 2026.12.00 mapping; existence of splashscreen, coroutines and test library versions | BLOCKED (not confirmed in this pass) |
| S12 | Distribution SHA-256 matches gradle.org for 9.5.1; wrapper JAR matches gradle.org for 8.14.9 (see D5) | PASS |
| S13 | Security review: no permissions, only the launcher activity exported, backup off, no secrets found in the sources, CI token read-only | PASS (review) |
| S14 | No non-functional controls found: five tabs and "Go to Learn" are wired; cards are not clickable | PASS (review) |
| S15 | AGP patch level free of known build/lint/dex defects | FAIL (D1) |
| S16 | Phase 1 structure and dependency setup as written in the brief | FAIL (D6) |

### Execution checks
| Check | Result |
|---|---|
| Gradle sync; debug build; lint | BLOCKED |
| Unit tests (4 tests, 3 classes) | BLOCKED |
| Instrumented tests (6 tests, 2 classes) | BLOCKED |
| GitHub Actions workflow run | BLOCKED |
| Install, launch, splash, tab navigation, Back | BLOCKED |
| Tamil rendering, dark theme, large font, rotation, launcher icon | BLOCKED |

Cause: Android SDK, Google Maven, Maven Central and the Gradle plugin portal are unreachable here.

### Defects (highest severity first)
No certain compile or launch blocker was found by review. That is not evidence that the build succeeds.

| ID | Severity | Location | Evidence | Suggested fix | Confidence |
|---|---|---|---|---|---|
| D1 | High (risk) | gradle/libs.versions.toml, `agp = "9.3.1"` | AGP release notes: 9.3.2 fixes a lint crash on JDK 17 (CI uses 17); 9.3.3 fixes D8/R8 faults, including invalid dex that crashes on launch. developer.android.com/build/releases/agp-9-3-0-release-notes | Set `agp = "9.3.3"`. Kotlin's documented range named 9.3.1, so confirm with the first build | High that the fixes exist; medium-low that this project hits them |
| D2 | Medium | core/navigation/PathshalaBottomBar.kt:27 | `maxLines = 1` with no overflow handling; "சுயவிவரம்" and "பயிற்சி" in five slots can clip on narrow screens or large fonts. `assertIsDisplayed` in TamilLocalisationTest cannot detect clipping | Check at 320-360dp and 200% font; use shorter labels or allow two lines | Medium |
| D3 | Medium | .github/workflows/android.yml, `api-level: [24, 34]` | targetSdk is 37 but nothing runs above API 34, so forced edge-to-edge (35+) and newer behaviour are untested | Add an API 36 or 37 entry to the matrix | High |
| D4 | Low | .github/workflows/android.yml, APK upload step | The APK is uploaded before unit tests and lint, and independently of the instrumented job, so an untested APK is downloadable (README warns) | Publish the tester APK from a job that `needs` both jobs | High |
| D5 | Low | gradle/wrapper/gradle-wrapper.jar | JAR is the 8.14.9 one while the distribution is 9.5.1 | Run `./gradlew wrapper --gradle-version 9.5.1` once a build works | High |
| D6 | Low | app/src/main/java; gradle/libs.versions.toml | Brief section 5 lists more packages (database, network, preferences, usecase, several features); section 3 stack (Room, DataStore, Retrofit, OkHttp, Serialization, MockK) is not configured. Brief allows adapting the structure | Accept as a recorded deviation, or add with the phase that needs each | High |
| D7 | Low | app/src/androidTest | Tamil coverage is the bottom bar and two strings; no test for Tamil screens, dark theme or activity recreation | Add them in Phase 2 | High |

Also agreed with KNOWN_ISSUES.md: Tamil wording needs a native reader; actions are pinned to tags, not SHAs.

## Fixes after independent QA
D1 (AGP 9.3.3), D2 (two-line bottom bar labels), D3 (API 36 emulator), D4 (tester APK published only when all jobs pass). D5 to D7 are recorded in KNOWN_ISSUES.md. None of these fixes has been built or run.

## Phases 4 and 5 (2026-12-28)
Not built with Gradle or the Android SDK.

| Check | Result |
|---|---|
| Non-UI code compiled with Kotlin 2.0.21 against hand-written Android, Room and Hilt stand-ins | Passed |
| Learning and practice UI compiled against hand-written Compose stand-ins (names and arguments of this project's code only) | Passed |
| 23 JVM tests (pack, study rules, bookmark move, profile sync, validation, strings) | Passed, outside Gradle |
| All 35 DAO queries and the schema run in SQLite 3.55; migration SQL matches the entity definitions | Passed |
| English and Tamil string parity (215 each) | Passed |
| Room annotation processing, Gradle build, lint, instrumented tests | NOT RUN |

Removed tests: `SampleContentTest` and `StaticCurriculumRepositoryTest` tested code that the database replaced; `ContentPackTest`, `StudyRulesTest` and `ContentDatabaseTest` cover the same behaviour. `HomeViewModelTest` was not run here.

### Manual checks (phone)
1. Upgrade from the previous APK with a bookmark saved: the bookmark remains. (CI APKs may have different signing keys; an upgrade needs the same key.)
2. Airplane mode: open chapters, lessons and search.
3. Scroll a long section, switch language: the same item stays at the top.
4. Complete a topic, add a note and bookmark, force stop, reopen: all remain.
5. Tamil at the largest font on the chapter, lesson and search screens.

## Phases 6 and 7 (2026-12-28)
Not built with Gradle or the Android SDK.

| Check | Result |
|---|---|
| Cloud Functions tests (`npm test`, mocked Claude, in-memory store) | 28 passed |
| Functions entry point loads; `npm audit` | Loads; 0 vulnerabilities |
| JVM tests outside Gradle (formula speech, scripts, quiz, sleep timer, audio cache, AI parsing, content pack, strings and earlier tests) | 48 passed |
| Syntax of all Kotlin files; new data, feature and navigation code type-checked against hand-written stand-ins | Passed |
| Firestore rules tests (extended for the AI collections) | NOT RUN (emulator needs Java 25) |
| Gradle build, KSP (Room, Hilt), lint, instrumented tests | NOT RUN |
| Live Claude calls, deployed functions, App Check | BLOCKED |

The stand-ins check this project's own code. They cannot show that library calls compile.

### Manual checks for audio (phone)
1. English and Tamil lessons play; remove the Tamil voice and check the message and Install button.
2. Lock the screen and press Home: playback continues; notification and lock-screen buttons work.
3. Bluetooth headset play, pause and skip; incoming call pauses; unplugging headphones pauses.
4. Every speed; rewind, forward, previous and next part.
5. Download, enable airplane mode, play.
6. Stop mid-lesson, force stop, play again: it resumes.
7. Sleep timer of 5 minutes with the app closed.
8. Audio quiz: notice, answer, no answer, leave the screen.
9. Add a bookmark and a playlist; play both; delete a download.

## Phases 8 and 9 (development session, 2026-12-28)
| Check | Result |
|---|---|
| JVM tests with Kotlin 2.0.21 and stand-ins for ViewModel and coroutines-test (engine, scoring, selection, patterns, PYQ catalogue, attempt codec, analytics, sync, sign-out, and some earlier tests) | 56 passed |
| Type-check of main sources against hand-written stand-ins (some untouched UI and Firebase files replaced by stubs) | No errors |
| String parity and placeholders, English and Tamil | Passed |
| Syntax of all Kotlin files, XML and the rules test script | Passed |
| Firestore rules tests, instrumented tests, Gradle build, KSP, lint | NOT RUN |

### Manual checks (phone)
1. Start a test, answer, mark, force stop the app, reopen: answers remain and the time has moved on.
2. Change the phone's clock during a test: the remaining time does not change. Restart the phone during a test.
3. Let a test run out with the app closed: it opens as submitted.
4. Check a negative score by hand. Open several previous-year links.
5. In airplane mode, bookmark, write a note and finish a quiz; reconnect; check the documents in Firestore and on a second device.
6. Sign out online and offline: the dialog appears and nothing is lost without confirmation.
