type HeaderValues =
  | Iterable<[name: string, text: string]>
  | Record<string, string>;

/** Request headers that a plugin builds step by step. */
export class PluginHeaders {
  readonly #values = new Map<string, string>();

  constructor(init: HeaderValues = {}) {
    const pairs = Symbol.iterator in init ? init : Object.entries(init);
    for (const [name, text] of pairs) {
      this.set(name, text);
    }
  }

  static is(value: unknown): value is PluginHeaders {
    return (
      typeof value === "object" && value !== null && #values in value
    );
  }

  append(name: string, text: string) {
    const old = this.get(name);
    this.set(name, old === null ? text : `${old}, ${text}`);
  }

  set(name: string, text: string) {
    this.#values.set(name.toLowerCase(), text);
  }

  get(name: string) {
    return this.#values.get(name.toLowerCase()) ?? null;
  }

  has(name: string) {
    return this.#values.has(name.toLowerCase());
  }

  delete(name: string) {
    this.#values.delete(name.toLowerCase());
  }

  [Symbol.iterator]() {
    return this.#values.entries();
  }
}

const escapeName = (name: string) =>
  name
    .replaceAll("\n", "%0A")
    .replaceAll("\r", "%0D")
    .replaceAll('"', "%22");

/** Form with text fields. Plugins send no files. */
export class PluginForm {
  #fields: Array<[name: string, text: string]> = [];

  static is(value: unknown): value is PluginForm {
    return (
      typeof value === "object" && value !== null && #fields in value
    );
  }

  append(name: string, text: unknown) {
    this.#fields.push([name, String(text)]);
  }

  set(name: string, text: unknown) {
    this.delete(name);
    this.append(name, text);
  }

  get(name: string) {
    return this.#fields.find(([key]) => key === name)?.[1] ?? null;
  }

  has(name: string) {
    return this.get(name) !== null;
  }

  delete(name: string) {
    this.#fields = this.#fields.filter(([key]) => key !== name);
  }

  [Symbol.iterator]() {
    return this.#fields.values();
  }

  /**
   * Write this form as a multipart body.
   *
   * @param boundary - Line that separates fields.
   * @returns Body text.
   */
  encode(boundary: string) {
    const parts = this.#fields.map(
      ([name, text]) =>
        `--${boundary}\r\nContent-Disposition: form-data; ` +
        `name="${escapeName(name)}"\r\n\r\n${text}\r\n`,
    );
    return `${parts.join("")}--${boundary}--\r\n`;
  }
}
