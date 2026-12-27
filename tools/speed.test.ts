import { expect, test } from "bun:test";
import { parseSpeedReport } from "./speed.ts";

test("reports startup p95 and counts missed frame deadlines", () => {
  const over = {
    P50: -1,
    P95: 8,
    runs: [
      [-1, 0],
      [4, 8],
    ],
  };
  const cpu = { ...over, P50: 3 };
  const rows = parseSpeedReport({
    benchmarks: [
      {
        name: "coldStart",
        metrics: {
          timeToInitialDisplayMs: { median: 200, runs: [300, 100] },
        },
        sampledMetrics: {},
      },
      {
        name: "scrollHome",
        metrics: {},
        sampledMetrics: {
          frameOverrunMs: over,
          frameDurationCpuMs: cpu,
        },
      },
      {
        name: "scrollComic",
        metrics: {},
        sampledMetrics: { frameDurationCpuMs: cpu },
      },
    ],
  });
  expect(rows.map((row) => Object.values(row))).toEqual([
    ["coldStart", "Initial display", 200, 290, "—"],
    ["scrollHome", "Frame overrun", -1, 8, 2],
    ["scrollComic", "Frame CPU duration", 3, 8, "—"],
  ]);
});

test("rejects a journey with missing timing data", () => {
  const run = { name: "scrollHome", metrics: {}, sampledMetrics: {} };
  expect(() => parseSpeedReport({ benchmarks: [run] })).toThrow(
    "Missing timing data for scrollHome",
  );
});
