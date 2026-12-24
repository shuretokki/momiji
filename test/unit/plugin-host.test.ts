import { afterAll, beforeAll, expect, test } from "bun:test";
import { z } from "zod";
import {
  next,
  reply,
  startTimer,
  stopTimer,
  wake,
} from "../../src/boundary/plugin-host/channel.ts";
import {
  fetchApi,
  fetchText,
} from "../../src/boundary/plugin-host/fetch.ts";
import { createRequire } from "../../src/boundary/plugin-host/modules.ts";

type Evaluate = (
  require: ReturnType<typeof createRequire>,
  module: { exports: { default?: typeof demoPlugin } },
  exports: { default?: typeof demoPlugin },
) => void;

const messageSchema = z.looseObject({
  type: z.string(),
  id: z.number().default(0),
});
const hostSchema = z.object({
  sonnet: z.object({
    load: z.custom<(evaluate: Evaluate) => string>(),
    start: z.custom<(json: string) => string>(),
  }),
});
const saved = {
  clearTimeout: globalThis.clearTimeout,
  console: globalThis.console,
  fetch: globalThis.fetch,
  setTimeout: globalThis.setTimeout,
};
const demoPlugin = {
  id: "demo",
  searchNovels: async (term: string, page: number) => [
    {
      name: await fetchText(`https://demo.test/${term}`),
      path: `novel/${page}`,
    },
  ],
  parseNovel: async () => ({}),
  parseChapter: async () => "",
};

const receive = async () =>
  messageSchema.parse(JSON.parse(await next()));
const page = (status: number, body: string) =>
  JSON.stringify({
    status,
    url: "https://demo.test/",
    headers: { "Content-Type": "text/html" },
    body,
  });

beforeAll(async () => {
  await import("../../src/boundary/plugin-host/host.ts");
});

afterAll(() => {
  Object.assign(globalThis, saved);
});

test("fetchApi sends a form and reads its reply", async () => {
  const response = fetchApi("https://demo.test/", {
    method: "post",
    body: new URLSearchParams({ q: "dragon" }),
  });
  const message = await receive();
  expect(message).toMatchObject({
    type: "fetch",
    method: "POST",
    body: "q=dragon",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
    },
  });
  reply(message.id, page(200, "found"));
  const result = await response;
  expect(result.headers.get("content-type")).toBe("text/html");
  expect(await result.text()).toBe("found");
});

test("fetchApi rejects when the app reports an error", async () => {
  const failure = fetchApi("https://demo.test/").catch(String);
  const message = await receive();
  reply(message.id, JSON.stringify({ error: "offline" }));
  expect(await failure).toContain("offline");
});

test("fetchText returns no text for an error status", async () => {
  const text = fetchText("https://demo.test/");
  const message = await receive();
  reply(message.id, page(500, "broken"));
  expect(await text).toBe("");
});

test("stopTimer keeps a cancelled timer from running", async () => {
  const runs: Array<string> = [];
  const kept = startTimer(() => runs.push("kept"), 5);
  const cancelled = startTimer(() => runs.push("cancelled"), 5);
  await receive();
  await receive();
  stopTimer(cancelled);
  wake(cancelled);
  wake(kept);
  expect(runs).toEqual(["kept"]);
});

test("createRequire rejects an unknown module", () => {
  expect(() => createRequire()("fs")).toThrow("Unknown module fs");
});

test("host runs a search that needs one page", async () => {
  const { sonnet } = hostSchema.parse(globalThis);
  const id = sonnet.load((_require, _module, exports) => {
    exports.default = demoPlugin;
  });
  expect(id).toBe("demo");
  const call = { name: "searchNovels", term: "dragon", page: 1 };
  sonnet.start(JSON.stringify(call));
  const request = await receive();
  expect(request["url"]).toBe("https://demo.test/dragon");
  reply(request.id, page(200, "Dragon"));
  expect(await receive()).toMatchObject({
    type: "done",
    value: [{ name: "Dragon", path: "novel/1" }],
  });
});
