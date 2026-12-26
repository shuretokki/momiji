import "./polyfills.ts";
import { ResultAsync } from "neverthrow";
import { z } from "zod";
import {
  next,
  reply,
  resetChannel,
  resolveChallengeUrl,
  send,
  wake,
} from "./channel.ts";
import { PluginError } from "./errors.ts";
import { fetchApi } from "./fetch.ts";
import { createRequire } from "./modules.ts";
import type { PluginRequire } from "./modules.ts";

type Json = z.infer<ReturnType<typeof z.json>>;
const filterValuesSchema = z.record(
  z.string(),
  z.object({ type: z.string(), value: z.json() }),
);
type FilterValues = z.infer<typeof filterValuesSchema>;
type FilterDefinition = FilterValues[string] & Record<string, Json>;

const settingValuesSchema = z.record(
  z.string(),
  z.union([z.string(), z.boolean()]),
);
const settingLabelSchema = z.object({ label: z.string() });
const settingSchema = z.union([
  settingLabelSchema.extend({
    type: z.literal("Switch"),
    value: z.boolean(),
  }),
  settingLabelSchema.extend({
    type: z.literal("Select"),
    value: z.string(),
    options: z.array(settingLabelSchema.extend({ value: z.string() })),
  }),
  settingLabelSchema.extend({
    type: z.literal("Text").default("Text"),
    value: z.string(),
  }),
]);
const settingsSchema = z.record(z.string(), z.unknown());
const DETAIL_NAMES = ["hasAccounts", "openingMarksRead"];

export interface Plugin {
  id: string;
  imageRequestInit?: unknown;
  filters?: Record<string, FilterDefinition>;
  pluginSettings?: unknown;
  sonnet?: unknown;
  popularNovels: (
    page: number,
    options: {
      showLatestNovels: boolean;
      filters: FilterValues | undefined;
    },
  ) => Promise<Json>;
  searchNovels: (term: string, page: number) => Promise<Json>;
  parseNovel: (path: string) => Promise<Json>;
  parsePage?: (path: string, page: string) => Promise<Json>;
  parseChapter: (path: string) => Promise<Json>;
}

interface PluginModule {
  exports: { default?: Plugin };
}

export type Evaluate = (
  require: PluginRequire,
  module: PluginModule,
  exports: PluginModule["exports"],
) => void;

const callSchema = z.discriminatedUnion("name", [
  z.object({ name: z.literal("filters") }),
  z.object({ name: z.literal("settings") }),
  z.object({ name: z.literal("details") }),
  z.object({ name: z.literal("pictureHeaders") }),
  z.object({
    name: z.literal("popularNovels"),
    page: z.number(),
    latest: z.boolean(),
    filters: filterValuesSchema.optional(),
  }),
  z.object({
    name: z.literal("searchNovels"),
    term: z.string(),
    page: z.number(),
  }),
  z.object({ name: z.literal("parseNovel"), path: z.string() }),
  z.object({
    name: z.literal("parsePage"),
    path: z.string(),
    page: z.string(),
  }),
  z.object({ name: z.literal("parseChapter"), path: z.string() }),
]);
export type PluginCall = z.infer<typeof callSchema>;

const chaptersSchema = z.object({ chapters: z.array(z.json()) });
const MAX_PICTURE_HEADERS = 20;
const pictureHeadersSchema = z.object({
  headers: z
    .record(z.string(), z.string())
    .refine(
      (headers) => Object.keys(headers).length <= MAX_PICTURE_HEADERS,
    ),
});
const pictureSchema = z.union([
  pictureHeadersSchema,
  z.unknown().transform(() => ({ headers: {} })),
]);
const chapterSchema = z
  .union([z.string(), z.object({ pages: z.array(z.string()).min(1) })])
  .transform((val): Json =>
    typeof val === "string"
      ? { type: "text", html: val }
      : { type: "pictures", urls: val.pages },
  );
const shapeSchema = z.looseObject({
  id: z.string(),
  popularNovels: z.custom((val) => typeof val === "function"),
  searchNovels: z.unknown(),
  parseNovel: z.unknown(),
  parseChapter: z.unknown(),
});
const pluginSchema = z.custom<Plugin>(
  (value) => shapeSchema.safeParse(value).success,
  "This file is not an LNReader plugin",
);

let plugin: Plugin | undefined;
let callId = 0;
let settings: z.infer<typeof settingValuesSchema> | undefined;

function configure(json: string): string {
  settings = settingValuesSchema.parse(JSON.parse(json));
  return "";
}

function parseSettingDefinitions(value: unknown): Json {
  const defs = settingsSchema.safeParse(value);
  if (!defs.success) {
    return {};
  }
  return Object.fromEntries(
    Object.entries(defs.data).flatMap(([key, entry]) => {
      const def = settingSchema.safeParse(entry);
      return def.success ? [[key, def.data]] : [];
    }),
  );
}

function parseDetails(raw: unknown): Json {
  const details = settingsSchema.safeParse(raw);
  return Object.fromEntries(
    DETAIL_NAMES.flatMap((name) => {
      const flag = z.boolean().safeParse(details.data?.[name]);
      return flag.success ? [[name, flag.data]] : [];
    }),
  );
}

/** What a plugin declares about itself, by call name. */
const declared = {
  filters: (target: Plugin): Json => ({ ...target.filters }),
  settings: (target: Plugin) =>
    parseSettingDefinitions(target.pluginSettings),
  details: (target: Plugin) => parseDetails(target.sonnet),
  pictureHeaders: (target: Plugin): Json =>
    pictureSchema.parse(target.imageRequestInit).headers,
};

function pickedFilters({ filters }: Plugin, picked?: FilterValues) {
  if (picked !== undefined || filters === undefined) {
    return picked;
  }
  return Object.fromEntries(
    Object.entries(filters).map(([key, { type, value }]) => [
      key,
      { type, value },
    ]),
  );
}

async function run(json: string): Promise<Json> {
  const target = pluginSchema.parse(plugin);
  const call = callSchema.parse(JSON.parse(json));
  switch (call.name) {
    case "popularNovels":
      return target.popularNovels(call.page, {
        showLatestNovels: call.latest,
        filters: pickedFilters(target, call.filters),
      });
    case "searchNovels":
      return target.searchNovels(call.term, call.page);
    case "parseNovel":
      return target.parseNovel(call.path);
    case "parsePage":
      return chaptersSchema.parse(
        await target.parsePage?.(call.path, call.page),
      );
    case "parseChapter":
      return chapterSchema.parse(await target.parseChapter(call.path));
    default:
      return declared[call.name](target);
  }
}

function errorCode(err: unknown) {
  if (err instanceof PluginError) {
    return err.code;
  }
  // a plugin throws a plain error to explain itself. A bug throws a
  // named one, such as TypeError.
  const explains =
    err instanceof Error && err.name === "Error" && err.message !== "";
  return explains ? "stated" : "broken";
}

async function answer(json: string, id: number) {
  const sent = run(json).then((val) => {
    if (id === callId) {
      send({ type: "done", value: val });
    }
  });
  const res = await ResultAsync.fromPromise(sent, (err) => err);
  if (id === callId && res.isErr()) {
    const { error: err } = res;
    const code = errorCode(err);
    send({
      type: "error",
      code,
      message:
        code === "stated" && err instanceof Error
          ? err.message
          : String(err),
      url: code === "challenge" ? resolveChallengeUrl() : undefined,
    });
  }
}

Object.assign(globalThis, {
  fetch: fetchApi,
  sonnet: {
    configure,
    load: (evaluate: Evaluate) => {
      const module: PluginModule = { exports: {} };
      const require = createRequire(settings);
      settings = undefined;
      evaluate(require, module, module.exports);
      plugin = pluginSchema.parse(module.exports.default);
      return plugin.id;
    },
    start: (json: string) => {
      callId += 1;
      resetChannel();
      void answer(json, callId);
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
