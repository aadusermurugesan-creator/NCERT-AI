// Security rules tests. Run through the Firestore emulator; see README.
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDoc, getDocs, limit, query, serverTimestamp, setDoc, updateDoc, where,
} from 'firebase/firestore';

let env;

const profile = (changes = {}) => ({
  name: 'Student',
  language: 'ta',
  preferredClass: 8,
  dailyTargetMinutes: 30,
  playbackSpeed: 1,
  updatedAt: serverTimestamp(),
  ...changes,
});

const as = (uid) => env.authenticatedContext(uid).firestore();
const anonymous = () => env.unauthenticatedContext().firestore();
const userDoc = (db, uid = 'alice') => doc(db, 'users', uid);

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-pathshala',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (context) => {
    await setDoc(userDoc(context.firestore()), profile());
  });
});

after(async () => {
  await env?.cleanup();
});

describe('owner', () => {
  test('reads, updates and deletes their own profile', async () => {
    await assertSucceeds(getDoc(userDoc(as('alice'))));
    await assertSucceeds(setDoc(userDoc(as('alice')), profile({ language: 'en' })));
    await assertSucceeds(deleteDoc(userDoc(as('alice'))));
  });

  test('creates a profile without a class', async () => {
    const { preferredClass, ...withoutClass } = profile({ language: 'system' });
    await assertSucceeds(setDoc(userDoc(as('bob'), 'bob'), withoutClass));
  });

  test('can use the lowest and highest playback speeds', async () => {
    await assertSucceeds(setDoc(userDoc(as('alice')), profile({ playbackSpeed: 0.75 })));
    await assertSucceeds(setDoc(userDoc(as('alice')), profile({ playbackSpeed: 2 })));
  });
});

describe('unauthorised access', () => {
  test('signed-out users cannot read or write', async () => {
    await assertFails(getDoc(userDoc(anonymous())));
    await assertFails(setDoc(userDoc(anonymous()), profile()));
    await assertFails(deleteDoc(userDoc(anonymous())));
  });

  test("another user cannot read, change or delete someone's profile", async () => {
    await assertFails(getDoc(userDoc(as('mallory'))));
    await assertFails(setDoc(userDoc(as('mallory')), profile()));
    await assertFails(updateDoc(userDoc(as('mallory')), { name: 'x', updatedAt: serverTimestamp() }));
    await assertFails(deleteDoc(userDoc(as('mallory'))));
  });

  test('nobody can list profiles', async () => {
    await assertFails(getDocs(collection(as('alice'), 'users')));
    await assertFails(getDocs(collection(anonymous(), 'users')));
  });

  test('other paths are closed, including under the own document', async () => {
    await assertFails(setDoc(doc(as('alice'), 'admin', 'alice'), { role: 'admin' }));
    await assertFails(setDoc(doc(as('alice'), 'users', 'alice', 'private', 'x'), { a: 1 }));
  });
});

describe('field validation', () => {
  const invalid = {
    'an extra field': { role: 'admin' },
    'a long name': { name: 'x'.repeat(41) },
    'a non-text name': { name: 7 },
    'an unknown language': { language: 'fr' },
    'a class below 6': { preferredClass: 5 },
    'a class above 12': { preferredClass: 13 },
    'a text class': { preferredClass: '8' },
    'an unknown daily target': { dailyTargetMinutes: 31 },
    'a playback speed that is too high': { playbackSpeed: 3 },
    'a client-made timestamp': { updatedAt: new Date(0) },
  };
  for (const [name, changes] of Object.entries(invalid)) {
    test(`rejects ${name}`, async () => {
      await assertFails(setDoc(userDoc(as('alice')), profile(changes)));
    });
  }

  test('rejects a missing required field', async () => {
    const { language, ...incomplete } = profile();
    await assertFails(setDoc(userDoc(as('alice')), incomplete));
  });
});

describe('AI collections', () => {
  beforeEach(async () => {
    await env.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await setDoc(doc(db, 'publishedQuestions', 'q1'), { chapterId: 'c1' });
      await setDoc(doc(db, 'aiQuestions', 'q1'), { chapterId: 'c1' });
      await setDoc(doc(db, 'approvedContent', 'c1'), { approved: true });
      await setDoc(doc(db, 'aiUsage', 'alice_askDoubt'), { dayCount: 1 });
    });
  });

  const published = (db) => query(collection(db, 'publishedQuestions'), where('chapterId', '==', 'c1'), limit(50));

  test('signed-in students read published questions only', async () => {
    await assertSucceeds(getDocs(published(as('alice'))));
    await assertFails(getDocs(published(anonymous())));
    await assertFails(getDocs(collection(as('alice'), 'publishedQuestions')));
    await assertFails(setDoc(doc(as('alice'), 'publishedQuestions', 'q2'), { chapterId: 'c1' }));
    await assertFails(deleteDoc(doc(as('alice'), 'publishedQuestions', 'q1')));
  });

  test('server collections are closed to the app', async () => {
    for (const path of [['aiQuestions', 'q1'], ['approvedContent', 'c1'], ['aiUsage', 'alice_askDoubt']]) {
      await assertFails(getDoc(doc(as('alice'), ...path)));
      await assertFails(setDoc(doc(as('alice'), ...path), { x: 1 }));
      await assertFails(deleteDoc(doc(as('alice'), ...path)));
    }
  });
});

describe('study data', () => {
  const item = (changes = {}) => ({
    type: 'note', itemId: 't1', extra: 'c1', body: 'text', deleted: false, updatedAt: 100, ...changes,
  });
  const result = (changes = {}) => ({
    id: 'r1', kind: 'MOCK', labelEn: 'Paper', labelTa: 'Paper', subject: '', finishedAt: 5,
    correct: 2, incorrect: 1, unanswered: 0, score: 1.67, maxScore: 3,
    chapters: [{ chapterId: 'c1', subject: 'PHYSICS', correct: 2, incorrect: 1 }], ...changes,
  });
  const time = (changes = {}) => ({ day: '2026-12-28', deviceId: 'd1', seconds: 60, ...changes });

  const paths = [
    ['study', 'note_t1', item()],
    ['results', 'r1', result()],
    ['studyTime', '2026-12-28_d1', time()],
  ];
  const at = (db, collectionName, id) => doc(db, 'users', 'alice', collectionName, id);

  test('the owner writes, repeats, reads, lists and deletes', async () => {
    for (const [name, id, data] of paths) {
      await assertSucceeds(setDoc(at(as('alice'), name, id), data));
      await assertSucceeds(setDoc(at(as('alice'), name, id), data));
      await assertSucceeds(getDoc(at(as('alice'), name, id)));
      await assertSucceeds(getDocs(collection(as('alice'), 'users', 'alice', name)));
      await assertSucceeds(deleteDoc(at(as('alice'), name, id)));
    }
  });

  test('others and signed-out users can do nothing', async () => {
    for (const [name, id, data] of paths) {
      await env.withSecurityRulesDisabled(async (context) => {
        await setDoc(at(context.firestore(), name, id), data);
      });
      for (const db of [as('mallory'), anonymous()]) {
        await assertFails(getDoc(at(db, name, id)));
        await assertFails(getDocs(collection(db, 'users', 'alice', name)));
        await assertFails(setDoc(at(db, name, id), data));
        await assertFails(deleteDoc(at(db, name, id)));
      }
    }
  });

  test('an older change cannot replace a newer one', async () => {
    await assertSucceeds(setDoc(at(as('alice'), 'study', 'note_t1'), item()));
    await assertFails(setDoc(at(as('alice'), 'study', 'note_t1'), item({ updatedAt: 99, body: 'old' })));
    await assertSucceeds(setDoc(at(as('alice'), 'study', 'note_t1'), item({ updatedAt: 101, deleted: true })));
  });

  test('results cannot be changed and study time cannot shrink', async () => {
    await assertSucceeds(setDoc(at(as('alice'), 'results', 'r1'), result()));
    await assertFails(setDoc(at(as('alice'), 'results', 'r1'), result({ score: 3 })));
    await assertSucceeds(setDoc(at(as('alice'), 'studyTime', '2026-12-28_d1'), time()));
    await assertFails(setDoc(at(as('alice'), 'studyTime', '2026-12-28_d1'), time({ seconds: 59 })));
    await assertSucceeds(setDoc(at(as('alice'), 'studyTime', '2026-12-28_d1'), time({ seconds: 61 })));
  });

  test('invalid documents are rejected', async () => {
    const bad = [
      ['study', 'note_t1', item({ type: 'admin' })],
      ['study', 'note_other', item()],
      ['study', 'note_t1', item({ body: 'x'.repeat(2001) })],
      ['study', 'note_t1', item({ extraField: 1 })],
      ['results', 'r2', result()],
      ['results', 'r1', result({ correct: -1 })],
      ['studyTime', '2026-12-28_d1', time({ seconds: 90000 })],
      ['studyTime', 'today_d1', time({ day: 'today' })],
    ];
    for (const [name, id, data] of bad) {
      await assertFails(setDoc(at(as('alice'), name, id), data));
    }
  });
});
