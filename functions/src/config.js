/** Settings read from the environment (functions/.env). None of these is a secret. */
export function readConfig(env = process.env) {
  const model = env.CLAUDE_MODEL || 'claude-opus-5-6';
  return {
    model,
    verifierModel: env.CLAUDE_VERIFIER_MODEL || model,
    enforceAppCheck: env.ENFORCE_APP_CHECK !== 'false',
    allowSampleSources: env.ALLOW_SAMPLE_SOURCES === 'true',
  };
}

export const REGION = 'asia-south1';
