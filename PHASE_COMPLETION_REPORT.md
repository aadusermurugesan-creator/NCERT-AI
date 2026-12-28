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
