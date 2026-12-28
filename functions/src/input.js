/** Validation of everything the app sends. Nothing here is trusted. */
import { invalid } from './errors.js';

export const LIMITS = Object.freeze({
  questionChars: 500,
  historyTurns: 6,
  historyChars: 2000,
  questionsPerRequest: 5,
});

export const LANGUAGES = ['en', 'ta'];
export const STYLES = ['simple', 'example', 'steps'];
export const QUESTION_TYPES = [
  'BASIC', 'CONCEPT', 'APPLICATION', 'DIFFICULT', 'STATEMENT',
  'ASSERTION_REASON', 'MATCH', 'NUMERICAL', 'EXAM_LEVEL',
];
export const DIFFICULTIES = ['EASY', 'MEDIUM', 'HARD'];
const ID_PATTERN = /^[a-z0-9_-]{1,64}$/;

function object(data) {
  if (data === null || typeof data !== 'object' || Array.isArray(data)) throw invalid('Missing request data.');
  return data;
}

export function id(value, name) {
  if (typeof value !== 'string' || !ID_PATTERN.test(value)) throw invalid(`${name} is not a valid ID.`);
  return value;
}

function text(value, name, max) {
  if (typeof value !== 'string') throw invalid(`${name} must be text.`);
  // Control characters other than newline and tab have no place in a question.
  const clean = value.replace(/[\u0000-\u0008\u000B-\u001F\u007F]/g, ' ').trim();
  if (!clean) throw invalid(`${name} is empty.`);
  if (clean.length > max) throw invalid(`${name} is longer than ${max} characters.`);
  return clean;
}

function oneOf(value, allowed, name) {
  if (!allowed.includes(value)) throw invalid(`${name} must be one of ${allowed.join(', ')}.`);
  return value;
}

export function parseDoubtRequest(data) {
  const body = object(data);
  const history = body.history ?? [];
  if (!Array.isArray(history) || history.length > LIMITS.historyTurns) {
    throw invalid(`history must be a list of at most ${LIMITS.historyTurns} turns.`);
  }
  return {
    chapterId: id(body.chapterId, 'chapterId'),
    language: oneOf(body.language, LANGUAGES, 'language'),
    style: oneOf(body.style ?? 'simple', STYLES, 'style'),
    question: text(body.question, 'question', LIMITS.questionChars),
    history: history.map((turn) => ({
      role: oneOf(object(turn).role, ['student', 'assistant'], 'history role'),
      text: text(turn.text, 'history text', LIMITS.historyChars),
    })),
  };
}

export function parseGenerateRequest(data) {
  const body = object(data);
  const count = body.count ?? 3;
  if (!Number.isInteger(count) || count < 1 || count > LIMITS.questionsPerRequest) {
    throw invalid(`count must be 1 to ${LIMITS.questionsPerRequest}.`);
  }
  return {
    chapterId: id(body.chapterId, 'chapterId'),
    type: oneOf(body.type, QUESTION_TYPES, 'type'),
    difficulty: oneOf(body.difficulty, DIFFICULTIES, 'difficulty'),
    count,
  };
}

export function parseReviewRequest(data) {
  const body = object(data);
  if (typeof body.questionId !== 'string' || !/^ai_[a-f0-9-]{36}$/.test(body.questionId)) {
    throw invalid('questionId is not valid.');
  }
  return {
    questionId: body.questionId,
    decision: oneOf(body.decision, ['approve', 'reject'], 'decision'),
    note: body.note ? text(body.note, 'note', 500) : '',
  };
}
