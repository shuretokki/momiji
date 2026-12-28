declare module "@libs/aes" {
  interface Cipher {
    /**
     * Encrypt plaintext and append an authentication tag.
     *
     * @param plaintext - Bytes to encrypt.
     * @returns Ciphertext followed by a 16-byte tag.
     */
    encrypt(plaintext: Uint8Array): Uint8Array<ArrayBuffer>;

    /**
     * Verify and decrypt a tagged message.
     *
     * @param ciphertext - Ciphertext followed by a 16-byte tag.
     * @returns Verified plaintext bytes.
     * @throws An error if authentication fails.
     */
    decrypt(ciphertext: Uint8Array): Uint8Array<ArrayBuffer>;
  }

  /**
   * Create an AES-GCM cipher for one message.
   *
   * @param key - AES key of 16, 24, or 32 bytes.
   * @param nonce - For encryption, use a fresh 12-byte nonce.
   * @param associatedData - Optional bytes to authenticate only.
   * @returns A cipher with encryption and decryption methods.
   */
  export function gcm(
    key: Uint8Array,
    nonce: Uint8Array,
    associatedData?: Uint8Array,
  ): Cipher;
}

declare module "@libs/defaultCover" {
  /** Use this empty address to display a title in place of a cover. */
  export const defaultCover: "";
}

declare module "@libs/fetch" {
  /** Describe a value that a JSON response can contain. */
  export type Json =
    | null
    | boolean
    | number
    | string
    | Array<Json>
    | { [key: string]: Json };

  /** Configure a page request sent through Momiji. */
  export interface FetchOptions {
    /** Set an HTTP method. If you omit this field, Momiji sends GET. */
    method?: string;
    /** Send headers using Headers or a record of text values. */
    headers?: Headers | Record<string, string>;
    /** Send text, URL-encoded parameters, or text form fields. */
    body?: string | URLSearchParams | FormData | null;
  }

  interface ResponseHeaders {
    /**
     * Find a response header without matching letter case.
     *
     * @param name - HTTP header name.
     * @returns Header text, or null if absent.
     */
    get(name: string): string | null;
  }

  /** Read status, address, headers, and text or JSON from a page. */
  export interface FetchResponse {
    /** Report success for HTTP status codes 200 through 299. */
    ok: boolean;
    /** Report this response's HTTP status code. */
    status: number;
    /** Give this response's URL after redirects. */
    url: string;
    /** Look up response headers. Momiji removes Set-Cookie headers. */
    headers: ResponseHeaders;

    /**
     * Read this response body without consuming any data.
     *
     * @returns Body text, which can be empty.
     */
    text(): Promise<string>;

    /**
     * Parse this response body without consuming any data.
     *
     * @returns Parsed JSON. If parsing fails, this promise rejects.
     */
    json(): Promise<Json>;
  }

  /**
   * Request a page through Momiji.
   *
   * @param url - Page address to request.
   * @param options - Optional HTTP method, headers, and body.
   * @returns A response for any status.
   * If a request fails, this promise rejects.
   */
  export function fetchApi(
    url: string | URL,
    options?: FetchOptions,
  ): Promise<FetchResponse>;

  /**
   * Read a page body from a successful HTTP response.
   *
   * @param url - Page address to request.
   * @param options - Optional HTTP method, headers, and body.
   * @returns Body text, or empty text outside status codes 200–299.
   * If a request fails, this promise rejects.
   */
  export function fetchText(
    url: string | URL,
    options?: FetchOptions,
  ): Promise<string>;
}

declare module "@libs/filterInputs" {
  /** Select a control when declaring a browse filter. */
  export const FilterTypes: {
    readonly TextInput: "Text";
    readonly Picker: "Picker";
    readonly CheckboxGroup: "Checkbox";
    readonly Switch: "Switch";
    readonly ExcludableCheckboxGroup: "XCheckbox";
    readonly MultiText: "MultiText";
  };
}

declare module "@libs/isAbsoluteUrl" {
  /**
   * Check whether a link starts with a scheme and `//`, or with `//`.
   *
   * @param url - Link text to inspect.
   * @returns True for either prefix, or false for other links.
   */
  export function isUrlAbsolute(url: string): boolean;
}

declare module "@libs/novelStatus" {
  /** Use a standard publication status in title details. */
  export const NovelStatus: {
    readonly Unknown: "Unknown";
    readonly Ongoing: "Ongoing";
    readonly Completed: "Completed";
    readonly Licensed: "Licensed";
    readonly PublishingFinished: "Publishing Finished";
    readonly Cancelled: "Cancelled";
    readonly OnHiatus: "On Hiatus";
    readonly STUB: "STUB";
    readonly Inactive: "Inactive";
  };
}

declare module "@libs/pluginError" {
  /** Attach a category code to a plugin failure. */
  export class PluginError extends Error {
    /** Identify this failure category. */
    readonly code: string;

    /**
     * Set a category and message for a plugin failure.
     *
     * @param code - Failure category, also used as default text.
     * @param message - Optional text that describes this failure.
     */
    constructor(code: string, message?: string);
  }

  /**
   * Build a failure that Momiji can classify by code.
   *
   * @param code - Failure category, also used as default text.
   * @param message - Optional text that describes this failure.
   * @returns A plugin error with this code and message.
   */
  export function createPluginError(
    code: string,
    message?: string,
  ): PluginError;

  /**
   * Report an HTTP failure with its status code.
   *
   * @param status - HTTP status code.
   * @returns An error with code `http` and this status in its text.
   */
  export function httpError(status: number): PluginError;

  /**
   * Require a successful HTTP response.
   *
   * @param response - Response with success flag and HTTP status.
   * @returns This response with its original fields.
   * @throws A plugin error with code `http` if `ok` is false.
   */
  export function checkResponse<
    Response extends { ok: boolean; status: number },
  >(response: Response): Response;

  /**
   * Check HTML for known browser check markers.
   *
   * @param html - Page HTML to inspect.
   * @returns True if a known marker is present.
   */
  export function isChallengeHtml(html: string): boolean;

  /**
   * Report a browser check when HTML contains a known marker.
   *
   * @param html - Page HTML to inspect.
   * @throws A plugin error with code `challenge` when a marker appears.
   */
  export function assertNoChallenge(html: string): void;

  /**
   * Check whether a value is a plugin error from this host.
   *
   * @param error - Value to check.
   * @returns True for an instance of PluginError.
   */
  export function isPluginError(error: unknown): error is PluginError;
}

declare module "@libs/storage" {
  type Json =
    | null
    | boolean
    | number
    | string
    | Array<Json>
    | { [key: string]: Json };

  interface Storage {
    /**
     * Store a JSON value in memory for this plugin load.
     *
     * @param key - Entry name.
     * @param value - JSON value to store.
     */
    set(key: string, value: Json): void;

    /**
     * Read a value by entry name.
     *
     * @param key - Entry name.
     * @returns Stored value, or undefined if absent.
     */
    get(key: string): Json | undefined;

    /**
     * List entry names in insertion order.
     *
     * @returns Entry names, or an empty array when storage is empty.
     */
    getAllKeys(): Array<string>;

    /**
     * Remove an entry if present.
     *
     * @param key - Entry name.
     */
    delete(key: string): void;

    /** Clear entries only in this plugin store. */
    clearAll(): void;
  }

  /** Read saved settings from this store during plugin evaluation. */
  export const storage: Storage;
  /** Use a separate store that starts empty on each plugin load. */
  export const localStorage: Storage;
  /** Use a session store that starts empty on each plugin load. */
  export const sessionStorage: Storage;
}

declare module "@libs/utils" {
  /**
   * Decode UTF-8 bytes, replacing invalid sequences.
   *
   * @param bytes - UTF-8 bytes to decode.
   * @returns Decoded text.
   */
  export function bytesToUtf8(bytes: Uint8Array): string;

  /**
   * Encode text as UTF-8 bytes.
   *
   * @param text - Text to encode.
   * @returns A new byte array containing this text.
   */
  export function utf8ToBytes(text: string): Uint8Array<ArrayBuffer>;
}
