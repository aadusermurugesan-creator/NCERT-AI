/**
 * Administrator tasks, run on a trusted machine with Application Default Credentials
 * (gcloud auth application-default login) and GCLOUD_PROJECT set.
 *
 *   node scripts/admin.js seed <content-pack.json>   upload approved source material
 *   node scripts/admin.js reviewer <email>           let an account review questions
 *   node scripts/admin.js generate <chapterId> <TYPE> <DIFFICULTY> [count]
 *   node scripts/admin.js pending                    list questions awaiting review
 *   node scripts/admin.js approve|reject <questionId> [note]
 *
 * "generate" also needs ANTHROPIC_API_KEY in the environment of that terminal only.
 */
import { readFileSync } from 'node:fs';
import { initializeApp } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { getFirestore } from 'firebase-admin/firestore';
import { createClaude } from '../src/claude.js';
import { readConfig } from '../src/config.js';
import { sourcesFromPack } from '../src/contentPack.js';
import { parseGenerateRequest, parseReviewRequest } from '../src/input.js';
import { generateQuestions } from '../src/questions.js';
import { reviewQuestion } from '../src/review.js';
import { createFirestoreStore } from '../src/store.js';

initializeApp();
const db = getFirestore();
const store = createFirestoreStore(db);
const [command, ...args] = process.argv.slice(2);

if (command === 'seed') {
  const sources = sourcesFromPack(JSON.parse(readFileSync(args[0], 'utf8')));
  for (const source of sources) await db.collection('approvedContent').doc(source.chapterId).set(source);
  console.log(`Uploaded ${sources.length} chapter(s).`);
} else if (command === 'reviewer') {
  const user = await getAuth().getUserByEmail(args[0]);
  await getAuth().setCustomUserClaims(user.uid, { ...user.customClaims, reviewer: true });
  console.log('Done. The account must sign in again.');
} else if (command === 'generate') {
  const request = parseGenerateRequest({
    chapterId: args[0], type: args[1], difficulty: args[2], count: Number(args[3] ?? 3),
  });
  const claude = createClaude({ apiKey: process.env.ANTHROPIC_API_KEY });
  const result = await generateQuestions({ store, claude, config: readConfig() }, request);
  console.log(`Saved ${result.questions.length} pending question(s).`, result.rejected);
} else if (command === 'pending') {
  console.log(JSON.stringify(await store.listPending(), null, 2));
} else if (command === 'approve' || command === 'reject') {
  const request = parseReviewRequest({ questionId: args[0], decision: command, note: args[1] });
  console.log(await reviewQuestion({ store }, request, 'admin-script'));
} else {
  console.error('Unknown command. See the comment at the top of scripts/admin.js.');
  process.exitCode = 1;
}
