/** An error whose code and message are safe to return to the app. Codes are callable error codes. */
export class AppError extends Error {
  constructor(code, message) {
    super(message);
    this.name = 'AppError';
    this.code = code;
  }
}

export const invalid = (message) => new AppError('invalid-argument', message);
