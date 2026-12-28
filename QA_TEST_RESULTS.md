# QA test results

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
