/**
 * Fixed-window limits per student. The counters live in the store and are updated
 * in one transaction, so parallel requests cannot slip past them.
 */
import { AppError } from './errors.js';

export const RATE_LIMITS = Object.freeze({
  askDoubt: { perMinute: 5, perDay: 40 },
  generateQuestions: { perMinute: 3, perDay: 30 },
});

const MINUTE = 60_000;
const DAY = 86_400_000;

/** Returns the counters after one more request, or throws when a limit is reached. */
export function nextUsage(previous, limit, now) {
  const minute = Math.floor(now / MINUTE);
  const day = Math.floor(now / DAY);
  const inMinute = previous?.minute === minute ? previous.minuteCount : 0;
  const inDay = previous?.day === day ? previous.dayCount : 0;
  if (inMinute >= limit.perMinute) {
    throw new AppError('resource-exhausted', 'Too many requests. Wait a minute and try again.');
  }
  if (inDay >= limit.perDay) {
    throw new AppError('resource-exhausted', 'You have reached today\'s limit. Try again tomorrow.');
  }
  return { minute, minuteCount: inMinute + 1, day, dayCount: inDay + 1 };
}

export async function enforceRateLimit(store, uid, action, now = Date.now()) {
  await store.updateUsage(`${uid}_${action}`, (previous) => nextUsage(previous, RATE_LIMITS[action], now));
}
