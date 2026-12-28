import "./polyfills.ts";
import { err, ok, Result, ResultAsync } from "neverthrow";
import { z } from "zod";
import type {
  Chapter,
  ChapterPage,
  PluginDetails,
  Setting,
} from "#sdk/plugin.ts";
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
import type {
  CheckedInputSchema,
  CheckedResultSchema,
} from "./results.ts";
import {
  novelLinksSchema,
  sourceNovelSchema,
  titleKindSchema,
} from "./results.ts";
import { readJson, validate } from "./validation.ts";

const jsonSchema = z.json();
type Json = z.infer<typeof jsonSchema>;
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
const settingInput = z.union([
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
const settingSchema = settingInput satisfies CheckedInputSchema<
  Setting,
  typeof settingInput
> &
  z.ZodType<Setting>;
const settingsSchema = z.record(z.string(), z.unknown());
const detailSchemas = {
  hasAccounts: z.boolean(),
  openingMarksRead: z.boolean(),
  kind: titleKindSchema,
} satisfies {
  [K in keyof PluginDetails]-?: z.ZodType<PluginDetails[K]>;
};

export interface Plugin {
  id: string;
  imageRequestInit?: unknown;
  filters?: Record<string, FilterDefinition>;
  pluginSettings?: unknown;
  momiji?: unknown;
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

const chapterPage = z.object({ chapters: z.array(z.json()) });
const chaptersSchema = chapterPage satisfies CheckedResultSchema<
  ChapterPage,
  typeof chapterPage
>;
const maxPictureHeaders = 20;
const pictureHeadersSchema = z.object({
  headers: z
    .record(z.string(), z.string())
    .refine(
      (headers) => Object.keys(headers).length <= maxPictureHeaders,
    ),
});
const chapterPictures = z.object({ pages: z.array(z.string()).min(1) });
const chapterSchema = (
  chapterPictures satisfies CheckedResultSchema<
    Exclude<Chapter, string>,
    typeof chapterPictures
  >
).transform((val): Json => ({ type: "pictures", urls: val.pages }));
const shapeSchema = z.looseObject({
  id: z.string(),
  popularNovels: z.custom((val) => typeof val === "function"),
  searchNovels: z.unknown(),
  parseNovel: z.unknown(),
  parseChapter: z.unknown(),
});
const pluginSchema = z.custom<Plugin>().superRefine((val, ctx) => {
  const shape = shapeSchema.safeParse(val);
  if (!shape.success) {
    ctx.addIssue({
      code: "custom",
      path: shape.error.issues[0]?.path,
    });
  }
});

let plugin: Plugin | undefined;
let callId = 0;
let settings: z.infer<typeof settingValuesSchema> | undefined;

function unwrapBridgeResult<T>(res: Result<T, Error>): T {
  if (res.isErr()) {
    throw res.error;
  }
  return res.value;
}

function configure(json: string): string {
  settings = unwrapBridgeResult(
    readJson("configure", settingValuesSchema, json),
  );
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
    Object.entries(detailSchemas).flatMap(([name, field]) => {
      const res = field.safeParse(details.data?.[name]);
      return res.success ? [[name, res.data]] : [];
    }),
  );
}

/** What a plugin declares about itself, by call name. */
const declared = {
  filters: (target: Plugin): Json => ({ ...target.filters }),
  settings: (target: Plugin) =>
    parseSettingDefinitions(target.pluginSettings),
  details: (target: Plugin) => parseDetails(target.momiji),
  pictureHeaders: (target: Plugin): Json =>
    pictureHeadersSchema.safeParse(target.imageRequestInit).data
      ?.headers ?? {},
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

function validateNovelResult(
  call: string,
  schema: z.ZodType<Json>,
  value: Json,
): Result<Json, Error> {
  return Result.fromThrowable(
    () => JSON.stringify(value),
    () => new PluginError("broken", `${call}: invalid value`),
  )()
    .andThen((json) => readJson(call, jsonSchema, json))
    .andThen((val) => validate(call, schema, val));
}

async function runCall(
  target: Plugin,
  call: PluginCall,
): Promise<Result<Json, Error>> {
  switch (call.name) {
    case "popularNovels": {
      const val = await target.popularNovels(call.page, {
        showLatestNovels: call.latest,
        filters: pickedFilters(target, call.filters),
      });
      return validateNovelResult(call.name, novelLinksSchema, val);
    }
    case "searchNovels": {
      const val = await target.searchNovels(call.term, call.page);
      return validateNovelResult(call.name, novelLinksSchema, val);
    }
    case "parseNovel": {
      const val = await target.parseNovel(call.path);
      return validateNovelResult(call.name, sourceNovelSchema, val);
    }
    case "parsePage":
      return validate(
        call.name,
        chaptersSchema,
        await target.parsePage?.(call.path, call.page),
      );
    case "parseChapter": {
      const val = await target.parseChapter(call.path);
      return typeof val === "string"
        ? ok({ type: "text", html: val })
        : validate(call.name, chapterSchema, val);
    }
    default:
      return ok(declared[call.name](target));
  }
}

async function run(json: string): Promise<Result<Json, Error>> {
  const res = validate("start", pluginSchema, plugin);
  if (res.isErr()) {
    return err(res.error);
  }
  const call = readJson("start", callSchema, json);
  return call.isErr()
    ? err(call.error)
    : runCall(res.value, call.value);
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
  const sent = run(json).then((res) => {
    if (id === callId && res.isOk()) {
      send({ type: "done", value: res.value });
    }
    return res;
  });
  const res = await ResultAsync.fromPromise(sent, (err) => err).andThen(
    (val) => val,
  );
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
  momiji: {
    configure,
    load: (evaluate: Evaluate) => {
      const module: PluginModule = { exports: {} };
      const require = createRequire(settings);
      settings = undefined;
      evaluate(require, module, module.exports);
      plugin = unwrapBridgeResult(
        validate("load", pluginSchema, module.exports.default),
      );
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
