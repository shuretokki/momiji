export const isChallengeHtml = (html: string): boolean =>
  /_cf_chl_opt|<title>\s*just a moment/iu.test(html);

export class PluginError extends Error {
  readonly code: string;

  constructor(code: string, message = code) {
    super(message);
    this.name = "PluginError";
    this.code = code;
  }
}
