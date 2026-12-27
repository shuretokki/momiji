import { z } from "zod";
import { isChallengeHtml, PluginError } from "./errors.ts";

const replySchema = z.union([
  z.object({ error: z.string() }),
  z.object({
    status: z.number(),
    url: z.string(),
    headers: z.record(z.string(), z.string()),
    body: z.string(),
  }),
]);

export type Page = Exclude<
  z.infer<typeof replySchema>,
  { error: string }
>;

export interface PageRequest {
  url: string;
  method: string;
  headers: Record<string, string>;
  body: string | null;
}

type Message =
  | ({ type: "fetch"; id: number } & PageRequest)
  | { type: "sleep"; id: number; ms: number }
  | { type: "done"; value: z.infer<ReturnType<typeof z.json>> }
  | {
      type: "error";
      code: string;
      message: string;
      url: string | undefined;
    };

interface Waiter {
  resolve: (page: Page) => void;
  reject: (error: Error) => void;
}

const messages: Array<string> = [];
const waiting = new Map<number, Waiter>();
const sleeping = new Map<number, () => void>();
let listener: ((message: string) => void) | undefined;
let lastId = 0;
let lastPageUrl: string | undefined;
let challengedPageUrl: string | undefined;

export const resolveChallengeUrl = (): string | undefined =>
  challengedPageUrl ?? lastPageUrl;

/** Drop pending messages, reads, fetches, and timers from a call. */
export function resetChannel(): void {
  messages.length = 0;
  listener = undefined;
  waiting.clear();
  sleeping.clear();
  lastPageUrl = undefined;
  challengedPageUrl = undefined;
}

/**
 * Queue one message for the app.
 *
 * @param message - Request or result from a plugin.
 */
export function send(message: Message): void {
  const text = JSON.stringify(message);
  if (listener === undefined) {
    messages.push(text);
    return;
  }
  const deliver = listener;
  listener = undefined;
  deliver(text);
}

/**
 * Wait for the next message to the app.
 *
 * @returns One message as JSON text.
 */
export async function next(): Promise<string> {
  const queued = messages.shift();
  if (queued !== undefined) {
    return queued;
  }
  return new Promise((resolve) => {
    listener = resolve;
  });
}

/**
 * Ask the app to load a page.
 *
 * @param request - Page to load.
 * @returns The page. It rejects when the app reports an error.
 */
export async function requestPage(request: PageRequest): Promise<Page> {
  lastId += 1;
  const id = lastId;
  return new Promise((resolve, reject) => {
    waiting.set(id, { resolve, reject });
    send({ type: "fetch", id, ...request });
  });
}

/**
 * Give a plugin the page it waits for.
 *
 * @param id - Number of the fetch message.
 * @param json - Page or error as JSON text.
 */
export function reply(id: number, json: string): void {
  const waiter = waiting.get(id);
  if (waiter === undefined) {
    return;
  }
  waiting.delete(id);
  const answer = replySchema.safeParse(JSON.parse(json));
  if (!answer.success) {
    waiter.reject(new Error("The app sent an invalid page"));
  } else if ("error" in answer.data) {
    waiter.reject(new PluginError("network", answer.data.error));
  } else {
    const page = answer.data;
    lastPageUrl = page.url;
    if (isChallengeHtml(page.body)) {
      challengedPageUrl = page.url;
    }
    waiter.resolve(page);
  }
}

/**
 * Run a function after a delay that the app measures.
 *
 * @param run - Function to run once.
 * @param ms - Delay in milliseconds.
 * @returns Number that cancels the timer.
 */
export function startTimer(run: () => void, ms = 0): number {
  lastId += 1;
  sleeping.set(lastId, run);
  send({ type: "sleep", id: lastId, ms });
  return lastId;
}

/**
 * Cancel a timer.
 *
 * @param id - Number that `startTimer` returned.
 */
export function stopTimer(id: number): void {
  sleeping.delete(id);
}

/**
 * Run the function of a timer that ended.
 *
 * @param id - Number of the sleep message.
 */
export function wake(id: number): void {
  const run = sleeping.get(id);
  sleeping.delete(id);
  run?.();
}
