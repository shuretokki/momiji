import { join } from "node:path";
import { z } from "zod";

const startup = z.object({
  median: z.number(),
  runs: z.array(z.number()).nonempty(),
});
const frames = z.object({
  P50: z.number(),
  P95: z.number(),
  runs: z.array(z.array(z.number())),
});
const journey = z.object({
  name: z.string(),
  metrics: z.object({ timeToInitialDisplayMs: startup.optional() }),
  sampledMetrics: z.object({
    frameOverrunMs: frames.optional(),
    frameDurationCpuMs: frames.optional(),
  }),
});
const report = z.object({ benchmarks: z.array(journey).nonempty() });

/**
 * Convert Macrobenchmark results to a table.
 *
 * @param json - Parsed JSON from a Macrobenchmark results file.
 * @returns One row per journey with timings and missed deadlines.
 * @throws If a journey lacks timings or JSON has an invalid shape.
 */
export function parseSpeedReport(json: unknown) {
  const { benchmarks } = report.parse(json);
  return benchmarks.map(({ name, metrics, sampledMetrics }) => {
    const start = metrics.timeToInitialDisplayMs;
    const over = sampledMetrics.frameOverrunMs;
    const frame = over ?? sampledMetrics.frameDurationCpuMs;
    if (start !== undefined) {
      const runs = [...start.runs].sort((a, b) => a - b);
      const idx = (runs.length - 1) * 0.95;
      const lo = runs[Math.floor(idx)] ?? start.median;
      const hi = runs[Math.ceil(idx)] ?? start.median;
      return {
        Journey: name,
        Metric: "Initial display",
        "Median (ms)": start.median,
        "P95 (ms)": lo + (hi - lo) * (idx % 1),
        "Frames over deadline": "—",
      };
    }
    if (frame === undefined) {
      throw new Error(`Missing timing data for ${name}`);
    }
    return {
      Journey: name,
      Metric:
        over !== undefined ? "Frame overrun" : "Frame CPU duration",
      "Median (ms)": frame.P50,
      "P95 (ms)": frame.P95,
      "Frames over deadline":
        over !== undefined
          ? over.runs.flat().filter((ms) => ms > 0).length
          : "—",
    };
  });
}

function readAdbOutput(adb: string, args: Array<string>) {
  const cmd = Bun.spawnSync([adb, ...args], { stderr: "inherit" });
  if (!cmd.success) {
    throw new Error(`ADB ${args.join(" ")} failed.`);
  }
  return cmd.stdout.toString().trim();
}

function requireDeviceSerial(adb: string, dry: boolean) {
  const rows = readAdbOutput(adb, ["devices"])
    .split(/\r?\n/)
    .slice(1)
    .filter(Boolean);
  const [id, state] = rows[0]?.split(/\s+/) ?? [];
  if (rows.length !== 1 || id === undefined || state !== "device") {
    throw new Error("Connect exactly one authorized Android device.");
  }
  const args = ["-s", id, "shell", "getprop"];
  const qemu =
    id.startsWith("emulator-") ||
    readAdbOutput(adb, [...args, "ro.kernel.qemu"]) === "1" ||
    readAdbOutput(adb, [...args, "ro.boot.qemu"]) === "1";
  if (qemu && !dry) {
    throw new Error("Connect a real phone or run `just speed dry`.");
  }
  return id;
}

async function showReport() {
  const root = "android/speed/build/outputs";
  const dir = "connected_android_test_additional_output";
  const glob = new Bun.Glob(`${dir}/**/*-benchmarkData.json`);
  const paths = [...glob.scanSync({ cwd: root, absolute: true })];
  const [file] = paths;
  if (file === undefined || paths.length !== 1) {
    throw new Error(`Expected one benchmark JSON file under ${root}.`);
  }
  const json: unknown = await Bun.file(file).json();
  process.stdout.write(Bun.inspect.table(parseSpeedReport(json)));
}

async function runSpeed(dry: boolean) {
  const windows = process.platform === "win32";
  const cli = windows ? "adb.exe" : "adb";
  const sdk = Bun.env["ANDROID_HOME"] ?? Bun.env["ANDROID_SDK_ROOT"];
  const adb =
    sdk === undefined ? cli : join(sdk, "platform-tools", cli);
  const id = requireDeviceSerial(adb, dry);
  const gradle = windows
    ? ["cmd.exe", "/d", "/c", String.raw`.\gradlew.bat`]
    : ["./gradlew"];
  const arg = "-Pandroid.testInstrumentationRunnerArguments.";
  const flags = dry
    ? [
        `${arg}androidx.benchmark.dryRunMode.enable=true`,
        `${arg}androidx.benchmark.suppressErrors=EMULATOR,LOW-BATTERY`,
      ]
    : [];
  const run = Bun.spawnSync(
    [...gradle, ":speed:connectedSpeedAndroidTest", ...flags],
    {
      cwd: "android",
      env: { ...Bun.env, ANDROID_SERIAL: id },
      stdout: "inherit",
      stderr: "inherit",
    },
  );
  if (!run.success) {
    throw new Error("Speed journeys failed.");
  }
  if (dry) {
    process.stdout.write("Speed dry run passed.\n");
  } else {
    await showReport();
  }
}

if (import.meta.main) {
  try {
    await runSpeed(Bun.argv[2] === "dry");
  } catch (error) {
    const msg = error instanceof Error ? error.message : String(error);
    process.stderr.write(`${msg}\n`);
    process.exitCode = 1;
  }
}
