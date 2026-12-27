import { mkdtemp, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { z } from "zod";

const node = z.object({ text: z.string() });
const matches = z.array(
  z.object({
    text: z.string(),
    file: z.string(),
    range: z.object({ start: z.object({ line: z.number() }) }),
    metaVariables: z.object({
      single: z.object({ DOC: node, NAME: node }),
    }),
  }),
);

type Match = z.infer<typeof matches>[number];

/**
 * Find functions whose code changed below an unchanged doc comment.
 *
 * Moved functions and changes in white space do not count.
 *
 * @param before - Documented functions of an older revision.
 * @param after - Documented functions of current files.
 * @returns File, line and name of each function. Empty when no comment
 *   needs a second look.
 */
export function findStale(before: Array<Match>, after: Array<Match>) {
  const old = before.map((match) => readFunction(match));
  return after.flatMap((match) => {
    const { id, code, place } = readFunction(match);
    const twins = old.filter((twin) => twin.id === id);
    const changed = twins.every((twin) => twin.code !== code);
    return twins.length > 0 && changed ? [place] : [];
  });
}

function readFunction({ text, file, range, metaVariables }: Match) {
  const { DOC, NAME } = metaVariables.single;
  const path = file.replaceAll("\\", "/");
  return {
    id: `${NAME.text} ${flatten(DOC.text)}`,
    code: flatten(text),
    place: `${path}:${range.start.line + 1} ${NAME.text}`,
  };
}

function flatten(text: string) {
  return text.replaceAll(/\s+/g, " ");
}

function run(args: Array<string>) {
  const cmd = Bun.spawnSync(args, { stderr: "inherit" });
  if (!cmd.success) {
    throw new Error(`${args.slice(0, 4).join(" ")} failed.`);
  }
  return cmd.stdout.toString();
}

const documented = String.raw`
id: documented
language: kotlin
severity: hint
rule:
  kind: function_declaration
  all:
    - follows:
        kind: multiline_comment
        regex: ^/\*\*
        pattern: $DOC
    - has: { kind: simple_identifier, pattern: $NAME }
`;

function scan(dir: string) {
  const cli = ["bunx", "--no-install", "ast-grep", "scan"];
  const flags = ["--inline-rules", documented, "--json=compact"];
  return matches.parse(JSON.parse(run([...cli, ...flags, dir])));
}

async function showStale() {
  const root = "android/app/src/main/kotlin";
  const base = run(["git", "merge-base", "origin/main", "HEAD"]).trim();
  const diff = ["git", "diff", "--name-only", "--diff-filter=a"];
  const files = run([...diff, "--no-renames", base, "--", root])
    .split("\n")
    .filter(Boolean);
  const dir = await mkdtemp(join(tmpdir(), "sonnet-stale-"));
  try {
    await Promise.all(
      files.map((file) => {
        const text = run(["git", "show", `${base}:${file}`]);
        return Bun.write(join(dir, file), text);
      }),
    );
    const places = findStale(scan(dir), scan(root));
    const title =
      places.length === 0
        ? "No doc comment needs a second look."
        : "Code changed below these doc comments. Check each one:";
    process.stdout.write(`${[title, ...places].join("\n")}\n`);
  } finally {
    await rm(dir, { recursive: true });
  }
}

if (import.meta.main) {
  await showStale();
}
