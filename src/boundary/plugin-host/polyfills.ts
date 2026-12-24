import "core-js/actual/atob";
import "core-js/actual/btoa";
import "core-js/actual/structured-clone";
import "core-js/actual/url";
import "core-js/actual/url-search-params";
import { startTimer, stopTimer } from "./channel.ts";

const silent = () => undefined;

Object.assign(globalThis, {
  clearTimeout: stopTimer,
  console: {
    debug: silent,
    error: silent,
    info: silent,
    log: silent,
    warn: silent,
  },
  setTimeout: startTimer,
});
