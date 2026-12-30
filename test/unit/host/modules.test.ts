import { expect, test } from "bun:test";
import { PluginError } from "#host/errors.ts";
import { createRequire } from "#host/modules.ts";

const require = createRequire({ token: "saved", adult: false });

function errorsModule() {
  const lib = require("@libs/pluginError");
  if (!("httpError" in lib)) {
    throw new Error("Plugin error module is missing");
  }
  return lib;
}

function storageModule(load = require) {
  const lib = load("@libs/storage");
  if (!("sessionStorage" in lib)) {
    throw new Error("Storage module is missing");
  }
  return lib;
}

test("checkResponse returns a successful response as is", () => {
  const res = { ok: true, status: 200, body: "page" };
  expect(errorsModule().checkResponse(res)).toBe(res);
});

test("plugin error builders keep code and message", () => {
  const errors = errorsModule();
  const made = errors.createPluginError("locked", "Chapter is locked");
  expect([made.code, made.message]).toEqual([
    "locked",
    "Chapter is locked",
  ]);
  const http = errors.httpError(503);
  expect([http.code, http.message]).toEqual(["http", "HTTP 503"]);
  expect(errors.isPluginError(http)).toBe(true);
  expect(errors.isPluginError(new Error("HTTP 503"))).toBe(false);
});

test("assertNoChallenge accepts an ordinary page", () => {
  const errors = errorsModule();
  expect(() => {
    errors.assertNoChallenge("<title>A Long Novel</title>");
  }).not.toThrow(PluginError);
});

test("storage starts with saved settings and keeps edits", () => {
  const { storage } = storageModule();
  expect(storage.get("token")).toBe("saved");
  expect(storage.get("adult")).toBe(false);
  storage.set("page", 3);
  expect(storage.getAllKeys()).toEqual(["token", "adult", "page"]);
  storage.delete("token");
  expect(storage.get("token")).toBeUndefined();
  storage.clearAll();
  expect(storage.getAllKeys()).toEqual([]);
});

test("local and session stores start empty and stay apart", () => {
  const { localStorage, sessionStorage } = storageModule(
    createRequire({ token: "saved" }),
  );
  expect(localStorage.getAllKeys()).toEqual([]);
  localStorage.set("seen", true);
  expect(sessionStorage.get("seen")).toBeUndefined();
});

test.each([
  ["https://demo.test/a", true],
  ["//demo.test/a", true],
  ["/a", false],
  ["a/b", false],
  ["mailto:a@demo.test", false],
])("isUrlAbsolute reads %s", (url, want) => {
  const lib = require("@libs/isAbsoluteUrl");
  if (!("isUrlAbsolute" in lib)) {
    throw new Error("URL module is missing");
  }
  expect(lib.isUrlAbsolute(url)).toBe(want);
});

test("urlencode round trips reserved characters", () => {
  const lib = require("urlencode");
  if (!("encode" in lib)) {
    throw new Error("URL coding module is missing");
  }
  expect(lib.encode("a b&c/d")).toBe("a%20b%26c%2Fd");
  expect(lib.decode("a%20b%26c%2Fd")).toBe("a b&c/d");
});
