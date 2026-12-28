/** Callable functions. The logic is in src/; this file only connects it to Firebase. */
import { initializeApp } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';
import { defineSecret } from 'firebase-functions/params';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { createClaude } from './src/claude.js';
import { readConfig, REGION } from './src/config.js';
import { AppError } from './src/errors.js';
import { createHandlers } from './src/handlers.js';
import { createFirestoreStore } from './src/store.js';

const anthropicApiKey = defineSecret('ANTHROPIC_API_KEY');
const config = readConfig();

initializeApp();
const handlers = createHandlers({
  store: createFirestoreStore(getFirestore()),
  // Created per request: the secret is readable only while a function runs.
  claude: () => createClaude({ apiKey: anthropicApiKey.value() }),
  config,
});

function callable(name, options = {}) {
  return onCall(
    {
      region: REGION,
      enforceAppCheck: config.enforceAppCheck,
      maxInstances: 10,
      ...options,
    },
    async (request) => {
      try {
        return await handlers[name](request);
      } catch (error) {
        if (error instanceof AppError) throw new HttpsError(error.code, error.message);
        console.error(`${name} failed`, { name: error?.name, message: error?.message });
        throw new HttpsError('internal', 'Something went wrong. Try again.');
      }
    },
  );
}

const usesClaude = { secrets: [anthropicApiKey], timeoutSeconds: 300 };
export const askDoubt = callable('askDoubt', usesClaude);
export const generateQuestions = callable('generateQuestions', { ...usesClaude, timeoutSeconds: 540 });
export const reviewQuestion = callable('reviewQuestion');
export const listPendingQuestions = callable('listPendingQuestions');
