/** Publishing needs a person: a pending question is approved or rejected by a reviewer. */
import { AppError } from './errors.js';

export function requireReviewer(auth) {
  if (auth?.token?.reviewer !== true) {
    throw new AppError('permission-denied', 'Only content reviewers can do this.');
  }
}

export async function reviewQuestion({ store, now = Date.now }, { questionId, decision, note }, reviewerId) {
  const question = await store.getQuestion(questionId);
  if (!question) throw new AppError('not-found', 'No such question.');
  if (question.reviewStatus !== 'PENDING') {
    throw new AppError('failed-precondition', 'This question has already been reviewed.');
  }
  if (decision === 'approve') {
    const source = await store.getSource(question.chapterId);
    if (source?.contentVersion !== question.contentVersion) {
      throw new AppError('failed-precondition', 'The source material changed. Reject this and generate again.');
    }
  }
  const reviewed = {
    ...question,
    reviewStatus: decision === 'approve' ? 'APPROVED' : 'REJECTED',
    reviewedBy: reviewerId,
    reviewedAt: now(),
    reviewNote: note,
  };
  await store.saveReview(reviewed, decision === 'approve' ? publicFields(reviewed) : null);
  return { questionId, reviewStatus: reviewed.reviewStatus };
}

/** What students may read: no reviewer identity or notes. */
export function publicFields(question) {
  const { reviewedBy, reviewNote, ...rest } = question;
  return rest;
}
