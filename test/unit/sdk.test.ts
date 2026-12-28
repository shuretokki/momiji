import { expect, test } from "bun:test";
import type { Filter } from "#sdk/plugin.ts";

// an android test reads this same file, which keeps both sides alike.
const sample = Bun.file("test/samples/filters.json");

test("matches filters that Android reads", async () => {
  const filters = {
    Text: { type: "Text", label: "Author", value: "A" },
    Picker: {
      type: "Picker",
      label: "Sort",
      value: "a",
      options: [{ label: "A", value: "a" }],
    },
    Checkbox: {
      type: "Checkbox",
      label: "Tags",
      value: ["a"],
      options: [{ label: "A", value: "a" }],
    },
    Switch: { type: "Switch", label: "Done", value: true },
    XCheckbox: {
      type: "XCheckbox",
      label: "Groups",
      value: { include: ["a"], exclude: ["b"] },
      options: [
        { label: "A", value: "a" },
        { label: "B", value: "b" },
      ],
    },
    MultiText: {
      type: "MultiText",
      label: "Authors",
      value: ["A", "B"],
    },
  } satisfies {
    [T in Filter["type"]]: Extract<Filter, { type: T }>;
  };
  expect(await sample.json()).toEqual(filters);
});
