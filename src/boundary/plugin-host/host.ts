import "./polyfills.ts";
import { ResultAsync } from "neverthrow";
import { z } from "zod";
import { next, reply, send, wake } from "./channel.ts";
import { fetchApi } from "./fetch.ts";
import { createRequire } from "./modules.ts";
import type { PluginRequire } from "./modules.ts";

const jsonSchema = z.json();
type Json = z.infer<typeof jsonSchema>;

interface Plugin {
  id: string;
  searchNovels: (term: string, page: number) => Promise<Json>;
  parseNovel: (path: string) => Promise<Json>;
  parseChapter: (path: string) => Promise<Json>;
}

interface PluginModule {
  exports: { default?: Plugin };
}

type Evaluate = (
  require: PluginRequire,
  module: PluginModule,
  exports: PluginModule["exports"],
) => void;

const callSchema = z.discriminatedUnion("name", [
  z.object({
    name: z.literal("searchNovels"),
    term: z.string(),
    page: z.number(),
  }),
  z.object({ name: z.literal("parseNovel"), path: z.string() }),
  z.object({ name: z.literal("parseChapter"), path: z.string() }),
]);
const shapeSchema = z.looseObject({
  id: z.string(),
  searchNovels: z.unknown(),
  parseNovel: z.unknown(),
  parseChapter: z.unknown(),
});
const pluginSchema = z.custom<Plugin>(
  (value) => shapeSchema.safeParse(value).success,
  "This file is not an LNReader plugin",
);
const evaluateSchema = z.custom<Evaluate>(
  (value) => typeof value === "function",
);

let plugin: Plugin | undefined;

async function run(json: string): Promise<Json> {
  const target = pluginSchema.parse(plugin);
  const call = callSchema.parse(JSON.parse(json));
  switch (call.name) {
    case "searchNovels":
      return target.searchNovels(call.term, call.page);
    case "parseNovel":
      return target.parseNovel(call.path);
    case "parseChapter":
      return target.parseChapter(call.path);
  }
}

async function answer(json: string) {
  await ResultAsync.fromPromise(run(json), String).match(
    (value) => {
      send({ type: "done", value });
    },
    (message) => {
      send({ type: "error", message });
    },
  );
}

Object.assign(globalThis, {
  fetch: fetchApi,
  sonnet: {
    load: (code: string) => {
      const module: PluginModule = { exports: {} };
      const evaluate = evaluateSchema.parse(
        new Function("require", "module", "exports", code),
      );
      evaluate(createRequire(), module, module.exports);
      plugin = pluginSchema.parse(module.exports.default);
      return plugin.id;
    },
    start: (json: string) => {
      void answer(json);
      return "";
    },
    next,
    reply: (id: number, json: string) => {
      reply(id, json);
      return "";
    },
    wake: (id: number) => {
      wake(id);
      return "";
    },
  },
});
