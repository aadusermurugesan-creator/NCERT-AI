/** In-memory store and scripted Claude, so tests need no network, project or key. */
import { readFileSync } from 'node:fs';
import { sourcesFromPack } from '../src/contentPack.js';

export const pack = JSON.parse(
  readFileSync(new URL('../../app/src/main/assets/content/sample_pack.json', import.meta.url), 'utf8'),
);
export const motion = sourcesFromPack(pack).find((s) => s.chapterId === 'sample_ch_motion');

export const config = {
  model: 'test-model',
  verifierModel: 'test-checker',
  allowSampleSources: true,
};

export function memoryStore(sources = [motion]) {
  const bySource = new Map(sources.map((s) => [s.chapterId, structuredClone(s)]));
  const questions = new Map();
  const published = new Map();
  const usage = new Map();
  return {
    sources: bySource,
    questions,
    published,
    getSource: async (id) => bySource.get(id) ?? null,
    listQuestions: async (chapterId) => [...questions.values()].filter((q) => q.chapterId === chapterId),
    listPending: async () => [...questions.values()].filter((q) => q.reviewStatus === 'PENDING'),
    getQuestion: async (id) => questions.get(id) ?? null,
    saveQuestions: async (list) => list.forEach((q) => questions.set(q.id, q)),
    saveReview: async (question, visible) => {
      questions.set(question.id, question);
      if (visible) published.set(question.id, visible);
    },
    updateUsage: async (key, update) => usage.set(key, update(usage.get(key))),
  };
}

/** Returns the scripted replies in order; a function or Error is called or thrown. */
export function fakeClaude(...replies) {
  const calls = [];
  return {
    calls,
    async generateJson(request) {
      calls.push(request);
      const reply = replies.shift();
      if (reply === undefined) throw new Error('Unexpected Claude call');
      if (reply instanceof Error) throw reply;
      return structuredClone(reply);
    },
  };
}

export const QUOTE_EN = 'It is the distance travelled in one unit of time.';

export const goodAnswer = {
  supported: true,
  answer: 'Speed is the distance travelled in one unit of time.',
  citations: [{ passageId: 'sample_topic_2', quote: QUOTE_EN }],
};

export const goodCheck = { correct: true, unsupportedClaims: [] };

export const goodCandidate = {
  en: {
    question: 'A girl runs 60 m in 12 s. What is her average speed?',
    options: ['5 m/s', '6 m/s', '4 m/s', '12 m/s'],
    explanation: 'Average speed is distance divided by time: 60 by 12 is 5.',
  },
  ta: {
    question: 'ஒரு சிறுமி 60 மீ தொலைவை 12 வினாடிகளில் ஓடுகிறாள். சராசரி வேகம் என்ன?',
    options: ['5 மீ/வி', '6 மீ/வி', '4 மீ/வி', '12 மீ/வி'],
    explanation: 'சராசரி வேகம் என்பது தொலைவை நேரத்தால் வகுப்பது: 60 வகுத்தல் 12 என்பது 5.',
  },
  correctIndex: 0,
  passageId: 'sample_topic_2',
  quote: QUOTE_EN,
};

export const goodVerdict = {
  answerIndex: 0,
  exactlyOneCorrect: true,
  supportedByPassages: true,
  explanationCorrect: true,
  translationsMatch: true,
};
