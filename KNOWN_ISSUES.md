# Known issues and risks

| ID | Severity | Issue |
|---|---|---|
| 1 | High | Phases 3 to 5 have not been compiled by the Android toolchain, linted or run. Expect errors on the first build. |
| 2 | Medium (risk) | Firebase BoM 35.3.0 and google-services 4.6.0 are unproven with this toolchain. |
| 3 | Medium | Tamil text is a draft and needs review by a native reader. |
| 4 | Medium (risk) | Long Tamil labels and large fonts have not been checked on a device. |
| 5 | Low | Language persistence across a full app restart has no automated test (passed manually). |
| 6 | Low | No Compose test forces the curriculum error state on screen (the ViewModel retry has a unit test). |
| 7 | Low | No dependency verification or locking; the wrapper distribution is checksum-pinned. |
| 8 | Low | GitHub Actions are pinned to major tags, not commit SHAs. |
| 9 | Low | Debug APKs from different machines may have different signing keys, so an update can require uninstalling first. |
| 10 | Note | Release signing and code shrinking are not configured (Phase 10). |
| 11 | Low | The wrapper JAR is from Gradle 8.14.9 while the distribution is 9.5.1. |
| 12 | Low | Networking libraries and MockK are deferred to the phases that use them. |
| 13 | **High** | Signing out (or switching account) permanently deletes bookmarks, notes and lesson progress: they are not copied to the account. The Profile screen says so, but does not ask for confirmation. |
| 14 | Medium | On sign-in the account profile replaces the device profile, including language. Changes made while a sync had failed can be overwritten at the next start. |
| 15 | Medium | No account deletion in the app. Google Play requires it before publishing. |
| 16 | Low | No email verification; anyone can register an address they do not own. |
| 17 | Low | Firestore's offline cache keeps a signed-out user's profile in the app's private storage. |
| 18 | Low | The Compose account tests cover the forms, not the signed-in Profile screen or navigation after sign-in. |
| 19 | Medium (risk) | Room 2.8.5 with KSP 2.3.13 and Kotlin 2.4.21, and kotlinx-serialization 1.12.0, have not been resolved or built together. |
| 20 | Medium | Only development sample content exists: two sample chapters. Most classes and subjects show "coming soon". |
| 21 | Low | `app/schemas/` is empty until the first build. The migration test builds version 1 from SQL kept in the test, because version 1 was never released or exported. |
| 22 | Low | No cloud synchronisation of content or study data (progress sync is Phase 9). |
| 23 | Low | Audio, download and examination tables exist but no screen uses them yet (Phases 7 and 8). Quiz and test scores are still not saved. |
| 24 | Low | Search is a substring match (no ranking or stemming), limited to 50 results. Case is ignored for English letters only. |
| 25 | Low | Reading position is stored per list item, not per line. "Continue reading" on a chapter appears only for the most recently read chapter. |
| 26 | Low | A content pack cannot be removed once imported without a code change. |
| 27 | Low | No Compose test covers notes, bookmarks, completion or a language change on a lesson screen; the repositories are covered by instrumented tests. |

## To resolve before later phases
- Approved and licensed NCERT source material (Phase 4). Do not copy textbook content without permission.
- Firebase project (needed to verify Phase 3) and Claude API access behind a cloud function (Phase 6). No keys go into the APK.
