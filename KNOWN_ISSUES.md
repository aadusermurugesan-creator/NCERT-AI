# Known issues and risks

| ID | Severity | Issue |
|---|---|---|
| 1 | Blocker | The project has never been synced, built, tested or run. Expect possible compile or configuration errors on the first build. |
| 2 | High (risk) | The dependency set is not proven to work together, in particular Kotlin 2.4.21 with KSP 2.3.13 and Hilt 2.61, and compileSdk 37.1. |
| 3 | Medium | Tamil text is a draft and needs review by a native reader. |
| 4 | Medium (risk) | Five bottom bar labels in Tamil may be truncated on narrow screens or with large fonts. |
| 5 | Low | No dependency verification or locking is configured; the wrapper distribution is checksum-pinned. |
| 6 | Low | GitHub Actions are pinned to major tags, not commit SHAs. |
| 7 | Low | Debug APKs from different machines may have different signing keys, so an update can require uninstalling first. |
| 8 | Note | Release signing and code shrinking are not configured (Phase 10). |
| 9 | Low | The wrapper JAR is from Gradle 8.14.9 while the distribution is 9.5.1; regenerate it after the first successful build. |
| 10 | Low | Some packages in brief section 5 and the Room, DataStore, networking and MockK dependencies are deferred to the phases that use them. |
| 11 | Low | No tests yet for Tamil screens, dark theme or activity recreation. |

## To resolve before later phases
- Approved and licensed NCERT source material (Phase 4). Do not copy textbook content without permission.
- Firebase project (Phase 3) and Claude API access behind a cloud function (Phase 6). No keys go into the APK.
