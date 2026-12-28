import { gcm } from "@noble/ciphers/aes.js";
import { bytesToUtf8, utf8ToBytes } from "@noble/ciphers/utils.js";
import { load } from "cheerio";
import dayjs from "dayjs";
import { Parser } from "htmlparser2";
import type { z } from "zod";
import type { SdkModules } from "./contract.ts";
import { isChallengeHtml, PluginError } from "./errors.ts";
import { fetchApi, fetchText } from "./fetch.ts";

/**
 * Create the import function of one plugin.
 *
 * @param settings - Values available in storage during evaluation.
 * @returns A lookup function. Unknown names cause a {@link PluginError}.
 */
export function createRequire(
  settings?: Record<string, string | boolean>,
): PluginRequire {
  const modules = new Map(Object.entries(createModules(settings)));
  return (name) => {
    const module = modules.get(name);
    if (module === undefined) {
      throw new PluginError("module", `Unknown module ${name}`);
    }
    return module;
  };
}

const pluginError = {
  PluginError,
  createPluginError: (code: string, message?: string) =>
    new PluginError(code, message),
  httpError: (status: number) =>
    new PluginError("http", `HTTP ${status}`),
  checkResponse: <T extends { ok: boolean; status: number }>(
    response: T,
  ) => {
    if (!response.ok) {
      throw new PluginError("http", `HTTP ${response.status}`);
    }
    return response;
  },
  isChallengeHtml,
  assertNoChallenge: (html: string) => {
    if (isChallengeHtml(html)) {
      throw new PluginError("challenge", "Browser check needed");
    }
  },
  isPluginError: (error: unknown): error is PluginError =>
    error instanceof PluginError,
};

function createModules(settings?: Record<string, string | boolean>) {
  const libraries = {
    "@libs/aes": { gcm },
    "@libs/defaultCover": { defaultCover },
    "@libs/fetch": { fetchApi, fetchText },
    "@libs/filterInputs": { FilterTypes },
    "@libs/isAbsoluteUrl": {
      isUrlAbsolute: (url: string) => absoluteUrlPattern.test(url),
    },
    "@libs/novelStatus": { NovelStatus },
    "@libs/pluginError": pluginError,
    "@libs/storage": {
      storage: createStorage(settings),
      localStorage: createStorage(),
      sessionStorage: createStorage(),
    },
    "@libs/utils": { bytesToUtf8, utf8ToBytes },
  } satisfies SdkModules;
  return {
    cheerio: { load },
    dayjs,
    htmlparser2: { Parser },
    urlencode: {
      encode: encodeURIComponent,
      decode: decodeURIComponent,
    },
    ...libraries,
  };
}

type PluginModules = ReturnType<typeof createModules>;
export type PluginRequire = (
  name: string,
) => PluginModules[keyof PluginModules];

type Stored = z.infer<ReturnType<typeof z.json>>;

function createStorage(entries?: Record<string, Stored>) {
  const values = new Map(Object.entries(entries ?? {}));
  return {
    set: (key: string, value: Stored) => {
      values.set(key, value);
    },
    get: (key: string) => values.get(key),
    getAllKeys: () => [...values.keys()],
    delete: (key: string) => {
      values.delete(key);
    },
    clearAll: () => {
      values.clear();
    },
  };
}

const NovelStatus = {
  Unknown: "Unknown",
  Ongoing: "Ongoing",
  Completed: "Completed",
  Licensed: "Licensed",
  PublishingFinished: "Publishing Finished",
  Cancelled: "Cancelled",
  OnHiatus: "On Hiatus",
  STUB: "STUB",
  Inactive: "Inactive",
} as const;

const FilterTypes = {
  TextInput: "Text",
  Picker: "Picker",
  CheckboxGroup: "Checkbox",
  Switch: "Switch",
  ExcludableCheckboxGroup: "XCheckbox",
  MultiText: "MultiText",
} as const;

// empty means no cover. Our app draws a title in its place.
const defaultCover = "";
const absoluteUrlPattern = /^(?:[a-z][a-z\d+.-]*:)?\/\//iu;
