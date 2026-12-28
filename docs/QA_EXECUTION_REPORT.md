# QA execution report (Phase 10, 28 December 2026)

## Overview
Independent QA pass over the source tree. **No APK or AAB exists for the Phase 3 to 9 code.** The Android SDK, Google Maven and Maven Central were not reachable, so nothing was built, linted or run on a device. No application code changed: the executed checks found no failure that justified an edit.

Phases 1 and 2 were reported as built and verified on GitHub Actions before this pass. This pass did not re-run them, and their results do not count below.

## Status values
- **PASS**: executed here and succeeded.
- **FAIL**: executed or inspected here and did not meet the requirement.
- **BLOCKED**: not executed.

## Environments
| Key | Environment | Limit |
|---|---|---|
| H | Kotlin 2.0.21 (Gradle's bundled compiler) with hand-written stubs for Android, Compose, Room, Hilt, Firebase and Media3; stand-in `coroutines-test` | Not the project toolchain (Kotlin 2.4.21, AGP 9.3.3). Cannot prove real library signatures. |
| N | Node 22, mocked Claude, in-memory store | No real Firebase or Claude call |
| S | SQLite, with schema and queries extracted from the sources | Not Room's generated code |
| R | Static review | No execution |

## Build and static checks
| ID | Check | Env | Result |
|---|---|---|---|
| B1 | Type-check of main and debug sources (except `core/theme`), unit tests, and `androidTest` `data/` and `firebase/` | H | PASS, 0 errors |
| B2 | Type-check of `androidTest` Compose UI tests, `core/theme` and the release `AppCheck.kt` | R | BLOCKED (read only for the tests and `AppCheck.kt`) |
| B3 | `assembleDebug`, `assembleRelease`, `bundleRelease` | - | BLOCKED |
| B4 | KSP code generation (Room, Hilt) | - | BLOCKED |
| B5 | Hilt graph: 26 roots, 38 bindings; no missing, duplicate or cyclic binding | H | PASS (own validator, not Dagger) |
| B6 | Dependency resolution and compatibility | R | BLOCKED. Firebase BoM 35.3.0 is listed in the Firebase release notes; Media3 1.11.2 APIs in use carry no `UnstableApi` marker in its source. |
| B7 | `lintDebug` | - | BLOCKED |
| B8 | Resources: Tamil coverage, format arguments, references, escaping, duplicates | R (scripted) | PASS |
| B9 | CI workflow parses as YAML; CI shell script passes `bash -n`; `admin.js` passes `node --check` | N | PASS |
| B10 | CI workflow run | - | BLOCKED |

## Automated tests
| ID | Suite | Env | Result |
|---|---|---|---|
| T1 | JVM unit tests, 96 cases | H | PASS 96/96. The Gradle `testDebugUnitTest` task is BLOCKED. |
| T2 | Cloud Functions, `node --test`: 27 cases plus one helper file the runner counts | N | PASS 28/28 |
| T3 | 66 Room DAO queries: valid SQL, parameters and result columns match; 27 tables | S | PASS |
| T4 | Migrations 1 to 4 equal the entity schema; version 1 data is queued for sync | S | PASS |
| T5 | Sample pack loads with no foreign-key violation; topic, section, MCQ and English/Tamil search results match the expectations | S | PASS |
| T6 | Instrumented tests, 40 cases (API 24, 34, 36) | - | BLOCKED |
| T7 | Firestore rules tests | - | BLOCKED (no emulator; syntax check only) |
| T8 | `npm audit`, `functions` | N | PASS, 0 vulnerabilities |
| T9 | `npm audit`, `firestore-tests` (test tooling only) | N | FAIL, 7 moderate, inherited from `firebase-tools` |

## Functional
"Logic" means the unit tests in T1. Every screen-level test is BLOCKED because nothing can be installed.

| ID | Feature | Logic or data | On screen or live |
|---|---|---|---|
| F1 | Registration and login | PASS (validation, error mapping) | BLOCKED |
| F2 | Profile sync and sign-out | PASS | BLOCKED |
| F3 | Dashboard | PASS (ViewModel load and retry) | BLOCKED |
| F4 | Language switching | PASS (string coverage, B8) | BLOCKED |
| F5 | Class, subject, chapter selection | PASS (navigation routes, sample data T5) | BLOCKED |
| F6 | Learning content | PASS (content pack, T5) | BLOCKED |
| F7 | Bookmarks, notes, progress | PASS (migration, sync merge, T4) | BLOCKED |
| F8 | Search | PASS (query, T5) | BLOCKED |
| F9 | Audio | PASS (scripts, formulas, timer, library) | BLOCKED |
| F10 | MCQ and audio quiz | PASS | BLOCKED |
| F11 | Previous-year papers | PASS (catalogue of links only) | BLOCKED |
| F12 | Mock test | PASS (selection, scoring, timer, persistence codec) | BLOCKED |
| F13 | Analytics | PASS | BLOCKED |
| F14 | Profile and settings | PASS (limits) | BLOCKED |

## API (Cloud Functions)
| ID | Category | Result |
|---|---|---|
| A1 | Positive, negative, boundary and invalid input | PASS (T2) |
| A2 | Authentication and reviewer authorisation in handlers | PASS (T2) |
| A3 | Response validation, service errors, rate limits | PASS (T2) |
| A4 | App Check enforcement, deployed callables | BLOCKED |
| A5 | Network failures from the app | BLOCKED (error mapping covered by T1) |

## AI
| ID | Check | Result |
|---|---|---|
| AI1 | Invented quotes rejected, unsupported answers handled, checker pass, duplicates, wrong language | PASS with mocked model output (T2) |
| AI2 | Factual correctness, source alignment, explanation quality with a real model | BLOCKED |
| AI3 | Tamil and English translation quality | BLOCKED (needs a native reader and a real model) |

## Audio
| ID | Check | Result |
|---|---|---|
| AU1 | Tamil and English pronunciation | BLOCKED |
| AU2 | Background, lock screen, Bluetooth, interruptions, resume | BLOCKED |
| AU3 | Offline generation and playback on a device | BLOCKED |

## Security
See `SECURITY_REPORT.md`.

## Performance
| ID | Check | Result |
|---|---|---|
| P1 | Startup, navigation, database query time, API response time | BLOCKED |
| P2 | Audio generation and playback, large question sets | BLOCKED |
| P3 | Memory and battery | BLOCKED |

## Device testing
BLOCKED for all devices and API levels. Minimum matrix before release: API 24, 34 and 36; one low-memory phone; one Bluetooth headset; one phone without a Tamil voice.

## Observations (low severity, not changed)
1. `AuthViewModel.submit` and `TestHubViewModel` do not catch unexpected non-I/O exceptions.
2. `McqPracticeScreen` sizes saved answers to the question count; a content change while a saved state exists could mismatch them.
