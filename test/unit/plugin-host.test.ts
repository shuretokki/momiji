import { expect, test } from "bun:test";
import { z } from "zod";
import {
  next,
  reply,
  startTimer,
  stopTimer,
  wake,
} from "#src/boundary/plugin-host/channel.ts";
import { PluginError } from "#src/boundary/plugin-host/errors.ts";
import {
  fetchApi,
  fetchText,
} from "#src/boundary/plugin-host/fetch.ts";
import { createRequire } from "#src/boundary/plugin-host/modules.ts";

const messageSchema = z.looseObject({
  type: z.string(),
  id: z.number().default(0),
});
const receive = async () =>
  messageSchema.parse(JSON.parse(await next()));
const page = (status: number, body: string) =>
  JSON.stringify({
    status,
    url: "https://demo.test/",
    headers: { "Content-Type": "text/html" },
    body,
  });

test("fetchApi sends a form and reads its reply", async () => {
  const response = fetchApi("https://demo.test/", {
    method: "post",
    body: new URLSearchParams({ q: "dragon" }),
  });
  const message = await receive();
  expect(message).toMatchObject({
    type: "fetch",
    method: "POST",
    body: "q=dragon",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
    },
  });
  reply(message.id, page(200, "found"));
  const result = await response;
  expect(result.headers.get("content-type")).toBe("text/html");
  expect(await result.text()).toBe("found");
});

test("fetchApi rejects when the app reports an error", async () => {
  const failure = fetchApi("https://demo.test/").catch(String);
  const message = await receive();
  reply(message.id, JSON.stringify({ error: "offline" }));
  expect(await failure).toContain("offline");
});

test("response.json rejects malformed JSON", async () => {
  const res = fetchApi("https://demo.test/");
  const { id } = await receive();
  reply(id, page(200, "{"));
  const val = await (await res).json().catch(String);
  expect(val).toBe("SyntaxError: fetch.json(): invalid JSON");
});

test("response.json names an invalid nested value", async () => {
  const res = fetchApi("https://demo.test/");
  const { id } = await receive();
  reply(id, page(200, '{"count":1e400}'));
  const val = await (await res).json().catch(String);
  expect(val).toBe("PluginError: fetch.json(): invalid count");
});

test("fetchText returns no text for an error status", async () => {
  const text = fetchText("https://demo.test/");
  const message = await receive();
  reply(message.id, page(500, "broken"));
  expect(await text).toBe("");
});

test("stopTimer keeps a cancelled timer from running", async () => {
  const runs: Array<string> = [];
  const kept = startTimer(() => runs.push("kept"), 5);
  const cancelled = startTimer(() => runs.push("cancelled"), 5);
  await receive();
  await receive();
  stopTimer(cancelled);
  wake(cancelled);
  wake(kept);
  expect(runs).toEqual(["kept"]);
});

test("createRequire rejects an unknown module", () => {
  const load = createRequire();
  expect(() => load("fs")).toThrow(PluginError);
  expect(() => load("fs")).toThrow("Unknown module fs");
});
