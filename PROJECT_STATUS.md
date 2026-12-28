# Project status

| Field | Value |
|---|---|
| Current phase | 3: Authentication and student profile |
| Phase 1 status | **VERIFIED** |
| Phase 2 status | **VERIFIED** (user-reported, see below) |
| Phase 3 status | Source written, **not built or tested** |
| Completed (verified) phases | 1, 2 |
| Build status | Phase 2: passed. Phase 3: NOT RUN |
| Test status | Phase 2: passed in CI. Phase 3: 14 pure Kotlin tests passed outside Gradle; everything else NOT RUN |
| Next phase | 4, only after Phase 3 is VERIFIED |

## Phase 2 evidence (reported by the user, not observed by the development agent)
Android CI run #2 (branch `phase2`) was green. On-phone checks passed: language persists after restart, light and dark themes, all tabs and Back, and Tamil at the largest font size.

## Phase 3 gate
1. A green CI run, including the `Firestore security rules tests` and `Account tests` jobs.
2. A Firebase project set up as in the README, then on a phone: register, sign out, sign in, wrong password, password reset email, close and reopen (still signed in), profile visible in Firestore.

## External dependencies
- Firebase project and `app/google-services.json`: **not yet available** (the user is creating it). Live Firebase behaviour is BLOCKED until then.
- GitHub Actions for building and for the Firebase emulators: the development workspace cannot reach the Android package repositories or download the Firestore emulator.
- Not needed yet: approved NCERT material (Phase 4), Claude API (Phase 6), TTS (Phase 7).
