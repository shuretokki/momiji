import { afterAll, beforeAll, expect, test } from "bun:test";
import { z } from "zod";
import { next } from "#src/boundary/plugin-host/channel.ts";
import type {
  Evaluate,
  Plugin,
  PluginCall,
} from "#src/boundary/plugin-host/host.ts";
import { createRequire } from "#src/boundary/plugin-host/modules.ts";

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
const jsonSchema = z.json();
const tags = { type: "MultiText", label: "Tags", value: ["fantasy"] };
const finished = { type: "Switch", label: "Finished", value: false };
const definitions = { tags, finished };
const defaults = {
  tags: { type: "MultiText", value: ["fantasy"] },
  finished: { type: "Switch", value: false },
};
const chosen = { tags: { type: "MultiText", value: ["romance"] } };

beforeAll(async () => {
  await import("#src/boundary/plugin-host/host.ts");
});
afterAll(() => {
  Object.assign(globalThis, savedGlobals);
});

async function callHost(
  call: PluginCall,
  withFilters = true,
  imageRequestInit?: unknown,
) {
  const { sonnet } = hostSchema.parse(globalThis);
  sonnet.load((_, mod) => {
    const plugin: Plugin = {
      id: "demo",
      imageRequestInit,
      popularNovels: (page, { showLatestNovels, filters }) =>
        Promise.resolve([
          {
            name: "Demo",
            path: "/demo",
            page,
            showLatestNovels,
            filters: filters ?? null,
          },
        ]),
      searchNovels: () => Promise.resolve([]),
      parseNovel: () => Promise.resolve(null),
      parseChapter: () => Promise.resolve(""),
    };
    if (withFilters) {
      plugin.filters = definitions;
    }
    mod.exports.default = plugin;
  });
  sonnet.start(JSON.stringify(call));
  return jsonSchema.parse(JSON.parse(await next()));
}

test("filter module exposes MultiText", () => {
  expect(createRequire()("@libs/filterInputs")).toMatchObject({
    FilterTypes: { MultiText: "MultiText" },
  });
});

test.each([true, false])(
  "host lists filters (present=%s)",
  async (has) => {
    expect(await callHost({ name: "filters" }, has)).toEqual({
      type: "done",
      value: has ? definitions : {},
    });
  },
);

test.each([true, false])(
  "host passes defaults (present=%s)",
  async (has) => {
    const call: PluginCall = {
      name: "popularNovels",
      page: 3,
      latest: has,
    };
    expect(await callHost(call, has)).toEqual({
      type: "done",
      value: [
        {
          name: "Demo",
          path: "/demo",
          page: 3,
          showLatestNovels: has,
          filters: has ? defaults : null,
        },
      ],
    });
  },
);

test("host passes supplied filters unchanged", async () => {
  for (const filters of [chosen, {}]) {
    const call: PluginCall = {
      name: "popularNovels",
      page: 2,
      latest: false,
      filters,
    };
    expect(await callHost(call)).toEqual({
      type: "done",
      value: [
        {
          name: "Demo",
          path: "/demo",
          page: 2,
          showLatestNovels: false,
          filters,
        },
      ],
    });
  }
});

test("host returns only picture headers", async () => {
  const map = Object.fromEntries(
    Array.from({ length: 20 }, (_, i) => [`X-Header-${i}`, "value"]),
  );
  const res = await callHost({ name: "pictureHeaders" }, false, {
    headers: map,
    method: "POST",
    body: "ignored",
  });
  expect(res).toEqual({ type: "done", value: map });
});

const excessHeaders = Object.fromEntries(
  Array.from({ length: 21 }, (_, i) => [`X-Header-${i}`, "value"]),
);
test.each([
  ["missing", undefined],
  ["over limit", { headers: excessHeaders }],
  ["non-string", { headers: { Referer: 42 } }],
])("host returns no picture headers for %s input", async (_, init) => {
  const res = await callHost({ name: "pictureHeaders" }, false, init);
  expect(res).toEqual({ type: "done", value: {} });
});
