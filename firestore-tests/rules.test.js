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
