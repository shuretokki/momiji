import { err, ok } from "neverthrow";
import type { Result } from "neverthrow";
import type { z } from "zod";
import { NovelSchema } from "#src/generated/novel.ts";
import type { Novel } from "#src/generated/novel.ts";

/**
 * Validate a novel that comes from a source, a file or sync.
 *
 * @param input - Untrusted JSON value.
 * @returns The novel, or each field that does not match the shared schema.
 */
export function parseNovel(input: unknown): Result<Novel, z.ZodError> {
  const parsed = NovelSchema.safeParse(input);
  return parsed.success ? ok(parsed.data) : err(parsed.error);
}
