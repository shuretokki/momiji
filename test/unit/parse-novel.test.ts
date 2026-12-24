import { expect, test } from "bun:test";
import fc from "fast-check";
import fixture from "../../shared/fixtures/novel.json";
import { parseNovel } from "../../src/novel/parse-novel.ts";

test("parseNovel accepts the shared fixture", () => {
  const novel = parseNovel(fixture)._unsafeUnwrap();
  expect(novel.status).toBe("completed");
  expect(novel.chapters.map((chapter) => chapter.read)).toEqual([
    true,
    false,
  ]);
});

test("parseNovel rejects an unknown status", () => {
  const novel = parseNovel({ ...fixture, status: "lost" });
  expect(novel.isErr()).toBe(true);
});

test("parseNovel never throws on untrusted input", () => {
  fc.assert(
    fc.property(fc.anything(), (input) => {
      expect(parseNovel(input).isErr()).toBe(true);
    }),
  );
});
