import { expect, test } from "bun:test";
import { checkDescription } from "./description.ts";

const templatePath = ".github/PULL_REQUEST_TEMPLATE.md";
const template = await Bun.file(templatePath).text();
const appPath = "android/app/src/main/res/values/strings.xml";
const saved = "saved-position";
const unknown = "unknown-position";
const knownIds = new Set([
  "REQ: saved-position",
  "AC: reopen-saved-chapter",
]);
const complete = [
  "## Requirements and evidence",
  "- REQ: saved-position",
  "- AC: reopen-saved-chapter",
  "- Change: Restore saved reading position.",
  "- Preserve: Keep existing chapter navigation.",
  "- Reuse/Gallery: Reuse existing reader views.",
  "- Check: REQ: saved-position | Reader restoration test passed.",
].join("\n");
const missingSection = [
  "Add one visible ## Requirements and evidence section.",
];
const unfilledFields = [
  "List affected IDs on separate REQ: slug lines. Find IDs in docs/spec/features/.",
  "List affected IDs on separate AC: slug lines. Find IDs in docs/spec/features/.",
  "Add one Change: line with concrete details.",
  "Add one Preserve: line with concrete details.",
  "Add one Reuse/Gallery: line with concrete details.",
  "Use Check: REQ: slug | actual result or specific reason.",
];

function check(
  description: string,
  changedPaths = [appPath],
  waived = false,
) {
  return checkDescription({
    description,
    changedPaths,
    knownIds,
    waived,
  });
}

test("passes an empty description for a docs-only change", () => {
  expect(check("", ["docs/spec/README.md"])).toEqual([]);
});

test("requires an evidence section for an app change", () => {
  expect(check("Fix stuff")).toEqual(missingSection);
});

test("passes a complete evidence section for an app change", () => {
  expect(check(complete)).toEqual([]);
});

test("accepts multiple checks and an unverified line for one requirement", () => {
  const description = [
    complete,
    "- Check: REQ: saved-position | Reader navigation tests passed.",
    "- Unverified: REQ: saved-position | Android emulator failed to boot.",
  ].join("\n");
  expect(check(description)).toEqual([]);
});

test("rejects an unknown ID", () => {
  const body = complete.replaceAll(saved, unknown);
  expect(check(body)).toEqual([
    "Unknown REQ: unknown-position. Use an ID from docs/spec/features/ or add a Spec gap: line for this ID.",
  ]);
});

test("passes a listed unknown ID with a concrete spec gap", () => {
  const gap =
    "Spec gap: missing | REQ: unknown-position | Reader fixtures cover position restoration.";
  const body = complete.replaceAll(saved, unknown);
  expect(check(`${body}\n${gap}`)).toEqual([]);
});

test("rejects an exception and lists up to three app paths", () => {
  const paths = [
    "README.md",
    appPath,
    "host/read.ts",
    "sdk/plugin.ts",
    "plugins/source/index.ts",
  ];
  const description = `${complete}\nException: Adjust a string.`;
  expect(check(description, paths)).toEqual([
    `App behavior files changed ("${appPath}", "host/read.ts", "sdk/plugin.ts"). Replace Exception: with filled evidence lines.`,
  ]);
});

test("passes a waived app change with an empty description", () => {
  expect(check("", [appPath], true)).toEqual([]);
});

test("rejects all blank fields in our pull request template", () => {
  expect(check(template)).toEqual(unfilledFields);
});

test("passes with our template's example filled in", () => {
  const exampleBlock = /\bExample\r?\n([\s\S]*?)\r?\n-->/;
  const example = exampleBlock.exec(template)?.[1] ?? "";
  const blanks = /^- REQ:\r?\n(?:- [^\r\n]+\r?\n)+/m;
  const filled = template.replace(blanks, `${example}\n`);
  expect(check(filled)).toEqual([]);
});

test("passes when GitHub sends CRLF line endings", () => {
  expect(check(complete.replaceAll("\n", "\r\n"))).toEqual([]);
});

test("requires an evidence line for each listed requirement", () => {
  const description = complete.replace(/\n- Check:.*$/, "");
  expect(check(description)).toEqual([
    "Add a Check: REQ: saved-position | actual result or Unverified: REQ: saved-position | specific reason line.",
  ]);
});

test("accepts a specific reason on an Unverified line", () => {
  const description = complete.replace(
    /- Check:.*$/,
    "- Unverified: REQ: saved-position | Android emulator failed to boot.",
  );
  expect(check(description)).toEqual([]);
});

test("ignores sections in fences and comments", () => {
  const hidden = [
    "```markdown",
    "<!--",
    complete,
    "```",
    "~~~~",
    complete,
    "~~~",
    "~~~~",
    `<!--\n${complete}\n-->`,
  ];
  expect(check(hidden.join("\n"))).toEqual(missingSection);
  expect(check(`${hidden.join("\n")}\n${complete}`)).toEqual([]);
});

test("rejects duplicate visible sections", () => {
  expect(check(`${complete}\n\n${complete}`)).toEqual([
    "Keep exactly one visible ## Requirements and evidence section.",
  ]);
});

test("does not treat a similarly named directory as host", () => {
  expect(check("", ["hosting/x"])).toEqual([]);
});

test("CLI reads spec headings and previous names from GitHub pages", () => {
  const pages = [
    [{ filename: "README.md" }],
    [{ filename: "docs/strings.xml", previous_filename: appPath }],
  ];
  const stdin = Buffer.from(JSON.stringify(pages));
  const args = [process.execPath, "tools/description.ts"];
  const valid = Bun.spawnSync(args, {
    stdin,
    env: { DESCRIPTION: complete },
  });
  expect(valid.exitCode).toBe(0);
  expect(valid.stderr.toString()).toBe("");

  const empty = Bun.spawnSync(args, { stdin, env: {} });
  expect(empty.exitCode).toBe(1);
  expect(empty.stderr.toString()).toBe(
    "Add one visible ## Requirements and evidence section.\n" +
      "Find spec IDs in docs/spec/features/. A maintainer can waive this check with description::waived.\n",
  );
});
