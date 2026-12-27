import { err, ok, Result } from "neverthrow";
import type { z } from "zod";
import { PluginError } from "./errors.ts";

/**
 * Decode JSON and check its fields against a schema.
 *
 * Syntax errors omit source text.
 *
 * @param call - Name this operation in error messages.
 * @param schema - Check decoded data against this schema.
 * @param text - Supply JSON text to decode.
 * @returns Returns validated data, a syntax error, or a plugin error.
 */
export function readJson<T>(
  call: string,
  schema: z.ZodType<T>,
  text: string,
): Result<T, SyntaxError | PluginError> {
  return Result.fromThrowable(
    JSON.parse,
    () => new SyntaxError(`${call}: invalid JSON`),
  )(text).andThen((val) => validate(call, schema, val));
}

/**
 * Report only which field first fails validation.
 *
 * @param call - Name this operation in error messages.
 * @param schema - Check data against this schema.
 * @param value - Supply data to check.
 * @returns Returns validated data or a plugin error with a field path.
 */
export function validate<T>(
  call: string,
  schema: z.ZodType<T>,
  value: unknown,
): Result<T, PluginError> {
  const res = schema.safeParse(value);
  if (res.success) {
    return ok(res.data);
  }
  const issue = res.error.issues[0];
  const path = issue === undefined ? [] : firstPath(issue);
  const field =
    path.length === 0 ? "value" : path.map(String).join(".");
  return err(new PluginError("broken", `${call}: invalid ${field}`));
}

function firstPath(issue: z.core.$ZodIssue): Array<PropertyKey> {
  if (issue.code === "invalid_union") {
    for (const child of issue.errors.flat()) {
      const path = firstPath(child);
      if (path.length > 0) {
        return [...issue.path, ...path];
      }
    }
  }
  return issue.path;
}
