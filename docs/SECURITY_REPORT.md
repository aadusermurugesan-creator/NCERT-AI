# Security report (28 December 2026)

## Overview
Static review of the app, `functions/`, `firestore.rules`, the CI workflow and Git history, plus the mocked function tests. No penetration test and no live service test ran.

## Results
| ID | Area | Result | Notes |
|---|---|---|---|
| S1 | Secrets in the working tree, full Git history and phase archives (pattern scan) | PASS | Only `functions/.env.example` matched by name; it holds no secret. A pattern scan cannot find every secret. |
| S2 | No Claude key in the app | PASS (review) | The key is a Functions secret. |
| S3 | Function authentication and reviewer claim | PASS (mocked tests) | Live behaviour BLOCKED. |
| S4 | Input validation in functions | PASS (mocked tests) | IDs, lengths, enums, control characters. |
| S5 | Error messages | PASS (review) | Clients receive safe messages; unexpected errors become `internal`. |
| S6 | Firestore rules | PASS (review only); tests BLOCKED | Deny by default, owner-only user data, server-only AI collections, published list capped at 50. |
| S7 | Manifest | PASS (review) | Backup off. The exported playback service accepts only files in the app's own audio folder. |
| S8 | Cleartext traffic | PASS (review) | Debug build only, for the local emulator. |
| S9 | Dependency audit | `functions` PASS; `firestore-tests` FAIL | 7 moderate findings in test tooling; not shipped. Do not run `npm audit fix --force`: it downgrades `firebase-tools`. |
| S10 | Release hardening | FAIL | No signing configuration and no code shrinking. |
| S11 | App Check, session expiry, live authorisation | BLOCKED | Needs a Firebase project. |

## Risks and actions
| # | Severity | Risk (OWASP API 2023) | Action |
|---|---|---|---|
| 1 | High | A credential was shared in a chat message during the project. | Revoke it now and issue a new one. Never paste keys into chat, source or documents. The app's functions expect an Anthropic key, entered only at the `secrets:set` prompt. |
| 2 | Medium | Unbounded total Claude cost (API4, API6). Limits are per account, anyone can register, and there is no global cap. | Set a monthly spend limit in the Claude console, keep App Check enforced, set a budget alert. Before public launch, add a global daily limit or require a verified email for `askDoubt`. |
| 3 | Medium | No email verification (API2). | Add verification before public launch. |
| 4 | Medium | No account deletion. Google Play requires it. | Implement in-app deletion of the account and its Firestore data. |
| 5 | Low | An account can create an unlimited number of its own study documents; the rules do not check the items inside `results.chapters`. | Monitor usage; tighten the rules or move writes to a function if abused. |
| 6 | Low | Code is not shrunk or obfuscated (`isMinifyEnabled = false`). | Enable R8 and test the release build. |
| 7 | Low | GitHub Actions use major-version tags; no Gradle dependency verification. | Pin commit SHAs and add `gradle/verification-metadata.xml`. |
| 8 | Low | Firestore's offline cache keeps a signed-out profile in private storage. | Clear persistence on sign-out. |

`google-services.json` contains an API key that identifies the project; it is not a server secret. Restrict it in Google Cloud to this package and signing certificate.
