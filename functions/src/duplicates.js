/** Duplicate detection by overlap of three-letter pieces. Numbers count: "2 + 3" is not "2 + 4". */
import { figures } from './language.js';
import { grams } from './sources.js';

export const SIMILARITY_LIMIT = 0.75;

export function similarity(a, b) {
  const left = grams(a);
  const right = grams(b);
  let shared = 0;
  for (const gram of left) if (right.has(gram)) shared++;
  const total = left.size + right.size - shared;
  return total === 0 ? 1 : shared / total;
}

export function isDuplicate(question, others) {
  return others.some((other) => figures(question) === figures(other) && similarity(question, other) >= SIMILARITY_LIMIT);
}
