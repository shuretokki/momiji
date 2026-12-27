import { expect, test } from "bun:test";
import { parseWalkFailures } from "./walk.ts";

test("reads Sonnet ANRs and crashes in log order", () => {
  const log = [
    "--------- beginning of events",
    "I/am_anr  : [0,1824,io.github.shuretokki.sonnet.speed,0," +
      "Input dispatching timed out (reader, 5000 ms)]",
    "I/am_crash: [0,1830,io.github.shuretokki.sonnet.debug:worker,0," +
      "java.lang.IllegalStateException,Bad chapter, 1,Reader.kt,42,0]",
  ].join("\r\n");
  expect(parseWalkFailures(log)).toEqual([
    {
      tag: "am_anr",
      app: "io.github.shuretokki.sonnet.speed",
      reason: "Input dispatching timed out (reader, 5000 ms)",
    },
    {
      tag: "am_crash",
      app: "io.github.shuretokki.sonnet.debug:worker",
      reason: "java.lang.IllegalStateException,Bad chapter, 1",
    },
  ]);
});

test("reads crash events without a recoverable flag", () => {
  const log =
    "I/am_crash: [0,1830,io.github.shuretokki.sonnet,0," +
    "java.lang.Error,,Reader.kt,42]";
  expect(parseWalkFailures(log)).toEqual([
    {
      tag: "am_crash",
      app: "io.github.shuretokki.sonnet",
      reason: "java.lang.Error,",
    },
  ]);
});

test("detects a crash with a log message across several lines", () => {
  const log = [
    "I/am_crash: [0,1830,io.github.shuretokki.sonnet,0," +
      "java.lang.Error,Bad chapter",
    "I/am_crash: Missing title,Reader.kt,42,0]",
  ].join("\n");
  expect(parseWalkFailures(log)).toEqual([
    {
      tag: "am_crash",
      app: "io.github.shuretokki.sonnet",
      reason: "java.lang.Error,Bad chapter",
    },
  ]);
});

test("ignores other apps, tags, and incomplete events", () => {
  const log = [
    "I/am_anr  : [0,1824,com.example.other,0,Sonnet was open]",
    "I/am_crash: [0,1830,com.example.other,0," +
      "java.lang.Error,io.github.shuretokki.sonnet,Reader.kt,42,0]",
    "I/am_kill : [0,1824,io.github.shuretokki.sonnet,0,Force stop]",
    "I/am_anr  : [0,1824,io.github.shuretokki.sonnet,0]",
    "E/AndroidRuntime: I/am_anr: [0,1,io.github.shuretokki.sonnet,0,x]",
  ].join("\n");
  expect(parseWalkFailures(log)).toEqual([]);
});
