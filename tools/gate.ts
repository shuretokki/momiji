import { appendFile, mkdir, rm, stat } from "node:fs/promises";
import { join, relative } from "node:path";
import { z } from "zod";
import type { Expected, Report } from "./gate-reports.ts";
import {
  findBunTests,
  findKotlinTests,
  readReport,
} from "./gate-reports.ts";

// file times lag behind Date.now by a few milliseconds.
const fileClockSlackMs = 1000;
const reportClockSlackMs = 60_000;

const suites = {
  bun: {
    job: "typescript",
    reports: "reports/bun",
    find: findBunTests,
  },
  android: {
    job: "android",
    reports: "android/app/build/test-results/testDebugUnitTest",
    find: findKotlinTests,
  },
};

type Suite = keyof typeof suites;

const suiteName = z.enum(["bun", "android"]);
const runSchema = z.object({ sha: z.string(), run: z.string() });
const stampSchema = runSchema.extend({ startedAt: z.number() });
const verdictSchema = runSchema.extend({
  suite: suiteName,
  tests: z.number(),
  problems: z.array(z.string()),
});
const needsSchema = z.record(
  z.string(),
  z.object({
    result: z.string(),
    outputs: z.record(z.string(), z.string()).optional(),
  }),
);

type Run = z.infer<typeof runSchema>;
type Verdict = z.infer<typeof verdictSchema>;
type Needs = z.infer<typeof needsSchema>;

/** One workflow run, as our last job sees it. */
type Gate = Run & {
  event: string;
  needs: Needs;
  verdicts: Array<Verdict>;
};

function evidenceDir(root: string, suite: Suite) {
  return join(root, "reports/gate", suite);
}

/**
 * Delete old reports of one suite and record which run starts now.
 *
 * Call this before tests, or {@link checkSuite} rejects their reports.
 *
 * @param root - Project folder.
 * @param suite - Suite that is about to run.
 * @param run - Commit and workflow run that own its reports.
 */
export async function startSuite(root: string, suite: Suite, run: Run) {
  const evidence = evidenceDir(root, suite);
  // bun cannot write a report into a missing folder.
  for (const dir of [evidence, join(root, suites[suite].reports)]) {
    await rm(dir, { recursive: true, force: true });
    await mkdir(dir, { recursive: true });
  }
  const stamp = { ...run, startedAt: Date.now() };
  await Bun.write(join(evidence, "stamp.json"), JSON.stringify(stamp));
}

function isStale(report: Report, modified: number, since: number) {
  const written = report.writtenAt ?? modified;
  return (
    modified < since - fileClockSlackMs ||
    written < since - reportClockSlackMs
  );
}

function judgeReport(report: Report) {
  const problems = [];
  const found = report.cases.length;
  if (!report.complete || report.declared !== found) {
    problems.push("report is malformed or cut short");
  }
  if (report.broken > 0 || report.cases.some((test) => test.failed)) {
    problems.push("tests failed");
  }
  for (const test of report.cases.filter((one) => one.skipped)) {
    problems.push(`unexpected skip: ${test.name}`);
  }
  return problems;
}

async function readReports(root: string, suite: Suite, since: number) {
  const dir = join(root, suites[suite].reports);
  const copy = join(evidenceDir(root, suite), suite);
  const problems = [];
  const ran = [];
  const files = new Bun.Glob("**/*.xml").scan({ cwd: dir });
  // glob throws for a missing folder, which means that no report exists.
  const names = await Array.fromAsync(files).catch(
    (): Array<string> => [],
  );
  for (const name of names.sort()) {
    const file = Bun.file(join(dir, name));
    const report = readReport(await file.text());
    const found = judgeReport(report);
    if (isStale(report, (await stat(file.name ?? "")).mtimeMs, since)) {
      found.push("report is older than this run");
    }
    problems.push(...found.map((problem) => `${name}: ${problem}`));
    ran.push(...report.cases.filter((test) => !test.skipped));
    await Bun.write(join(copy, name), file);
  }
  if (names.length === 0) {
    problems.push("no report found");
  } else if (ran.length === 0) {
    problems.push("no test ran");
  }
  return { ran, problems };
}

function findMissing(
  expected: Array<Expected>,
  ran: Array<{ id: string }>,
) {
  const ids = new Set(ran.map((test) => test.id));
  return expected.flatMap((file) =>
    file.ids.some((id) => ids.has(id))
      ? []
      : [`no test ran from ${file.label}`],
  );
}

/**
 * Check reports of one suite and save a verdict beside copies of them.
 *
 * Reports must be complete, newer than {@link startSuite}, free of
 * failures and skips, and cover every test file in this project.
 *
 * @param root - Project folder.
 * @param suite - Suite whose tests just ran.
 * @param run - Commit and workflow run that claim these reports.
 * @returns Saved verdict. An empty list of problems means a pass.
 */
export async function checkSuite(root: string, suite: Suite, run: Run) {
  const evidence = evidenceDir(root, suite);
  const stamp = stampSchema.safeParse(
    await Bun.file(join(evidence, "stamp.json"))
      .json()
      .catch(() => null),
  );
  const since = stamp.data?.startedAt ?? Number.POSITIVE_INFINITY;
  const { ran, problems } = await readReports(root, suite, since);
  if (stamp.data?.sha !== run.sha || stamp.data.run !== run.run) {
    problems.push("tests did not start in this run");
  }
  const expected = await suites[suite].find(root);
  if (expected.length === 0) {
    problems.push("no test file found in this project");
  }
  problems.push(...findMissing(expected, ran));
  const verdict = { ...run, suite, tests: ran.length, problems };
  const path = join(evidence, `${suite}.json`);
  await Bun.write(path, JSON.stringify(verdict, null, 2));
  return verdict;
}

// only a pull request may leave Android out, after its diff showed prose only.
function isNeeded(suite: Suite, gate: Gate) {
  const skip = gate.needs["android"]?.outputs?.["skip"] === "true";
  return !(
    suite === "android" &&
    skip &&
    gate.event === "pull_request"
  );
}

function judgeVerdict(suite: Suite, gate: Gate) {
  const found = gate.verdicts.filter((one) => one.suite === suite);
  const [verdict] = found;
  if (verdict === undefined || found.length > 1) {
    return [`${suite}: expected one verdict, found ${found.length}`];
  }
  const problems = verdict.problems.map(
    (problem) => `${suite}: ${problem}`,
  );
  if (verdict.sha !== gate.sha || verdict.run !== gate.run) {
    problems.push(`${suite}: verdict comes from another run`);
  }
  if (verdict.tests < 1) {
    problems.push(`${suite}: no test ran`);
  }
  return problems;
}

/**
 * Decide whether a whole workflow run may pass.
 *
 * Every job must succeed, and every suite that applies needs a passing
 * verdict from this run.
 *
 * @param gate - Job results, saved verdicts and identity of this run.
 * @returns Reasons to fail. An empty array means a pass.
 */
export function judgeRun(gate: Gate) {
  const jobs = Object.entries(gate.needs);
  const problems = jobs
    .filter(([, job]) => job.result !== "success")
    .map(([name, job]) => `job ${name}: ${job.result}`);
  for (const suite of suiteName.options) {
    if (!(suites[suite].job in gate.needs)) {
      problems.push(`${suite}: its job is missing from this gate`);
    } else if (isNeeded(suite, gate)) {
      problems.push(...judgeVerdict(suite, gate));
    }
  }
  return problems;
}

function summarize(gate: Gate, problems: Array<string>) {
  const jobs = Object.entries(gate.needs).map(
    ([name, job]) => `| ${name} | ${job.result} |`,
  );
  const tests = suiteName.options.map((suite) => {
    const verdict = gate.verdicts.find((one) => one.suite === suite);
    const note = isNeeded(suite, gate) ? "missing" : "not needed";
    return `| ${suite} | ${verdict?.tests ?? note} |`;
  });
  return [
    `## Gate ${problems.length === 0 ? "passed" : "failed"}`,
    ...problems.map((problem) => `- ${problem}`),
    "",
    "| Job | Result |\n| --- | --- |",
    ...jobs,
    "",
    "| Suite | Tests run |\n| --- | --- |",
    ...tests,
    "",
  ].join("\n");
}

async function readVerdicts(dir: string) {
  const verdicts = [];
  for (const suite of suiteName.options) {
    const file = Bun.file(join(dir, `${suite}.json`));
    if (await file.exists()) {
      verdicts.push(verdictSchema.parse(await file.json()));
    }
  }
  return verdicts;
}

function currentRun() {
  return {
    sha: Bun.env["GITHUB_SHA"] ?? "local",
    run: Bun.env["GITHUB_RUN_ID"] ?? "local",
  };
}

async function runGate(dir: string) {
  const gate = {
    ...currentRun(),
    event: Bun.env["GITHUB_EVENT_NAME"] ?? "local",
    needs: needsSchema.parse(JSON.parse(Bun.env["NEEDS"] ?? "{}")),
    verdicts: await readVerdicts(dir),
  };
  const problems = judgeRun(gate);
  const text = summarize(gate, problems);
  process.stdout.write(text);
  const summary = Bun.env["GITHUB_STEP_SUMMARY"];
  if (summary !== undefined) {
    await appendFile(summary, text);
  }
  return problems;
}

async function runCommand(command: string, target: string) {
  if (command === "verdict") {
    return runGate(target);
  }
  const suite = suiteName.parse(target);
  if (command === "start") {
    await startSuite(".", suite, currentRun());
    return [];
  }
  if (command !== "check") {
    throw new Error("Use start, check or verdict.");
  }
  const { tests, problems } = await checkSuite(
    ".",
    suite,
    currentRun(),
  );
  const path = relative(".", evidenceDir(".", suite));
  process.stdout.write(
    `${[`${suite}: ${tests} tests, evidence in ${path}`, ...problems].join("\n")}\n`,
  );
  return problems;
}

if (import.meta.main) {
  const problems = await runCommand(
    Bun.argv[2] ?? "",
    Bun.argv[3] ?? "",
  );
  if (problems.length > 0) {
    process.exitCode = 1;
  }
}
