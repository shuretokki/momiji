import { afterAll, beforeAll, expect, mock, test } from "bun:test";
import { z } from "zod";
import { next, reply } from "../../src/boundary/plugin-host/channel.ts";
import { fetchText } from "../../src/boundary/plugin-host/fetch.ts";
import type {
  Evaluate,
  Plugin,
  PluginCall,
} from "../../src/boundary/plugin-host/host.ts";
import { createRequire } from "../../src/boundary/plugin-host/modules.ts";

const hostSchema = z.object({
  sonnet: z.object({
    load: z.custom<(evaluate: Evaluate) => string>(),
    start: z.custom<(json: string) => string>(),
  }),
});
const savedGlobals = {
  clearTimeout: globalThis.clearTimeout,
  console: globalThis.console,
  fetch: globalThis.fetch,
  setTimeout: globalThis.setTimeout,
};
const demoPlugin: Plugin = {
  id: "demo",
  popularNovels: () => Promise.resolve([]),
  searchNovels: async (term: string, page: number) => [
    {
      name: await fetchText(`https://demo.test/${term}`),
      path: `/${page}`,
    },
  ],
  parseNovel: (path: string) =>
    Promise.resolve({ path, totalPages: 3 }),
  parseChapter: (path: string) => Promise.resolve(`<p>${path}</p>`),
};
const chapterCall: PluginCall = {
  name: "parseChapter",
  path: "/dragon/1",
};
const jsonSchema = z.json();
const readMessage = async () =>
  jsonSchema.parse(JSON.parse(await next()));
const parsePage = (path: string, page: string) =>
  Promise.resolve({
    chapters: [{ name: page, path: `${path}/${page}` }],
  });

beforeAll(async () => {
  await import("../../src/boundary/plugin-host/host.ts");
});
afterAll(() => {
  Object.assign(globalThis, savedGlobals);
});

function startCall(
  call: PluginCall,
  patch: Partial<Plugin> = {},
): void {
  const { sonnet } = hostSchema.parse(globalThis);
  const id = sonnet.load((_, mod) => {
    mod.exports.default = { ...demoPlugin, ...patch };
  });
  expect(id).toBe("demo");
  sonnet.start(JSON.stringify(call));
}

test("host forwards search arguments through fetch", async () => {
  startCall({ name: "searchNovels", term: "dragon", page: 2 });
  const req = z
    .object({ id: z.number(), url: z.string() })
    .parse(await readMessage());
  expect(req.url).toBe("https://demo.test/dragon");
  reply(
    req.id,
    JSON.stringify({
      status: 200,
      url: req.url,
      headers: {},
      body: "Dragon",
    }),
  );
  expect(await readMessage()).toEqual({
    type: "done",
    value: [{ name: "Dragon", path: "/2" }],
  });
});

test.each([
  {
    latest: true,
    filters: {
      genre: { label: "Genres", value: ["fantasy"] },
      finished: { label: "Finished", value: false },
    },
    defaults: {
      genre: { value: ["fantasy"] },
      finished: { value: false },
    },
  },
  { latest: false, filters: undefined, defaults: undefined },
])("host passes popular options when latest=$latest", async (row) => {
  const books = [{ name: "Dragon", path: "/dragon" }];
  const list = mock<Plugin["popularNovels"]>(() =>
    Promise.resolve(books),
  );
  startCall(
    { name: "popularNovels", page: 3, latest: row.latest },
    row.filters === undefined
      ? { popularNovels: list }
      : { popularNovels: list, filters: row.filters },
  );
  expect(await readMessage()).toEqual({
    type: "done",
    value: books,
  });
  expect(list.mock.calls).toStrictEqual([
    [3, { showLatestNovels: row.latest, filters: row.defaults }],
  ]);
});

test("host passes the novel path and keeps page count", async () => {
  startCall({ name: "parseNovel", path: "/dragon" });
  expect(await readMessage()).toEqual({
    type: "done",
    value: { path: "/dragon", totalPages: 3 },
  });
});

test("host forwards a novel path and string page token", async () => {
  startCall(
    { name: "parsePage", path: "/dragon", page: "next-page" },
    { parsePage },
  );
  expect(await readMessage()).toEqual({
    type: "done",
    value: {
      chapters: [{ name: "next-page", path: "/dragon/next-page" }],
    },
  });
});

test("host reports a missing parsePage method as broken", async () => {
  startCall({ name: "parsePage", path: "/dragon", page: "2" });
  expect(await readMessage()).toMatchObject({
    type: "error",
    code: "broken",
    message: expect.stringContaining("expected object"),
  });
});

test("host sends a chapter path and wraps its HTML", async () => {
  startCall(chapterCall);
  expect(await readMessage()).toEqual({
    type: "done",
    value: { type: "text", html: "<p>/dragon/1</p>" },
  });
});

test("host wraps returned chapter pictures in page order", async () => {
  const pages = ["https://demo.test/1.png", "https://demo.test/2.png"];
  startCall(chapterCall, {
    parseChapter: () => Promise.resolve({ pages }),
  });
  expect(await readMessage()).toEqual({
    type: "done",
    value: { type: "pictures", urls: pages },
  });
});

test.each<null | { pages: Array<number> }>([
  null,
  { pages: [] },
  { pages: [1] },
])("host reports an invalid chapter as broken (%j)", async (val) => {
  startCall(chapterCall, {
    parseChapter: () => Promise.resolve(val),
  });
  expect(await readMessage()).toMatchObject({
    type: "error",
    code: "broken",
  });
});

const requirePluginModule = createRequire();
const pluginErrors = requirePluginModule("@libs/pluginError");
if (!("checkResponse" in pluginErrors)) {
  throw new Error("Plugin error module is missing");
}

test.each(
  Object.entries({
    http: () => pluginErrors.checkResponse({ ok: false, status: 429 }),
    challenge: () =>
      pluginErrors.assertNoChallenge("<title>Just a moment"),
    module: () => requirePluginModule("fs"),
    broken: () => {
      throw new Error("chapter failed");
    },
  }),
)("host reports the %s error", async (code, fail) => {
  startCall(chapterCall, {
    parseChapter: () => {
      fail();
      return Promise.resolve("");
    },
  });
  const err = z
    .strictObject({
      type: z.literal("error"),
      code: z.string(),
      message: z.string(),
    })
    .parse(await readMessage());
  expect(err.code).toBe(code);
});
