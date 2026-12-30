import {
  afterEach,
  beforeEach,
  expect,
  mock,
  spyOn,
  test,
} from "bun:test";
import { runWalk } from "./walk.ts";

const crash =
  "I/am_crash: [0,1830,io.github.shuretokki.momiji.speed,0," +
  "java.lang.IllegalStateException,Bad chapter,Reader.kt,42,0]";

const { spawnSync } = Bun;

function fakeDevice(maestroExit: number, log: string) {
  // Reflect.set, because no fake fits every overload of spawnSync.
  Reflect.set(Bun, "spawnSync", (cmd: Array<string>) => {
    const exitCode = cmd.includes("maestro") ? maestroExit : 0;
    const out = cmd.includes("date")
      ? "1700000000.000000000"
      : cmd.includes("logcat")
        ? log
        : "";
    return {
      success: exitCode === 0,
      exitCode,
      stdout: Buffer.from(out),
    };
  });
  return spyOn(process.stdout, "write").mockImplementation(() => true);
}

beforeEach(() => {
  process.exitCode = 0;
});

afterEach(() => {
  Reflect.set(Bun, "spawnSync", spawnSync);
  mock.restore();
  process.exitCode = 0;
});

test("passes a walk without crashes", () => {
  fakeDevice(0, "");
  runWalk("flow.yaml", "emulator-5554");
  expect(process.exitCode).toBe(0);
});

test("fails a passing walk when Momiji crashed", () => {
  const write = fakeDevice(0, crash);
  runWalk("flow.yaml", "emulator-5554");
  expect(process.exitCode).toBe(1);
  expect(write).toHaveBeenCalledWith(
    "am_crash io.github.shuretokki.momiji.speed: " +
      "java.lang.IllegalStateException,Bad chapter\n",
  );
});

test("keeps Maestro's exit code when a flow fails", () => {
  fakeDevice(3, "");
  runWalk("flow.yaml", "emulator-5554");
  expect(process.exitCode).toBe(3);
});
