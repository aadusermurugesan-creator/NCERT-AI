# Release checklist

Status at 28 December 2026. Tick an item only after it has been executed.

## Build
1. [ ] GitHub Actions passes all jobs (BLOCKED)
2. [ ] Room schema files committed (BLOCKED)
3. [ ] R8 enabled and release build tested (not implemented)
4. [ ] `versionCode` and `versionName` set for release (now 1 / 0.1.0)
5. [ ] Signed APK and AAB produced with a backed-up keystore (BLOCKED)

## Quality
6. [ ] Instrumented and Firestore rules tests pass (BLOCKED)
7. [ ] Device matrix, audio, performance and accessibility tests (BLOCKED)
8. [ ] Native review of Tamil text and pronunciation
9. [ ] Licensed, approved study content and reviewed questions

## Security and services
10. [ ] Exposed credential revoked
11. [ ] Rules and functions deployed; App Check enforced and verified
12. [ ] Claude spend limit and Firebase budget alert set
13. [ ] Email verification and global AI limit (not implemented)

## Play Store
14. [ ] In-app and web account deletion (not implemented)
15. [ ] Privacy policy published; Data safety form completed (email, name, study activity, questions sent to the AI service)
16. [ ] Content rating and target audience declared; the users include children (classes 6 to 12), so review the Families policy
17. [ ] AI-generated content disclosure and a way to report an answer (not implemented)
18. [ ] Confirm permission to use the "NCERT" name; the listing must not imply an official app
19. [ ] Icon, feature graphic, screenshots, English and Tamil descriptions
20. [ ] Foreground service (media playback) declaration
21. [ ] Internal testing track before production
