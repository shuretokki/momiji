import { afterAll, expect, test } from "bun:test";

const saved = {
  clearTimeout: globalThis.clearTimeout,
  console: globalThis.console,
  FormData: globalThis.FormData,
  Headers: globalThis.Headers,
  setTimeout: globalThis.setTimeout,
  TextDecoder: globalThis.TextDecoder,
  TextEncoder: globalThis.TextEncoder,
};

afterAll(() => {
  Object.assign(globalThis, saved);
});

test("host gives plugins a console that prints nothing", async () => {
  // a query makes Bun run this file again after another test loads it.
  const fresh = "../../../host/polyfills.ts?console";
  await import(fresh);
  const host = globalThis.console;
  Object.assign(globalThis, saved);
  expect(host).not.toBe(saved.console);
  for (const name of [
    "debug",
    "error",
    "info",
    "log",
    "warn",
  ] as const) {
    expect(host[name]("from a plugin")).toBeUndefined();
  }
});
