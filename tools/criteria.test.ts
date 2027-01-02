import { expect, test } from "bun:test";
import { readFileSync, statSync } from "node:fs";
import { resolve } from "node:path";

test("feature criteria have evidence and valid references", () => {
  const root = resolve(import.meta.dir, "..");
  const features = new Bun.Glob("docs/spec/features/*/README.md");
  const specs = [...features.scanSync(root)].sort();
  const classes = kotlinClasses(root);
  const problems: Array<string> = [];
  const ids = new Set<string>();
  if (specs.length === 0) {
    problems.push("No feature specs found");
  }
  for (const path of specs) {
    const md = readFileSync(resolve(root, path), "utf8");
    const criteria = withoutFences(md)
      .split(/^(?= {0,3}#{1,6}(?:[ \t]|AC\b))/im)
      .filter((part) => /^ {0,3}#{1,6}[ \t]*AC\b/i.test(part));
    if (criteria.length === 0) {
      problems.push(`${path}: no criteria found`);
    }
    for (const criterion of criteria) {
      const [head = ""] = criterion.split("\n", 1);
      const slug = /^### AC: ([a-z\d]+(?:-[a-z\d]+)*)$/;
      const id = slug.exec(head)?.[1];
      if (id === undefined) {
        problems.push(`${path}: malformed criterion heading ${head}`);
      } else if (ids.has(id)) {
        problems.push(`${path}: duplicate criterion ID ${id}`);
      } else {
        ids.add(id);
      }
      const found = evidenceProblems(criterion, classes, root);
      for (const problem of found) {
        problems.push(`${path} ${head}: ${problem}`);
      }
    }
  }
  expect(problems).toEqual([]);
});

function kotlinClasses(root: string): Map<string, number> {
  const classes = new Map<string, number>();
  const kotlin = new Bun.Glob(
    "android/app/src/{test*,androidTest*,screenshotTest*}/**/*.kt",
  );
  for (const path of kotlin.scanSync(root)) {
    const kt = readFileSync(resolve(root, path), "utf8");
    const declarations = kt.split(/^(?=(?:\w+ +)*class )/m);
    const names = new Set<string>();
    for (const decl of declarations) {
      const name = /^(?:\w+ +)*class +(\w+)\b/.exec(decl)?.[1];
      const [body = ""] = decl.split(/^}/m, 1);
      const marked = /^[ \t]+@(?:Test|PreviewTest)\b/m.test(body);
      if (name !== undefined && marked) {
        names.add(name);
      }
    }
    for (const name of names) {
      classes.set(name, (classes.get(name) ?? 0) + 1);
    }
  }
  return classes;
}

function withoutFences(md: string): string {
  let fence: string | undefined;
  return md
    .split(/\r?\n/)
    .map((line) => {
      const match = /^ {0,3}(`{3,}|~{3,})(.*)$/.exec(line);
      const [, mark, rest] = match ?? [];
      if (fence === undefined) {
        fence = mark;
        return mark === undefined ? line : "";
      }
      if (mark?.startsWith(fence) === true && rest?.trim() === "") {
        fence = undefined;
      }
      return "";
    })
    .join("\n");
}

function evidenceProblems(
  criterion: string,
  classes: ReadonlyMap<string, number>,
  root: string,
): Array<string> {
  const entries = [
    ...criterion.matchAll(
      /^(Tests|Manual):([^\n]*)((?:\n(?![ \t]*$|Tests:|Manual:).+)*)/gm,
    ),
  ];
  if (entries.length === 0) {
    return ["missing Tests or Manual entry"];
  }
  const problems: Array<string> = [];
  for (const [, kind = "", text = "", rest = ""] of entries) {
    if (text.trim() === "") {
      problems.push(`blank ${kind} entry`);
      continue;
    }
    const entry = `${text}${rest}`.trim();
    const found =
      kind === "Manual"
        ? [manualProblem(entry)]
        : entry
            .split(",")
            .map((ref) => referenceProblem(ref.trim(), classes, root));
    for (const problem of found) {
      if (problem !== undefined) {
        problems.push(problem);
      }
    }
  }
  return problems;
}

function manualProblem(entry: string): string | undefined {
  const stub = /^(TODO|TBD|TBA|FIXME|See\s+above)\b/i.exec(entry)?.[0];
  if (stub !== undefined) {
    return `Manual entry starts with a placeholder: ${stub}`;
  }
  const words = entry.match(/\p{L}[\p{L}\p{N}'’-]*/gu) ?? [];
  return words.length < 3
    ? "Manual entry needs at least three words"
    : undefined;
}

function referenceProblem(
  ref: string,
  classes: ReadonlyMap<string, number>,
  root: string,
): string | undefined {
  const name = /^`([^`\s]+)`$/.exec(ref)?.[1];
  if (name === undefined) {
    return `invalid test reference ${JSON.stringify(ref)}`;
  }
  if (!/[/.]/.test(name)) {
    const count = classes.get(name) ?? 0;
    if (count !== 1) {
      return `${name} matches ${count} Kotlin test files (expected 1)`;
    }
    return undefined;
  }
  return pathProblem(name, root);
}

function pathProblem(name: string, root: string): string | undefined {
  const parts = name.split("/");
  const valid = parts.every((p) => !["", ".", ".."].includes(p));
  if (!valid || /[:\\]/.test(name)) {
    return `invalid test path ${name}`;
  }
  const walk =
    /^android\/walks\/[^/]+\.yaml$/.test(name) &&
    name.toLowerCase() !== "android/walks/config.yaml";
  if (!walk && !name.endsWith(".test.ts")) {
    return `unsupported test path ${name}`;
  }
  const file = statSync(resolve(root, name), { throwIfNoEntry: false });
  if (file?.isFile() !== true) {
    return `missing test file ${name}`;
  }
  return undefined;
}
