import { join } from "node:path";

const momijiPackagePrefix = "io.github.shuretokki.momiji";

/**
 * Find Momiji ANRs and crashes in a Logcat dump.
 *
 * @param log - Logcat text in tag format.
 * @returns Matching events in log order, or an empty array.
 */
export function parseWalkFailures(log: string) {
  const failures = [];
  const event = /^[A-Z]\/(am_anr|am_crash)\s*:\s*\[(.*)$/u;
  for (const line of log.split(/\r?\n/u)) {
    const [, tag, body] = event.exec(line) ?? [];
    if (tag === undefined || body === undefined) {
      continue;
    }
    const [, , app, , ...parts] = body.replace(/\]$/u, "").split(",");
    if (
      app === undefined ||
      !app.startsWith(momijiPackagePrefix) ||
      parts.length === 0
    ) {
      continue;
    }
    const text = parts.join(",");
    failures.push({
      tag,
      app,
      reason:
        tag === "am_anr"
          ? text
          : text.replace(/,[^,]*,-?\d+(?:,[01])?$/u, ""),
    });
  }
  return failures;
}

function readAdbOutput(
  adb: string,
  device: string,
  args: Array<string>,
) {
  const cmd = Bun.spawnSync([adb, "-s", device, ...args], {
    stderr: "inherit",
  });
  if (!cmd.success) {
    throw new Error(`ADB ${args.join(" ")} failed on ${device}.`);
  }
  return cmd.stdout.toString().trim();
}

function installBuilds(device: string) {
  const cmd =
    process.platform === "win32"
      ? ["cmd.exe", "/d", "/c", String.raw`.\gradlew.bat`]
      : ["./gradlew"];
  const res = Bun.spawnSync(
    [...cmd, "--quiet", ":app:installDebug", ":app:installSpeed"],
    {
      cwd: "android",
      env: { ...Bun.env, ANDROID_SERIAL: device },
      stdout: "inherit",
      stderr: "inherit",
    },
  );
  if (!res.success) {
    throw new Error(`Could not install Momiji builds on ${device}.`);
  }
}

function runWalk(flow: string, device: string) {
  installBuilds(device);
  const win = process.platform === "win32";
  const cli = win ? "adb.exe" : "adb";
  const sdk = Bun.env["ANDROID_HOME"] ?? Bun.env["ANDROID_SDK_ROOT"];
  const adb =
    sdk === undefined ? cli : join(sdk, "platform-tools", cli);
  acknowledgeFullscreenTutorial(adb, device);
  const time = readAdbOutput(adb, device, ["shell", "date", "+%s.%N"]);
  if (!/^\d+\.\d{9}$/u.test(time)) {
    throw new Error(`Could not read device time from ${device}.`);
  }
  const cmd = ["maestro", "--device", device, "test", flow];
  const run = Bun.spawnSync(
    win ? ["cmd.exe", "/d", "/c", ...cmd] : cmd,
    {
      stdout: "inherit",
      stderr: "inherit",
    },
  );
  if (!run.success) {
    process.exitCode = Math.max(1, run.exitCode);
  }

  const log = readAdbOutput(adb, device, [
    "logcat",
    "-b",
    "events,crash",
    "-d",
    "-T",
    time,
    "-v",
    "tag",
    "-s",
    "am_anr:I",
    "am_crash:I",
  ]);
  const rows = parseWalkFailures(log);
  for (const { tag, app, reason: msg } of rows) {
    process.stdout.write(`${tag} ${app}: ${msg}\n`);
  }
  if (run.success && rows.length > 0) {
    process.exitCode = 1;
  }
}

function acknowledgeFullscreenTutorial(adb: string, device: string) {
  const qemu = readAdbOutput(adb, device, [
    "shell",
    "getprop",
    "ro.boot.qemu",
  ]);
  // keep this system setting intact on personal devices
  if (qemu === "1") {
    readAdbOutput(adb, device, [
      "shell",
      "settings",
      "put",
      "secure",
      "immersive_mode_confirmations",
      "confirmed",
    ]);
  }
}

if (import.meta.main) {
  try {
    runWalk(
      Bun.argv[2] ?? "android/walks",
      Bun.argv[3] ?? "emulator-5554",
    );
  } catch (error) {
    const msg = error instanceof Error ? error.message : String(error);
    process.stderr.write(`${msg}\n`);
    process.exitCode = 1;
  }
}
