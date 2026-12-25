export const isChallengeHtml = (html: string): boolean =>
  /just a moment|cf-challenge|challenge-platform/iu.test(html);

export class PluginError extends Error {
  readonly code: string;

  constructor(code: string, message = code) {
    super(message);
    this.name = "PluginError";
    this.code = code;
  }
}
