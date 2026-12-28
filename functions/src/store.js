/**
 * Firestore access. approvedContent, aiQuestions and aiUsage are closed to the app
 * by the security rules; students can read publishedQuestions only.
 */
export function createFirestoreStore(db) {
  return {
    async getSource(chapterId) {
      return (await db.collection('approvedContent').doc(chapterId).get()).data() ?? null;
    },
    async listQuestions(chapterId) {
      const snapshot = await db.collection('aiQuestions').where('chapterId', '==', chapterId).get();
      return snapshot.docs.map((doc) => doc.data());
    },
    async listPending(limit = 50) {
      const snapshot = await db.collection('aiQuestions').where('reviewStatus', '==', 'PENDING').limit(limit).get();
      return snapshot.docs.map((doc) => doc.data());
    },
    async getQuestion(id) {
      return (await db.collection('aiQuestions').doc(id).get()).data() ?? null;
    },
    async saveQuestions(questions) {
      const batch = db.batch();
      for (const question of questions) batch.create(db.collection('aiQuestions').doc(question.id), question);
      await batch.commit();
    },
    /** The transaction stops two reviewers from deciding the same question. */
    async saveReview(question, published) {
      const ref = db.collection('aiQuestions').doc(question.id);
      await db.runTransaction(async (transaction) => {
        const current = (await transaction.get(ref)).data();
        if (current?.reviewStatus !== 'PENDING') throw new Error('Already reviewed');
        transaction.set(ref, question);
        if (published) transaction.set(db.collection('publishedQuestions').doc(question.id), published);
      });
    },
    async updateUsage(key, update) {
      const ref = db.collection('aiUsage').doc(key);
      await db.runTransaction(async (transaction) => {
        const previous = (await transaction.get(ref)).data();
        transaction.set(ref, update(previous));
      });
    },
  };
}
