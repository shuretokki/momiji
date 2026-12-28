import { expect, test } from "bun:test";
import { novelLinksSchema } from "#host/results.ts";

test("a listed title keeps its kind only when it is known", () => {
  const links = ["comic", "movie", undefined].map((kind) => ({
    name: "Dragon",
    path: "/dragon",
    kind,
  }));
  const kinds = novelLinksSchema.parse(links).map(({ kind }) => kind);
  expect(kinds).toEqual(["comic", undefined, undefined]);
});
