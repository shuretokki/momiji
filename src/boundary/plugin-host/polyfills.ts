import "core-js/actual/atob";
import "core-js/actual/btoa";
import "core-js/actual/structured-clone";
import "core-js/actual/url";
import "core-js/actual/url-search-params";
import textCodec from "fast-text-encoding";
import { startTimer, stopTimer } from "./channel.ts";
import { PluginForm, PluginHeaders } from "./web-types.ts";

const silent = () => undefined;

Object.assign(globalThis, textCodec, {
  FormData: PluginForm,
  Headers: PluginHeaders,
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
