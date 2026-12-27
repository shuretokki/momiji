import { afterAll, beforeAll, expect, test } from "bun:test";
import { z } from "zod";
import { next, reply } from "#src/boundary/plugin-host/channel.ts";
import { fetchText } from "#src/boundary/plugin-host/fetch.ts";
import type {
  Evaluate,
  Plugin,
  PluginCall,
} from "#src/boundary/plugin-host/host.ts";
import { createRequire } from "#src/boundary/plugin-host/modules.ts";

const hostSchema = z.object({
  sonnet: z.object({
    configure: z.custom<(json: string) => string>(),
    load: z.custom<(evaluate: Evaluate) => string>(),
    start: z.custom<(json: string) => string>(),
  }),
});
const savedGlobals = {
  clearTimeout: globalThis.clearTimeout,
  console: globalThis.console,
  FormData: globalThis.FormData,
  Headers: globalThis.Headers,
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
    Promise.resolve({ name: "Dragon", path, totalPages: 3 }),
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
  await import("#src/boundary/plugin-host/host.ts");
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

test("settings skips invalid definitions", async () => {
  const defs = {
    hide: { type: "Switch", label: "Hide locked", value: false },
    sort: {
      type: "Select",
      label: "Sort",
      value: "new",
      options: [{ label: "Newest", value: "new" }],
    },
    server: { type: "Text", label: "Server", value: "" },
    user: { label: "User", value: "" },
  };
  startCall(
    { name: "settings" },
    {
      pluginSettings: {
        ...defs,
        wrong: { type: "Switch", label: "Wrong", value: "false" },
        future: { type: "Future", label: "Future", value: "" },
      },
    },
  );
  const user = { ...defs.user, type: "Text" };
  expect(await readMessage()).toEqual({
    type: "done",
    value: { ...defs, user },
  });
});

test("settings returns empty without a declaration", async () => {
  startCall({ name: "settings" });
  expect(await readMessage()).toEqual({ type: "done", value: {} });
});

test.each([
  { sonnet: undefined, value: {} },
  { sonnet: "yes", value: {} },
  { sonnet: { kind: "comic" }, value: { kind: "comic" } },
  { sonnet: { kind: 42 }, value: {} },
  { sonnet: { kind: "movie" }, value: {} },
  {
    sonnet: { hasAccounts: "true", openingMarksRead: false },
    value: { openingMarksRead: false },
  },
  {
    sonnet: { hasAccounts: false, openingMarksRead: true, extra: true },
    value: { hasAccounts: false, openingMarksRead: true },
  },
])("details ignores invalid fields (%j)", async (entry) => {
  const { sonnet, value } = entry;
  startCall({ name: "details" }, { sonnet });
  expect(await readMessage()).toEqual({ type: "done", value });
});

test("configure seeds storage before the plugin constructor", () => {
  const { sonnet } = hostSchema.parse(globalThis);
  sonnet.configure(JSON.stringify({ hide: false, user: "" }));
  sonnet.load((req, mod) => {
    class Demo {
      constructor() {
        const lib = req("@libs/storage");
        if (!("storage" in lib)) {
          throw new Error("Missing storage");
        }
        expect(lib.storage.get("hide") === false).toBe(true);
        expect(lib.storage.get("user") === "").toBe(true);
        expect(lib.storage.getAllKeys()).toHaveLength(2);
      }
    }
    mod.exports.default = Object.assign(new Demo(), demoPlugin);
  });
});

test("configure reports a malformed setting by name", () => {
  const { sonnet } = hostSchema.parse(globalThis);
  expect(() => sonnet.configure('{"hide":42}')).toThrow(
    "configure: invalid hide",
  );
});

test("load reports a missing plugin export", () => {
  const { sonnet } = hostSchema.parse(globalThis);
  expect(() => sonnet.load(() => undefined)).toThrow(
    "load: invalid value",
  );
});

test("start reports the invalid call field", async () => {
  const { sonnet } = hostSchema.parse(globalThis);
  sonnet.load((_, mod) => {
    mod.exports.default = demoPlugin;
  });
  sonnet.start('{"name":"parseNovel","path":42}');
  expect(await readMessage()).toEqual({
    type: "error",
    code: "broken",
    message: "PluginError: start: invalid path",
  });
});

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

test("host passes the novel path and keeps page count", async () => {
  startCall({ name: "parseNovel", path: "/dragon" });
  expect(await readMessage()).toEqual({
    type: "done",
    value: { name: "Dragon", path: "/dragon", totalPages: 3 },
  });
});

test("popular list reports the first malformed field", async () => {
  startCall(
    { name: "popularNovels", page: 1, latest: false },
    { popularNovels: () => Promise.resolve([{ name: [] }]) },
  );
  expect(await readMessage()).toEqual({
    type: "error",
    code: "broken",
    message: "PluginError: popularNovels: invalid 0.name",
  });
});

test("search reports a missing result path", async () => {
  startCall(
    { name: "searchNovels", term: "dragon", page: 1 },
    { searchNovels: () => Promise.resolve([{ name: "Dragon" }]) },
  );
  expect(await readMessage()).toEqual({
    type: "error",
    code: "broken",
    message: "PluginError: searchNovels: invalid 0.path",
  });
});

test("novel details report the first malformed chapter field", async () => {
  startCall(
    { name: "parseNovel", path: "/dragon" },
    {
      parseNovel: () =>
        Promise.resolve({
          name: "Dragon",
          path: "/dragon",
          chapters: [{ name: "First", path: {} }],
        }),
    },
  );
  expect(await readMessage()).toEqual({
    type: "error",
    code: "broken",
    message: "PluginError: parseNovel: invalid chapters.0.path",
  });
});

test.each([["novel"], ["movie"], [42], [true], [{}], [[]], [null]])(
  "novel details keep loose fields and validate kind (%j)",
  async (kind) => {
    const val = {
      name: "Dragon",
      path: "/dragon",
      cover: null,
      totalPages: "3",
      chapters: [{ name: 1, path: "/one", releaseTime: null, tag: 1 }],
      extra: { tags: [] },
    };
    const raw = Object.freeze({ ...val, kind });
    startCall(
      { name: "parseNovel", path: val.path },
      { parseNovel: () => Promise.resolve(raw) },
    );
    expect(await readMessage()).toEqual({
      type: "done",
      value: kind === "novel" ? { ...val, kind } : val,
    });
  },
);

test("novel result validation reads serialized fields", async () => {
  const val = {
    name: "Dragon",
    path: "/dragon",
    chapters: [
      { name: "First", path: "/first", releaseTime: new Date(0) },
    ],
  };
  const parse = () => Promise.resolve(val);
  const fn = z.custom<Plugin["parseNovel"]>().parse(parse);
  startCall(
    { name: "parseNovel", path: "/dragon" },
    { parseNovel: fn },
  );
  expect(await readMessage()).toEqual({
    type: "done",
    value: {
      name: "Dragon",
      path: "/dragon",
      chapters: [
        {
          name: "First",
          path: "/first",
          releaseTime: "1970-01-01T00:00:00.000Z",
        },
      ],
    },
  });
});

test("novel result validation reports a circular value", async () => {
  const links: Array<z.infer<typeof jsonSchema>> = [];
  links.push(links);
  const val = { name: "Dragon", path: "/dragon", chapters: links };
  startCall(
    { name: "parseNovel", path: "/dragon" },
    { parseNovel: () => Promise.resolve(val) },
  );
  expect(await readMessage()).toEqual({
    type: "error",
    code: "broken",
    message: "PluginError: parseNovel: invalid value",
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
    message: "PluginError: parsePage: invalid value",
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
    stated: () => {
      throw new Error("This chapter is locked");
    },
    broken: () => {
      throw new TypeError("chapter failed");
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

test("host includes the challenged page URL", async () => {
  startCall(chapterCall, {
    parseChapter: async () => {
      const html = await fetchText("https://demo.test/start");
      pluginErrors.assertNoChallenge(html);
      return "";
    },
  });
  const { id } = z
    .object({ id: z.number() })
    .parse(await readMessage());
  const url = "https://demo.test/check";
  const body = "<title>Just a moment</title>";
  reply(id, JSON.stringify({ status: 200, url, headers: {}, body }));
  const err = await readMessage();
  expect(err).toMatchObject({ type: "error", code: "challenge", url });
});

test("a page with an ordinary Cloudflare script is no challenge", () => {
  const src = "/cdn-cgi/challenge-platform/scripts/jsd/main.js";
  const html = `<title>Works</title><script src="${src}"></script>`;
  expect(() => {
    pluginErrors.assertNoChallenge(html);
  }).not.toThrow();
});
