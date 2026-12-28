# Known issues at Phase 10

The full register is [`../KNOWN_ISSUES.md`](../KNOWN_ISSUES.md); numbers below refer to it.

## Release blockers
| # | Issue | Register |
|---|---|---|
| 1 | Phases 3 to 9 have never been compiled, linted or run by the Android toolchain. No APK or AAB exists. | 1, 2, 19, 31 |
| 2 | Only sample content: two chapters and three MCQs. | 20, 42 |
| 3 | No verified previous-year question bank; the app links to official pages only. | 40, 41 |
| 4 | No live Firebase or Claude service has been tried. | 28, 43 |
| 5 | No in-app account deletion. | 15 |
| 6 | No release signing or code shrinking. | 10 |
| 7 | No Play Store listing assets or privacy policy. | - |

## Important before a public launch
| # | Issue | Register |
|---|---|---|
| 1 | No global cap on AI cost; no email verification. | 30, 16 |
| 2 | Tamil text and pronunciation need a native reviewer. | 3, 32 |
| 3 | AI answers can be wrong; a person must review generated questions. | 29 |
| 4 | The account profile overwrites the device profile on sign-in. | 14 |
| 5 | Audio files are uncompressed with no size limit. | 33 |

## Found in this QA pass
1. `firestore-tests` tooling has 7 moderate `npm audit` findings (not shipped).
2. Two low-severity robustness items; see "Observations" in `QA_EXECUTION_REPORT.md`.
