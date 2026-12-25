import { expect, test } from "bun:test";
import { z } from "zod";
import { next, reply } from "../../src/boundary/plugin-host/channel.ts";
import { fetchApi } from "../../src/boundary/plugin-host/fetch.ts";
import {
  PluginForm,
  PluginHeaders,
} from "../../src/boundary/plugin-host/web-types.ts";

const messageSchema = z.looseObject({
  id: z.number(),
  body: z.string().nullable(),
  headers: z.record(z.string(), z.string()),
});

async function sent(options: Parameters<typeof fetchApi>[1]) {
  const response = fetchApi("https://demo.test/", options);
  const message = messageSchema.parse(JSON.parse(await next()));
  const page = { status: 200, url: "", headers: {}, body: "" };
  reply(message.id, JSON.stringify(page));
  await response;
  return message;
}

test("fetchApi sends form fields as a multipart body", async () => {
  const form = new PluginForm();
  form.append("action", "chapters");
  form.append('a"b', 7);
  const { body, headers } = await sent({
    method: "POST",
    headers: { "content-type": "text/plain" },
    body: form,
  });
  const boundary = String(headers["Content-Type"]).split("=")[1] ?? "";
  expect(headers["content-type"]).toBeUndefined();
  expect(body).toBe(
    [
      `--${boundary}`,
      'Content-Disposition: form-data; name="action"',
      "",
      "chapters",
      `--${boundary}`,
      'Content-Disposition: form-data; name="a%22b"',
      "",
      "7",
      `--${boundary}--`,
      "",
    ].join("\r\n"),
  );
});

test("PluginForm replaces and removes fields by name", () => {
  const form = new PluginForm();
  form.append("page", 1);
  form.append("page", 2);
  form.set("page", 3);
  expect([...form]).toEqual([["page", "3"]]);
  form.delete("page");
  expect(form.has("page")).toBe(false);
});

test("fetchApi sends headers from a header object", async () => {
  const headers = new PluginHeaders({ Referer: "https://demo.test" });
  headers.append("Accept", "text/html");
  headers.append("accept", "text/plain");
  const message = await sent({ headers });
  expect(message.headers).toEqual({
    referer: "https://demo.test",
    accept: "text/html, text/plain",
  });
  headers.delete("ACCEPT");
  expect(headers.has("accept")).toBe(false);
});
