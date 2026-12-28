import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isDuplicate } from '../src/duplicates.js';
import { candidateProblems, generateQuestions } from '../src/questions.js';
import { reviewQuestion } from '../src/review.js';
import { config, fakeClaude, goodCandidate, goodVerdict, memoryStore, motion } from './fakes.js';

const request = { chapterId: 'sample_ch_motion', type: 'NUMERICAL', difficulty: 'EASY', count: 2 };
let counter = 0;
const newId = () => `00000000-0000-0000-0000-${String(++counter).padStart(12, '0')}`;
const generate = (store, claude) => generateQuestions({ store, claude, config, newId, now: () => 1 }, request);

test('stores a checked question as pending with every required field', async () => {
  const store = memoryStore();
  const result = await generate(store, fakeClaude({ questions: [goodCandidate] }, goodVerdict));
  const [question] = result.questions;
  for (const field of [
    'id', 'classLevel', 'subject', 'chapterId', 'topicId', 'languages', 'type', 'difficulty',
    'text', 'options', 'correctIndex', 'explanation', 'sourceReference', 'reviewStatus', 'model', 'contentVersion',
  ]) assert.notEqual(question[field], undefined, field);
  assert.equal(question.reviewStatus, 'PENDING');
  assert.equal(question.origin, 'AI_PRACTICE');
  assert.equal(question.topicId, 'sample_topic_2');
  assert.equal(question.options.length, 4);
  assert.equal(store.published.size, 0);
});

test('the checker is not told the marked answer', async () => {
  const claude = fakeClaude({ questions: [goodCandidate] }, goodVerdict);
  await generate(memoryStore(), claude);
  assert.ok(!claude.calls[1].messages[0].content.includes('correctIndex'));
});

test('rejects malformed, ungrounded and mistranslated candidates', () => {
  const problems = (change) => candidateProblems({ ...goodCandidate, ...change }, motion.passages);
  assert.deepEqual(problems({}), []);
  assert.notDeepEqual(problems({ en: { ...goodCandidate.en, options: ['a', 'b', 'c'] } }), []);
  assert.notDeepEqual(problems({ en: { ...goodCandidate.en, options: ['a', 'a', 'b', 'c'] } }), []);
  assert.notDeepEqual(problems({ correctIndex: 4 }), []);
  assert.notDeepEqual(problems({ quote: 'This sentence is not in the book.' }), []);
  assert.notDeepEqual(problems({ ta: goodCandidate.en }), []);
  const wrongNumber = { ...goodCandidate.ta, question: goodCandidate.ta.question.replace('60', '16') };
  assert.notDeepEqual(problems({ ta: wrongNumber }), []);
});

test('drops duplicates within a batch and against stored questions', async () => {
  const store = memoryStore();
  const first = await generate(store, fakeClaude({ questions: [goodCandidate, goodCandidate] }, goodVerdict));
  assert.equal(first.questions.length, 1);
  assert.deepEqual(first.rejected, [['duplicate']]);
  const second = await generate(store, fakeClaude({ questions: [goodCandidate] }));
  assert.equal(second.questions.length, 0);
});

test('questions that differ only in figures are not duplicates', () => {
  assert.equal(isDuplicate('What is 2 + 3?', ['What is 2 + 4?']), false);
  assert.equal(isDuplicate('What is the SI unit of speed?', ['What is the SI unit of speed ?']), true);
});

test('drops a question the checker answers differently', async () => {
  const result = await generate(memoryStore(), fakeClaude({ questions: [goodCandidate] }, { ...goodVerdict, answerIndex: 1 }));
  assert.equal(result.questions.length, 0);
});

test('an unusable reply is an error', async () => {
  await assert.rejects(generate(memoryStore(), fakeClaude({ nothing: true })), { code: 'internal' });
});

test('only approval publishes, once, and only for the same content version', async () => {
  const store = memoryStore();
  const { questions: [question] } = await generate(store, fakeClaude({ questions: [goodCandidate] }, goodVerdict));
  const decide = (decision) => reviewQuestion({ store }, { questionId: question.id, decision, note: 'n' }, 'rev');

  store.sources.get('sample_ch_motion').contentVersion += 1;
  await assert.rejects(decide('approve'), { code: 'failed-precondition' });
  store.sources.get('sample_ch_motion').contentVersion -= 1;

  await decide('approve');
  const published = store.published.get(question.id);
  assert.equal(published.reviewStatus, 'APPROVED');
  assert.equal(published.reviewedBy, undefined);
  await assert.rejects(decide('reject'), { code: 'failed-precondition' });
});
