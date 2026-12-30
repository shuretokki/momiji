import { afterEach, beforeEach, expect, test } from "bun:test";
import { mkdtemp, readdir, rm, utimes } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { z } from "zod";
import { checkSuite, judgeRun, startSuite } from "./gate.ts";

const run = { sha: "abc", run: "7" };
const first = "tools/first.test.ts";
const second = "test/unit/second.test.ts";
const kotlin = "android/app/src/test/kotlin/KeepPlaceTest.kt";
const gradle = "android/app/build/test-results/testDebugUnitTest";

let root = "";

beforeEach(async () => {
  root = await mkdtemp(join(tmpdir(), "momiji-gate-"));
  await put(first, "");
  await put(second, "");
});

afterEach(async () => {
  await rm(root, { recursive: true });
});

function put(path: string, text: string) {
  return Bun.write(join(root, path), text);
}

function testcase(file: string, child = "") {
  return `<testcase name="works" file="${file}">${child}</testcase>`;
}

function bunReport(cases: Array<string>) {
  return `<testsuites tests="${cases.length}">${cases.join("")}</testsuites>`;
}

const green = bunReport([testcase(first), testcase(second)]);

async function checkBun(xml?: string) {
  await startSuite(root, "bun", run);
  if (xml !== undefined) {
    await put("reports/bun/junit.xml", xml);
  }
  const { problems } = await checkSuite(root, "bun", run);
  return problems;
}

test("passes a complete report of every test file", async () => {
  expect(await checkBun(green)).toEqual([]);
  const copy = join(root, "reports/gate/bun/bun/junit.xml");
  expect(await Bun.file(copy).text()).toBe(green);
});

test("clears old reports and leaves a folder for new ones", async () => {
  await put("reports/bun/junit.xml", green);
  await startSuite(root, "bun", run);
  expect(await readdir(join(root, "reports/bun"))).toEqual([]);
});

test.each([
  ["a missing report", undefined, "no report found"],
  [
    "an empty report",
    "",
    "junit.xml: report is malformed or cut short",
  ],
  [
    "a report cut short",
    green.slice(0, -5),
    "junit.xml: report is malformed or cut short",
  ],
  ["a report without tests", bunReport([]), "no test ran"],
  [
    "a suite left out",
    bunReport([testcase(first)]),
    `no test ran from ${second}`,
  ],
  [
    "a skipped test",
    bunReport([testcase(first), testcase(second, "<skipped />")]),
    "junit.xml: unexpected skip: works",
  ],
  [
    "a run where everything was skipped",
    bunReport([testcase(first, "<skipped />")]),
    "no test ran",
  ],
  [
    "a failed test",
    bunReport([testcase(first), testcase(second, "<failure />")]),
    "junit.xml: tests failed",
  ],
])("rejects %s", async (_, xml, problem) => {
  expect(await checkBun(xml)).toContain(problem);
});

test("rejects a report copied from an earlier run", async () => {
  await startSuite(root, "bun", run);
  await put("reports/bun/junit.xml", green);
  const old = new Date(Date.now() - 3_600_000);
  await utimes(join(root, "reports/bun/junit.xml"), old, old);
  const { problems } = await checkSuite(root, "bun", run);
  expect(problems).toEqual([
    "junit.xml: report is older than this run",
  ]);
});

test("rejects reports of tests that another run started", async () => {
  await startSuite(root, "bun", { ...run, run: "6" });
  await put("reports/bun/junit.xml", green);
  const { problems } = await checkSuite(root, "bun", run);
  expect(problems).toEqual(["tests did not start in this run"]);
});

test("reads Gradle reports and finds a test class that never ran", async () => {
  await put(kotlin, "package app\n\nclass KeepPlaceTest {\n@Test\n}\n");
  await put(
    "android/app/src/test/kotlin/StripTest.kt",
    "package app\n\ninternal class StripTest {\n@Test\n}\n",
  );
  await startSuite(root, "android", run);
  const now = new Date().toISOString().slice(0, -1);
  await put(
    `${gradle}/TEST-app.KeepPlaceTest.xml`,
    `<testsuite tests="1" failures="0" errors="0" timestamp="${now}">` +
      '<testcase name="keeps" classname="app.KeepPlaceTest"/></testsuite>',
  );
  const { problems, tests } = await checkSuite(root, "android", run);
  expect(tests).toBe(1);
  expect(problems).toEqual([
    "no test ran from android/app/src/test/kotlin/StripTest.kt",
  ]);
});

const passing = { ...run, tests: 2, problems: [] };
const success = { result: "success" };

function gate(event: string, skip: string) {
  return {
    ...run,
    event,
    needs: {
      typescript: success,
      android: { result: "success", outputs: { skip } },
    },
    verdicts: [
      { ...passing, suite: "bun" as const },
      { ...passing, suite: "android" as const },
    ],
  };
}

test("passes a run where every job and suite passed", () => {
  expect(judgeRun(gate("push", ""))).toEqual([]);
});

test("passes a pull request that only changes prose", () => {
  const prose = gate("pull_request", "true");
  prose.verdicts = [{ ...passing, suite: "bun" }];
  expect(judgeRun(prose)).toEqual([]);
});

test("needs Android evidence outside a pull request", () => {
  const push = gate("push", "true");
  push.verdicts = [{ ...passing, suite: "bun" }];
  expect(judgeRun(push)).toEqual([
    "android: expected one verdict, found 0",
  ]);
});

test.each(["failure", "cancelled", "skipped"])(
  "fails when a job ends as %s",
  (result) => {
    const bad = gate("push", "");
    bad.needs.typescript = { result };
    expect(judgeRun(bad)).toEqual([`job typescript: ${result}`]);
  },
);

test("rejects a verdict copied from another commit", () => {
  const stale = gate("push", "");
  stale.verdicts[0] = { ...passing, sha: "old", suite: "bun" };
  expect(judgeRun(stale)).toEqual([
    "bun: verdict comes from another run",
  ]);
});

test("rejects a run without any job result", () => {
  const empty = { ...gate("push", ""), needs: {} };
  expect(judgeRun(empty)).toEqual([
    "bun: its job is missing from this gate",
    "android: its job is missing from this gate",
  ]);
});

const workflow = z.object({
  jobs: z.record(
    z.string(),
    z.object({
      if: z.string().optional(),
      needs: z.array(z.string()).optional(),
    }),
  ),
});

test("lists every other job of checks as needed by its gate", async () => {
  const path = join(import.meta.dir, "../.github/workflows/checks.yml");
  const { jobs } = workflow.parse(
    Bun.YAML.parse(await Bun.file(path).text()),
  );
  const { gate: last, ...others } = jobs;
  expect(last?.needs?.sort()).toEqual(Object.keys(others).sort());
  expect(last?.if).toBe("always()");
});
