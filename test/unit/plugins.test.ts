import { afterAll, beforeAll, describe, expect, test } from "bun:test";
import { readdirSync, readFileSync } from "node:fs";
import { compileFunction } from "node:vm";
import { z } from "zod";
import { next, reply } from "#host/channel.ts";
import type { Evaluate } from "#host/host.ts";

const requiredCalls = [
  "popularNovels",
  "searchNovels",
  "details",
  "parseNovel",
  "parseChapter",
];
const fixtureSchema = z.strictObject({
  cases: z
    .array(
      z.strictObject({
        call: z.looseObject({ name: z.string() }),
        pages: z.array(
          z.strictObject({
            url: z.string(),
            body: z.array(z.string()),
          }),
        ),
        value: z.json(),
      }),
    )
    .refine(
      (cases) =>
        requiredCalls.every((name) =>
          cases.some((entry) => entry.call.name === name),
        ),
      `needs a case for each of ${requiredCalls.join(", ")}`,
    ),
});
type Case = z.infer<typeof fixtureSchema>["cases"][number];

const hostSchema = z.object({
  momiji: z.object({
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
const savedGlobals = {
  clearTimeout: globalThis.clearTimeout,
  console: globalThis.console,
  FormData: globalThis.FormData,
  Headers: globalThis.Headers,
  fetch: globalThis.fetch,
  setTimeout: globalThis.setTimeout,
};

const pluginIds = readdirSync("plugins", { withFileTypes: true })
  .filter((entry) => entry.isDirectory())
  .map((entry) => entry.name);

// names that our app answers when a plugin imports them.
const appModules = [
  ...readFileSync("sdk/modules.d.ts", "utf8").matchAll(
    /declare module "([^"]+)"/gu,
  ),
].flatMap((match) => match.slice(1));
const external = [
  ...appModules,
  "cheerio",
  "dayjs",
  "htmlparser2",
  "urlencode",
];

beforeAll(async () => {
  await import("#host/host.ts");
});
afterAll(() => {
  Object.assign(globalThis, savedGlobals);
});

const receive = async () =>
  messageSchema.parse(JSON.parse(await next()));

function readFixture(id: string) {
  const file = `plugins/${id}/fixture.json`;
  return fixtureSchema.parse(JSON.parse(readFileSync(file, "utf8")));
}

async function loadPlugin(id: string): Promise<void> {
  const build = await Bun.build({
    entrypoints: [`plugins/${id}/index.ts`],
    target: "browser",
    format: "cjs",
    external,
  });
  const code = await build.outputs[0]?.text();
  const evaluate = z
    .custom<Evaluate>((val) => typeof val === "function")
    .parse(
      compileFunction(code ?? "", ["require", "module", "exports"]),
    );
  expect(hostSchema.parse(globalThis).momiji.load(evaluate)).toBe(id);
}

async function runCase(id: string, entry: Case): Promise<void> {
  await loadPlugin(id);
  hostSchema.parse(globalThis).momiji.start(JSON.stringify(entry.call));
  for (const page of entry.pages) {
    const request = requestSchema.parse(await receive());
    expect(request.url).toBe(page.url);
    reply(
      request.id,
      JSON.stringify({
        status: 200,
        url: page.url,
        headers: {},
        body: page.body.join("\n"),
      }),
    );
  }
  expect(await receive()).toEqual({ type: "done", value: entry.value });
}

test("finds plugins to check", () => {
  expect(pluginIds).not.toEqual([]);
});

describe.each(pluginIds)("plugin %s", (id) => {
  let cases: Array<Case>;
  try {
    ({ cases } = readFixture(id));
  } catch (error) {
    test("has a valid fixture.json", () => {
      throw error;
    });
    return;
  }
  test.each(cases.map((entry) => [entry.call.name, entry] as const))(
    "%s",
    async (_, entry) => {
      await runCase(id, entry);
    },
  );
});
