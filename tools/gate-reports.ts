import { join } from "node:path";
import { Parser } from "htmlparser2";

/** One test case of a JUnit report. */
export type Case = {
  id: string;
  name: string;
  failed: boolean;
  skipped: boolean;
};

/** A test file that must show up in reports, under any of its ids. */
export type Expected = { label: string; ids: Array<string> };

/** What one JUnit report says about itself and its cases. */
export type Report = {
  cases: Array<Case>;
  declared: number;
  broken: number;
  complete: boolean;
  writtenAt: number | undefined;
};

function readTime(text: string | undefined) {
  if (text === undefined) {
    return undefined;
  }
  // gradle writes UTC, with or without a zone.
  const zoned = /(?:Z|[+-]\d\d:\d\d)$/u.test(text) ? text : `${text}Z`;
  const time = Date.parse(zoned);
  return Number.isNaN(time) ? undefined : time;
}

function readRoot(report: Report, attributes: Record<string, string>) {
  report.declared = Number(attributes["tests"] ?? -1);
  report.broken =
    Number(attributes["failures"] ?? 0) +
    Number(attributes["errors"] ?? 0);
  report.writtenAt = readTime(attributes["timestamp"]);
}

function readCase(attributes: Record<string, string>) {
  const { name = "", file, classname = "" } = attributes;
  const [outer = ""] = classname.split("$");
  return {
    id: file?.replaceAll("\\", "/") ?? outer,
    name,
    failed: false,
    skipped: false,
  };
}

/**
 * Read one JUnit report as Bun or Gradle writes it.
 *
 * @param xml - Report text, which may be empty or cut short.
 * @returns Cases and totals. A broken file comes back as incomplete.
 */
export function readReport(xml: string) {
  const report: Report = {
    cases: [],
    declared: -1,
    broken: 0,
    complete: false,
    writtenAt: undefined,
  };
  let root: string | undefined;
  let current: Case | undefined;
  const parser = new Parser(
    {
      onopentag(tag, attributes) {
        if (root === undefined) {
          root = tag;
          readRoot(report, attributes);
        }
        if (tag === "testcase") {
          current = readCase(attributes);
          report.cases.push(current);
        } else if (
          current !== undefined &&
          (tag === "failure" || tag === "error")
        ) {
          current.failed = true;
        } else if (current !== undefined && tag === "skipped") {
          current.skipped = true;
        }
      },
      onclosetag(tag) {
        if (tag === "testcase") {
          current = undefined;
        }
      },
    },
    { xmlMode: true },
  );
  parser.end(xml);
  report.complete =
    (root === "testsuite" || root === "testsuites") &&
    xml.trimEnd().endsWith(`</${root}>`);
  return report;
}

/**
 * List every TypeScript test file, whether or not a recipe runs it.
 *
 * @param root - Project folder.
 * @returns Files under test and tools, as reports name them.
 */
export async function findBunTests(root: string) {
  const glob = new Bun.Glob("{test,tools}/**/*.test.ts");
  const files = await Array.fromAsync(glob.scan({ cwd: root }));
  return files.sort().map((file) => {
    const path = file.replaceAll("\\", "/");
    return { label: path, ids: [path] };
  });
}

/**
 * List every Kotlin file that holds local unit tests.
 *
 * Device tests are left out, because no job here runs them.
 *
 * @param root - Project folder.
 * @returns Files with a test, each with names of its classes.
 */
export async function findKotlinTests(root: string) {
  const glob = new Bun.Glob("android/app/src/{test,testDebug}/**/*.kt");
  const files = await Array.fromAsync(glob.scan({ cwd: root }));
  const expected: Array<Expected> = [];
  for (const file of files.sort()) {
    const text = await Bun.file(join(root, file)).text();
    if (!/@Test\b/u.test(text)) {
      continue;
    }
    const [, pack = ""] = /^package\s+([\w.]+)/mu.exec(text) ?? [];
    const classes = text.matchAll(/^(?:\w+ )*class (\w+)/gmu);
    expected.push({
      label: file.replaceAll("\\", "/"),
      ids: Array.from(classes, ([, name = ""]) => `${pack}.${name}`),
    });
  }
  return expected;
}
