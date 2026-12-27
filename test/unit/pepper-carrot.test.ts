import { afterAll, beforeAll, expect, test } from "bun:test";
import { compileFunction } from "node:vm";
import { z } from "zod";
import { next, reply } from "#src/boundary/plugin-host/channel.ts";
import type {
  Evaluate,
  PluginCall,
} from "#src/boundary/plugin-host/host.ts";

const site = "https://www.peppercarrot.com";
const indexPath = "/en/webcomics/peppercarrot.html";
const episode2Path = "/en/webcomic/ep02_Sample.html";
const episode11Path = "/en/webcomic/ep11_Another.html";
const imageDir = "/0_sources/ep02_Sample/low-res/";
const episodeList = `
<figure class="thumbnail translated">
  <figcaption><a href="${site}${episode11Path}">Episode 11: Another</a></figcaption>
</figure>
<figure class="thumbnail translated">
  <figcaption><a href="${episode2Path}">Episode 2: Sample</a></figcaption>
</figure>`;
const imageNames = ["en_Test_P00.jpg", "en_Test_P01.jpg"] as const;
const episodePage = `
<img src="/cover.jpg" alt="Unrelated picture">
<div class="webcomic-page"><img src="${imageDir}${imageNames[0]}"></div>
<div class="webcomic-page"><img src="${site}${imageDir}${imageNames[1]}"></div>`;

const savedGlobals = {
  clearTimeout: globalThis.clearTimeout,
  console: globalThis.console,
  FormData: globalThis.FormData,
  Headers: globalThis.Headers,
  fetch: globalThis.fetch,
  setTimeout: globalThis.setTimeout,
};
const hostSchema = z.object({
  sonnet: z.object({
    load: z.custom<(evaluate: Evaluate) => string>(),
    start: z.custom<(json: string) => string>(),
  }),
});
const requestSchema = z.object({
  type: z.literal("fetch"),
  id: z.number(),
  url: z.string(),
});
const messageSchema = z.json();

beforeAll(async () => {
  const build = await Bun.build({
    entrypoints: ["plugins/pepper-carrot/index.ts"],
    target: "browser",
    format: "cjs",
    external: ["@libs/fetch", "cheerio"],
  });
  expect(build.outputs).toHaveLength(1);
  const file = build.outputs[0];
  if (file === undefined) {
    throw new Error("Pepper&Carrot bundle is missing.");
  }
  const fn = compileFunction(await file.text(), [
    "require",
    "module",
    "exports",
  ]);
  const run = z.custom<Evaluate>().parse(fn);
  await import("#src/boundary/plugin-host/host.ts");
  expect(hostSchema.parse(globalThis).sonnet.load(run)).toBe(
    "pepper-carrot",
  );
});

afterAll(() => {
  Object.assign(globalThis, savedGlobals);
});

const receive = async () =>
  messageSchema.parse(JSON.parse(await next()));

function start(call: PluginCall): void {
  hostSchema.parse(globalThis).sonnet.start(JSON.stringify(call));
}

async function answerPage(path: string, body: string): Promise<void> {
  const { id, url } = requestSchema.parse(await receive());
  expect(url).toBe(`${site}${path}`);
  reply(id, JSON.stringify({ status: 200, url, headers: {}, body }));
}

test("Pepper&Carrot lists a single comic on page one", async () => {
  start({ name: "popularNovels", page: 1, latest: false });
  expect(await receive()).toMatchObject({
    type: "done",
    value: [{ name: "Pepper&Carrot", path: indexPath }],
  });
  start({ name: "popularNovels", page: 2, latest: false });
  expect(await receive()).toEqual({ type: "done", value: [] });
});

test("Pepper&Carrot search finds its comic by title", async () => {
  start({ name: "searchNovels", term: "Pepper & Carrot", page: 1 });
  expect(await receive()).toMatchObject({
    type: "done",
    value: [{ name: "Pepper&Carrot", path: indexPath }],
  });
  start({ name: "searchNovels", term: "unrelated", page: 1 });
  expect(await receive()).toEqual({ type: "done", value: [] });
});

test("Pepper&Carrot declares a comic without accounts", async () => {
  start({ name: "details" });
  expect(await receive()).toEqual({
    type: "done",
    value: { hasAccounts: false, kind: "comic" },
  });
});

test("Pepper&Carrot credits its creator and orders episodes", async () => {
  start({ name: "parseNovel", path: indexPath });
  await answerPage(indexPath, episodeList);
  expect(await receive()).toMatchObject({
    type: "done",
    value: {
      name: "Pepper&Carrot",
      path: indexPath,
      author: "David Revoy",
      summary: expect.stringMatching(
        /David Revoy.*CC BY 4\.0.*https:\/\/www\.peppercarrot\.com/su,
      ),
      chapters: [
        {
          name: "Episode 2: Sample",
          path: episode2Path,
          chapterNumber: 2,
        },
        {
          name: "Episode 11: Another",
          path: episode11Path,
          chapterNumber: 11,
        },
      ],
    },
  });
});

test("Pepper&Carrot serves English pictures in site order", async () => {
  start({ name: "parseChapter", path: episode2Path });
  await answerPage(episode2Path, episodePage);
  expect(await receive()).toEqual({
    type: "done",
    value: {
      type: "pictures",
      urls: imageNames.map((name) => `${site}${imageDir}${name}`),
    },
  });
});

test.each([
  "<main>New layout</main>",
  `${episodeList}<figure class="thumbnail"><figcaption>Moved</figcaption></figure>`,
])("Pepper&Carrot reports episode list drift (%s)", async (body) => {
  start({ name: "parseNovel", path: indexPath });
  await answerPage(indexPath, body);
  expect(await receive()).toEqual({
    type: "error",
    code: "stated",
    message: "Pepper&Carrot episode list format changed.",
  });
});
