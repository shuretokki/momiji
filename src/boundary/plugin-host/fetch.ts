import { z } from "zod";
import { requestPage } from "./channel.ts";
import type { Page } from "./channel.ts";

interface FetchOptions {
  method?: string;
  headers?: unknown;
  body?: unknown;
}

const jsonSchema = z.json();
type Json = z.infer<typeof jsonSchema>;

const FORM_TYPE = "application/x-www-form-urlencoded;charset=UTF-8";

function toHeaders(value: unknown): Record<string, string> {
  if (typeof value !== "object" || value === null) {
    return {};
  }
  return Object.fromEntries(
    Object.entries(value).map(([name, text]) => [name, String(text)]),
  );
}

function toResponse(page: Page) {
  const headers = new Map(
    Object.entries(page.headers).map(([name, text]) => [
      name.toLowerCase(),
      text,
    ]),
  );
  return {
    ok: page.status >= 200 && page.status < 300,
    status: page.status,
    url: page.url,
    headers: {
      get: (name: string) => headers.get(name.toLowerCase()) ?? null,
    },
    text: async () => page.body,
    json: async (): Promise<Json> =>
      jsonSchema.parse(JSON.parse(page.body)),
  };
}

/**
 * Load a page for a plugin through the app.
 *
 * @param url - Address of the page.
 * @param options - Method, headers and body that the plugin set.
 * @returns Response with the parts of `Response` that plugins read.
 */
export async function fetchApi(
  url: string | URL,
  options: FetchOptions = {},
) {
  const headers = toHeaders(options.headers);
  const isForm =
    Object.prototype.toString.call(options.body) ===
    "[object URLSearchParams]";
  if (isForm && headers["Content-Type"] === undefined) {
    headers["Content-Type"] = FORM_TYPE;
  }
  const hasBody = options.body !== undefined && options.body !== null;
  const page = await requestPage({
    url: String(url),
    method: (options.method ?? "GET").toUpperCase(),
    headers,
    body: hasBody ? String(options.body) : null,
  });
  return toResponse(page);
}

/**
 * Load the text of a page for a plugin.
 *
 * @param url - Address of the page.
 * @param options - Method, headers and body that the plugin set.
 * @returns Page text, or an empty string when the status is an error.
 */
export async function fetchText(
  url: string | URL,
  options: FetchOptions = {},
): Promise<string> {
  const response = await fetchApi(url, options);
  return response.ok ? response.text() : "";
}
