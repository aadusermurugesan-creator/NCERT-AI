/** Request handling without the Firebase wiring, so that it can be tested with mocks. */
import { answerDoubt } from './assistant.js';
import { AppError } from './errors.js';
import { parseDoubtRequest, parseGenerateRequest, parseReviewRequest } from './input.js';
import { generateQuestions } from './questions.js';
import { enforceRateLimit } from './rateLimit.js';
import { requireReviewer, reviewQuestion } from './review.js';

function requireUser(request) {
  const uid = request.auth?.uid;
  if (!uid) throw new AppError('unauthenticated', 'Sign in to use the assistant.');
  return uid;
}

export function createHandlers({ store, claude, config }) {
  return {
    async askDoubt(request) {
      const uid = requireUser(request);
      const input = parseDoubtRequest(request.data);
      await enforceRateLimit(store, uid, 'askDoubt');
      return answerDoubt({ store, claude: claude(), config }, input);
    },
    async generateQuestions(request) {
      const uid = requireUser(request);
      requireReviewer(request.auth);
      const input = parseGenerateRequest(request.data);
      await enforceRateLimit(store, uid, 'generateQuestions');
      return generateQuestions({ store, claude: claude(), config }, input);
    },
    async reviewQuestion(request) {
      const uid = requireUser(request);
      requireReviewer(request.auth);
      return reviewQuestion({ store }, parseReviewRequest(request.data), uid);
    },
    async listPendingQuestions(request) {
      requireUser(request);
      requireReviewer(request.auth);
      return { questions: await store.listPending() };
    },
  };
}
