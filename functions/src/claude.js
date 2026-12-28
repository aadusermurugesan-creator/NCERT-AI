/**
 * The only place that talks to the Claude API. Returns parsed JSON that follows the
 * requested schema, or throws an AppError that is safe to show.
 */
import Anthropic from '@anthropic-ai/sdk';
import { AppError } from './errors.js';

export function createClaude({ apiKey, client = new Anthropic({ apiKey, timeout: 120_000, maxRetries: 2 }) }) {
  return {
    async generateJson({ model, system, messages, schema, maxTokens = 16_000, effort = 'medium' }) {
      let response;
      try {
        // Current models reject temperature and fixed thinking budgets, so neither is sent.
        response = await client.messages.create({
          model,
          max_tokens: maxTokens,
          system,
          messages,
          output_config: { effort, format: { type: 'json_schema', schema } },
        });
      } catch (error) {
        // The SDK message can quote the request, so only the status is logged.
        console.error('Claude request failed', { status: error?.status, name: error?.name });
        if (error instanceof Anthropic.RateLimitError) {
          throw new AppError('resource-exhausted', 'The assistant is busy. Try again shortly.');
        }
        throw new AppError('unavailable', 'The assistant could not be reached. Try again.');
      }
      return parseResponse(response);
    },
  };
}

export function parseResponse(response) {
  if (response?.stop_reason === 'refusal') {
    throw new AppError('failed-precondition', 'The assistant cannot help with this request.');
  }
  if (response?.stop_reason !== 'end_turn') {
    throw new InvalidOutput(`stop_reason ${response?.stop_reason}`);
  }
  // Thinking blocks can come first, so blocks are chosen by type.
  const text = (response.content ?? []).filter((block) => block.type === 'text').map((block) => block.text).join('');
  try {
    return JSON.parse(text);
  } catch {
    throw new InvalidOutput('not JSON');
  }
}

/** The model answered, but not in a usable form. */
export class InvalidOutput extends AppError {
  constructor(reason) {
    super('internal', 'The assistant gave an unusable answer. Try again.');
    this.reason = reason;
  }
}

export const OBJECT = (properties) => ({
  type: 'object',
  properties,
  required: Object.keys(properties),
  additionalProperties: false,
});
export const STRING = { type: 'string' };
export const BOOLEAN = { type: 'boolean' };
export const INTEGER = { type: 'integer' };
export const ARRAY = (items) => ({ type: 'array', items });
