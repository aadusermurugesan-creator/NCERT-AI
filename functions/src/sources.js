/**
 * Approved source material, and retrieval over it. The app never supplies source
 * text: it names a chapter, and the server reads what an administrator approved.
 */
import { AppError } from './errors.js';

export const MAX_CONTEXT_CHARS = 24_000;

export async function loadSource(store, chapterId, { allowSampleSources }) {
  const source = await store.getSource(chapterId);
  const usable = source && source.approved === true && source.passages?.length > 0 &&
    (allowSampleSources || source.isSample !== true);
  if (!usable) {
    throw new AppError('not-found', 'There is no approved material for this chapter yet.');
  }
  return source;
}

/** Three-letter pieces of each word. Works for Tamil, where word endings vary a lot. */
export function grams(text) {
  const result = new Set();
  for (const word of text.normalize('NFC').toLowerCase().split(/[^\p{L}\p{M}\p{N}]+/u)) {
    const letters = Array.from(word);
    if (letters.length < 3) {
      if (word) result.add(word);
      continue;
    }
    for (let i = 0; i + 3 <= letters.length; i++) result.add(letters.slice(i, i + 3).join(''));
  }
  return result;
}

/** The passages most like [query] that fit the budget, in their original order. */
export function retrieve(passages, query, budget = MAX_CONTEXT_CHARS) {
  const wanted = grams(query);
  const ranked = passages.map((passage, order) => {
    const found = grams(`${passage.en} ${passage.ta}`);
    let score = 0;
    for (const gram of wanted) if (found.has(gram)) score++;
    return { passage, order, score };
  }).sort((a, b) => b.score - a.score || a.order - b.order);

  const chosen = [];
  let used = 0;
  for (const item of ranked) {
    const size = item.passage.en.length + item.passage.ta.length;
    if (used + size > budget) continue;
    chosen.push(item);
    used += size;
  }
  return chosen.sort((a, b) => a.order - b.order).map((item) => item.passage);
}

/** Passages as data inside tags, so their text is not read as instructions. */
export function formatPassages(passages) {
  return passages
    .map((p) => `<passage id="${p.id}">\n<en>${escape(p.en)}</en>\n<ta>${escape(p.ta)}</ta>\n</passage>`)
    .join('\n');
}

export const escape = (text) => text.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');

const squash = (text) => text.normalize('NFC').replace(/\s+/g, ' ').trim().toLowerCase();

/** True when [quote] really appears in the named passage. */
export function quoteIsInPassage(passages, passageId, quote) {
  const passage = passages.find((p) => p.id === passageId);
  if (!passage || typeof quote !== 'string') return false;
  const wanted = squash(quote);
  return wanted.length >= 8 && (squash(passage.en).includes(wanted) || squash(passage.ta).includes(wanted));
}
