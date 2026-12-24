import { gcm } from "@noble/ciphers/aes.js";
import { bytesToUtf8, utf8ToBytes } from "@noble/ciphers/utils.js";
import { load } from "cheerio";
import dayjs from "dayjs";
import { Parser } from "htmlparser2";
import type { z } from "zod";
import { fetchApi, fetchText } from "./fetch.ts";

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
};

const FilterTypes = {
  TextInput: "Text",
  Picker: "Picker",
  CheckboxGroup: "Checkbox",
  Switch: "Switch",
  ExcludableCheckboxGroup: "XCheckbox",
};

const DEFAULT_COVER =
  "https://github.com/LNReader/lnreader-plugins/blob/main/icons/src/coverNotAvailable.jpg?raw=true";
const ABSOLUTE_URL = /^(?:[a-z][a-z\d+.-]*:)?\/\//iu;
const CHALLENGE = /just a moment|cf-challenge|challenge-platform/iu;

class PluginError extends Error {
  readonly code: string;

  constructor(code: string, message = code) {
    super(message);
    this.name = "PluginError";
    this.code = code;
  }
}

const isChallengeHtml = (html: string) => CHALLENGE.test(html);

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
  isPluginError: (error: unknown) => error instanceof PluginError,
};

type Stored = z.infer<ReturnType<typeof z.json>>;

function createStorage() {
  const values = new Map<string, Stored>();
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

function createModules() {
  return {
    cheerio: { load },
    dayjs,
    htmlparser2: { Parser },
    urlencode: {
      encode: encodeURIComponent,
      decode: decodeURIComponent,
    },
    "@libs/aes": { gcm },
    "@libs/defaultCover": { defaultCover: DEFAULT_COVER },
    "@libs/fetch": { fetchApi, fetchText },
    "@libs/filterInputs": { FilterTypes },
    "@libs/isAbsoluteUrl": {
      isUrlAbsolute: (url: string) => ABSOLUTE_URL.test(url),
    },
    "@libs/novelStatus": { NovelStatus },
    "@libs/pluginError": pluginError,
    "@libs/storage": {
      storage: createStorage(),
      localStorage: createStorage(),
      sessionStorage: createStorage(),
    },
    "@libs/utils": { bytesToUtf8, utf8ToBytes },
  };
}

type Modules = ReturnType<typeof createModules>;
export type PluginRequire = (name: string) => Modules[keyof Modules];

/**
 * Create the import function of one plugin.
 *
 * @returns Function that gives a module by name. It throws when the
 * module is unknown.
 */
export function createRequire(): PluginRequire {
  const modules = new Map(Object.entries(createModules()));
  return (name) => {
    const module = modules.get(name);
    if (module === undefined) {
      throw new PluginError("module", `Unknown module ${name}`);
    }
    return module;
  };
}
