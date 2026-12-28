# Phase completion reports

## Phase 1: VERIFIED
CI run #1 (commit 2ce00dd, branch phase1) succeeded: build, unit tests, lint, instrumented tests on API 24, 34 and 36. Installed on a real phone; Home and Learn worked. Listen, Practice and Profile, Back, Tamil, dark mode and large font have not been reported for the phone.

## Phase 2: VERIFIED
Reported by the user: Android CI run #2 (branch phase2) green; on the phone, language persists after restart, light and dark themes, all tabs and Back, and Tamil at the largest font all passed. The tables below describe the state when it was written, before that run.

1. The 24 screens of brief section 6 (the splash screen is the AndroidX system splash).
2. Bottom navigation, with each tab keeping its own screens.
3. In-app language (system, English, Tamil) through AppCompat per-app locales.
4. In-app theme (system, light, dark), stored with DataStore.
5. Reusable Material 3 components, including loading, empty and error states.
6. Dashboard with all sections in the brief.
7. "Coming soon" wording; no development phase numbers in the app.

### What is real and what is not
| Area | Behaviour now |
|---|---|
| Onboarding, language, theme, name, class, daily target, bookmarks, last subject, playback speed | Work and are stored on the device |
| Login, registration, password reset | Input is validated; nothing is sent or saved |
| Chapters | Coming soon, with a labelled sample path |
| Topics, lesson, questions, quiz, test, result | Labelled sample data, not NCERT content; scores are not saved |
| Audio and player | Coming soon; transport buttons are disabled |
| AI assistant | No service connected; the question is not sent |
| Previous-year questions | None shown until verified ones exist |
| Analytics, downloads | Empty states; no invented figures |

| Requirement | Status |
|---|---|
| All screens compile | NOT RUN |
| Navigation, language and theme switching | NOT RUN |
| No major UI crashes | NOT RUN |
| Compose UI tests | Written, NOT RUN |

## Phase 3: implemented, not verified
1. Email and password registration, sign-in, sign-out, password reset and restored sessions (Firebase Authentication).
2. Localised validation and error messages in English and Tamil.
3. Signed-in and signed-out states on the Profile screen.
4. Name, language, class, daily target and playback speed stored at `users/{uid}`.
5. `firestore.rules`: owner-only access with field validation; rules tests.
6. App Check: debug provider (debug), Play Integrity (release); enforcement is off unless enabled in the console.
7. Builds without `google-services.json`; account screens then say sign-in is not configured.

| Requirement (brief section 7) | Test | Status |
|---|---|---|
| Valid registration | FirebaseAccountTest (emulator) | NOT RUN |
| Valid and invalid login | FirebaseAccountTest | NOT RUN |
| Empty-field validation | AuthScreensTest | NOT RUN |
| Password reset | FirebaseAccountTest | NOT RUN |
| Logout | FirebaseAccountTest | NOT RUN |
| Session persistence | SessionPersistenceTest, across process restarts | NOT RUN |
| Unauthorised access | rules.test.js and FirebaseAccountTest | NOT RUN |
| Live Firebase project, password reset email, App Check | manual | BLOCKED (no project) |

## Phase 4: implemented, not verified
1. Room database (version 2) with indexes, foreign keys, exported schema setting and a 1 to 2 migration without destructive fallback.
2. Tables for classes, subjects, books, chapters, topics, concepts, source documents, summaries, questions, answers, translations, bookmarks, progress, notes, reading positions, audio lessons, downloads, examination records and content versions.
3. Content pack import from JSON with validation, stable IDs, versions and source details (docs/CONTENT_FORMAT.md).
4. Repositories replace the in-memory class list and resource-based sample content.
5. Bookmarks from earlier versions move from DataStore into Room.
6. Search in Tamil and English, filtered by class and subject.

| Requirement (brief section 8) | Test | Status |
|---|---|---|
| Classes, subjects, chapters, topics load | ContentDatabaseTest | NOT RUN |
| Local database works | ContentDatabaseTest | NOT RUN |
| Data survives restart | ContentDatabaseTest (close and reopen) | NOT RUN |
| Offline access | Content is inside the app; manual airplane-mode check | NOT RUN |
| Migration | MigrationTest | NOT RUN |
| Pack format and sample content | ContentPackTest | Passed outside Gradle |

Not done: cloud synchronisation of content (no approved content to distribute) and of study data.

## Phase 5: implemented, not verified
1. Chapter screen with summary, one-line, short and detailed questions, facts, definitions, formulas, dates and events, exam points and revision notes; topic explanations with concepts.
2. Tamil and English linked by ID; the reading position is a list item number, so it is independent of language.
3. Continue reading, bookmarks, search, personal notes, mark as completed, chapter percentage.
4. Practice quiz and sample test read their questions from the database.

| Requirement (brief section 9) | Test | Status |
|---|---|---|
| Content displays | AppNavigationTest, ContentDatabaseTest | NOT RUN |
| Languages linked | ContentPackTest | Passed outside Gradle |
| Bookmarks and completion persist | ContentDatabaseTest | NOT RUN |
| Offline lessons open | Manual | NOT RUN |
| Progress calculation | StudyRulesTest | Passed outside Gradle |
| Position kept on language change; small and large screens | Manual | NOT RUN |

## Phase 6: implemented, not verified; live AI BLOCKED
1. Cloud Functions: doubt assistant, question generation, review and pending list (`functions/`).
2. Approved-source grounding, quote verification, structured output, checking pass, duplicate and translation checks, rate limits, App Check.
3. App: assistant with follow-ups in Tamil and English, AI practice from reviewed questions only.

Verified only with mocks: secure invocation logic, JSON parsing, invalid output, failures, duplicates, language checks, source grounding. Not verified: real model behaviour.

## Phase 7: implemented, not verified
1. Lesson scripts with formula-to-speech, on-device Tamil and English TTS to files, cache with regeneration on content change.
2. Media3 background service, speeds, resume, bookmarks, playlists, sleep timer, downloads.
3. Spoken multiple-choice quiz with a safety notice.

No audio has been generated or played.

## Phase 8: implemented, not verified
1. Chapter, subject, full syllabus and daily tests, and practice tests with 13 examination paper patterns from docs/pyq (source and check date shown).
2. Timer, question palette, previous and next, mark for review, clear, confirmed submit, review with explanations.
3. Configurable marks and negative marking for custom tests, computed with exact fractions.
4. Attempts stored in Room on every change; time is recomputed from device clocks after process death.
5. Previous-year screen with links to official pages only, showing how each was checked. No question text and no PYQ test.

## Phase 9: implemented, not verified
1. Dashboard from stored activity only: lessons, attempts, accuracy, subjects, chapters, weak and strong, daily time, seven days, mock scores.
2. Rule-based suggestions (not an AI model): weak chapters, revisits, today's target, revision audio playlist.
3. Offline-first sync of bookmarks, completion, notes, results and study time to the student's own documents, with rules and tests.
4. Sign-out confirmation.

Database version 4, with a migration from 3 that queues existing bookmarks, completion and notes for upload.
