# AI assistant setup (Phase 6)

The app never holds a Claude API key. It calls Cloud Functions, which read the key from a Firebase secret.

**Live AI is BLOCKED** until a Firebase project on the Blaze plan and an Anthropic API key exist. Everything below is untested against real services.

## Deploy
1. Complete the Firebase setup in the README (Authentication, Firestore, `google-services.json`). Firestore and the functions should be near students; the functions run in `asia-south1` (`functions/src/config.js` and `FUNCTIONS_REGION` in the app must match).
2. Upgrade the project to the **Blaze** plan and set a budget alert. Set a monthly spend limit for the key in the Claude console.
3. From the project root (Node 22):
   ```bash
   npm ci --prefix functions
   cp functions/.env.example functions/.env        # edit if needed
   npx firebase-tools functions:secrets:set ANTHROPIC_API_KEY --project YOUR_PROJECT_ID
   npx firebase-tools deploy --only functions,firestore:rules --project YOUR_PROJECT_ID
   ```
   Paste the key only at the prompt. Never put it in a file in this repository.

## Settings (`functions/.env`)
| Name | Default | Meaning |
|---|---|---|
| `CLAUDE_MODEL` | `claude-opus-5-6` | Model that writes answers and questions. `claude-sonnet-5-6` or `claude-haiku-5-5` cost less; test quality first. |
| `CLAUDE_VERIFIER_MODEL` | same as above | Model for the checking pass |
| `ENFORCE_APP_CHECK` | `true` | Rejects requests without App Check. Register the debug token (README) before testing a debug build. |
| `ALLOW_SAMPLE_SOURCES` | `false` | Set `true` only to try the assistant with the development sample |

## Approved material
The server answers only from documents in `approvedContent`, uploaded by an administrator from a content pack. Upload only material you may use.

```bash
cd functions
gcloud auth application-default login
export GCLOUD_PROJECT=YOUR_PROJECT_ID
node scripts/admin.js seed ../app/src/main/assets/content/sample_pack.json
```
Upload again whenever a pack changes, so the server and the app agree.

## Generate and review questions
```bash
node scripts/admin.js reviewer teacher@example.com     # for the callable functions
ANTHROPIC_API_KEY=... node scripts/admin.js generate sample_ch_motion NUMERICAL EASY 3
node scripts/admin.js pending                          # read every question and both languages
node scripts/admin.js approve ai_...                   # or: reject ai_... "reason"
```
Only approved questions reach the app (**Practice > AI practice questions**). They are stored apart from previous-year questions and are never labelled as such.

## Limits and safeguards
- Sign-in required. Per student: 5 questions a minute and 40 a day. Generation: reviewers only.
- Question up to 500 characters, 6 history turns, 5 generated questions per request.
- An answer needs quotes that really occur in the approved text, the right language, and a second model pass. Otherwise the app says the material does not answer it.
- Generated questions are checked for shape, quote, language, matching figures, duplicates and an independent solution. These reduce errors; they do not remove the need for a human reviewer.

## Not included
Retrieval is by shared letter groups, not embeddings. There is no global daily spend cap in code, and no reviewer screen in the app.
