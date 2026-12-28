import { expect, test } from "bun:test";
import { findStale } from "./stale.ts";

const fun = (name: string, doc: string, text: string) => ({
  text,
  file: String.raw`source\Cover.kt`,
  range: { start: { line: 4 } },
  metaVariables: {
    single: { DOC: { text: doc }, NAME: { text: name } },
  },
});
const before = [fun("one", "/** Count. */", "fun one() = 1")];

test("lists a function whose code changed below its comment", () => {
  const after = [fun("one", "/** Count. */", "fun one() = 2")];
  expect(findStale(before, after)).toEqual(["source/Cover.kt:5 one"]);
});

test("skips new comments, new and moved functions, white space", () => {
  const after = [
    fun("one", "/** Count pages. */", "fun one() = 2"),
    fun("two", "/** Count. */", "fun two() = 2"),
    {
      ...fun("one", "/** Count. */", "fun one() =\n    1"),
      file: "Tile.kt",
    },
  ];
  expect(findStale(before, after)).toEqual([]);
});
