/** Turns an app content pack (docs/CONTENT_FORMAT.md) into approved source documents. */
export function sourcesFromPack(pack) {
  return pack.books.flatMap((book) => (book.chapters ?? []).map((chapter) => {
    const passage = (id, topicId, parts) => ({
      id,
      topicId,
      en: parts.map((p) => p.en).join('\n'),
      ta: parts.map((p) => p.ta).join('\n'),
    });
    const passages = [
      ...(chapter.topics ?? []).flatMap((topic) => [
        passage(topic.id, topic.id, [topic.title, topic.body]),
        ...(topic.concepts ?? []).map((c) => passage(c.id, topic.id, [c.title, c.body])),
      ]),
      ...(chapter.notes ?? []).map((note) => passage(note.id, null, [note.title, note.body])),
      ...(chapter.questions ?? []).filter((q) => q.type !== 'MCQ')
        .map((q) => passage(q.id, null, [q.text, q.answers[0].text])),
    ];
    return {
      chapterId: chapter.id,
      classLevel: book.classLevel,
      subject: book.subject,
      contentVersion: pack.version,
      isSample: pack.source.isSample === true,
      approved: true,
      source: {
        id: pack.source.id,
        title: pack.source.title,
        edition: pack.source.edition,
        license: pack.source.license,
      },
      sourceRef: chapter.sourceRef,
      passages,
      existingQuestions: (chapter.questions ?? []).map((q) => q.text.en),
    };
  }));
}
