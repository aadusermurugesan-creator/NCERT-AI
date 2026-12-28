# Known issues and risks

| ID | Severity | Issue |
|---|---|---|
| 1 | High | Phase 2 has not been compiled, linted or tested. Expect possible errors on the first build. |
| 2 | Medium (risk) | appcompat 1.8.0 and datastore 1.3.0 are new to the build and unproven with the existing versions. |
| 3 | Medium | Tamil text is a draft and needs review by a native reader. |
| 4 | Medium (risk) | Long Tamil labels and large fonts have not been checked on a device. |
| 5 | Low | Language persistence across a full app restart has no automated test. |
| 6 | Low | No Compose test forces the curriculum error state on screen (the ViewModel retry has a unit test). |
| 7 | Low | No dependency verification or locking; the wrapper distribution is checksum-pinned. |
| 8 | Low | GitHub Actions are pinned to major tags, not commit SHAs. |
| 9 | Low | Debug APKs from different machines may have different signing keys, so an update can require uninstalling first. |
| 10 | Note | Release signing and code shrinking are not configured (Phase 10). |
| 11 | Low | The wrapper JAR is from Gradle 8.14.9 while the distribution is 9.5.1. |
| 12 | Low | Room, networking and MockK are deferred to the phases that use them. |

## To resolve before later phases
- Approved and licensed NCERT source material (Phase 4). Do not copy textbook content without permission.
- Firebase project (Phase 3) and Claude API access behind a cloud function (Phase 6). No keys go into the APK.
