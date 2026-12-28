# Known issues and risks

| ID | Severity | Issue |
|---|---|---|
| 1 | High | Phases 3 to 7 have not been compiled by the Android toolchain, linted or run. Expect errors on the first build. |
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
| 23 | Low | Examination tables exist but no screen uses them yet (Phase 8). Quiz and test scores are still not saved. |
| 24 | Low | Search is a substring match (no ranking or stemming), limited to 50 results. Case is ignored for English letters only. |
| 25 | Low | Reading position is stored per list item, not per line. "Continue reading" on a chapter appears only for the most recently read chapter. |
| 26 | Low | A content pack cannot be removed once imported without a code change. |
| 27 | Low | No Compose test covers notes, bookmarks, completion or a language change on a lesson screen; the repositories are covered by instrumented tests. |
| 28 | High (blocked) | Live AI has never run: no Claude call, deployed function or App Check token has been tried. |
| 29 | Medium | AI checks reduce wrong answers but cannot prove them right. A person must review generated questions; doubt answers are not reviewed. |
| 30 | Medium | Cost: each student is limited, but there is no global daily cap, and anyone can register. Set spend limits and keep App Check enforced. |
| 31 | Medium (risk) | Media3 1.11.2 and firebase-functions have not been built in this project. Background, lock screen, Bluetooth and interruption behaviour are untested. |
| 32 | Medium | Tamil pronunciation, unit words and formula wording are a draft; they depend on the phone's voice and need a native listener. |
| 33 | Medium | Lessons are stored as uncompressed WAV with no size limit or automatic clean-up. Every played lesson stays until deleted. |
| 34 | Low | Audio is generated only while the app process lives; a long download stops if Android ends it, and is then marked failed. |
| 35 | Low | After the app is closed and the service stops, a Bluetooth play button does not restart the last lesson. |
| 36 | Low | The audio quiz stops if the screen is turned off or left, and uses only questions on the device (not AI ones). |
| 37 | Low | No previous-year question audio: there are no verified questions. |
| 38 | Low | Daily revision takes the last-read chapter, then others in class order (5 at most); it does not use performance data (Phase 9). |
| 39 | Low | The assistant conversation is not saved, and retrieval is lexical within one chosen chapter. |

## To resolve before later phases
- Approved and licensed NCERT source material (Phase 4). Do not copy textbook content without permission.
- Firebase project (Blaze for functions) and an Anthropic API key held as a Functions secret. No keys go into the APK.
