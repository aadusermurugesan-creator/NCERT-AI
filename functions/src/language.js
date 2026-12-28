/** Cheap checks that run without a model. A second model pass checks meaning. */

const count = (text, pattern) => (text.match(pattern) ?? []).length;

/** Share of letters that are Tamil. Formulas and unit symbols keep it below 1. */
export function tamilShare(text) {
  const tamil = count(text, /\p{Script=Tamil}/gu);
  const latin = count(text, /\p{Script=Latin}/gu);
  return tamil + latin === 0 ? null : tamil / (tamil + latin);
}

export function isInLanguage(text, language) {
  const share = tamilShare(text);
  if (share === null) return true;
  return language === 'ta' ? share >= 0.6 : share <= 0.1;
}

/** The figures in a text, which a translation must not change. */
export function figures(text) {
  return (text.match(/\d+(?:[.,]\d+)*/g) ?? []).map((n) => n.replaceAll(',', '')).sort().join(' ');
}

/** Problems with a pair of translations of one text, or an empty list. */
export function translationProblems(en, ta, name) {
  const problems = [];
  if (!isInLanguage(en, 'en')) problems.push(`${name}: English text is not in English`);
  // Text that is only figures or formulas is the same in both languages.
  if (ta !== en && !isInLanguage(ta, 'ta')) problems.push(`${name}: Tamil text is not in Tamil`);
  if (figures(en) !== figures(ta)) problems.push(`${name}: numbers differ between languages`);
  return problems;
}
