const config = new URL("../.config/behavior.json", import.meta.url);
const prefixes: unknown = await Bun.file(config).json();
if (
  !Array.isArray(prefixes) ||
  !prefixes.every((p: unknown) => typeof p === "string")
) {
  throw new Error("Expected path prefixes in .config/behavior.json.");
}
const behaviorPrefixes: ReadonlyArray<string> = prefixes;
const sectionHeading = "## Requirements and evidence";
const evidenceHeading =
  /^ {0,3}##[ \t]+Requirements and evidence(?:[ \t]+#+)?$/;
const slug = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
const specHeading =
  /^ {0,3}(?:#### (REQ)|### (AC)): ([a-z0-9]+(?:-[a-z0-9]+)*)(?:[ \t]+#+)?$/;
const gapKinds = new Set(["missing", "new", "stale"]);
const placeholder =
  /\b(?:todo|tbd|placeholder|fill in|replace (?:me|this)|your .* here)\b|^(?:describe|explain|list|insert|provide|enter)\s+(?:what|why|how|the|a|your|here)\b|\b(?:reason|details|evidence|result|description|text) (?:goes? )?here\b|^(?:<|\[|\(|\.{3})|\b(?:n\/a|none|pending|deferred)\s*[.!]?$/i;
const noteFields = ["Change", "Preserve", "Reuse/Gallery"] as const;

type Fields = Map<string, Array<string>>;
interface DescriptionCheck {
  description: string;
  changedPaths: ReadonlyArray<string>;
  knownIds: ReadonlySet<string>;
  waived: boolean;
}

/**
 * Find missing or invalid pull request evidence for changes to app paths.
 *
 * @param check - Pull request text, changed paths, typed spec IDs and waiver state.
 * @returns Instructions for each problem, or an empty array when this check passes.
 */
export function checkDescription({
  description,
  changedPaths,
  knownIds,
  waived,
}: DescriptionCheck): Array<string> {
  const paths = [...new Set(changedPaths)].filter((path) =>
    behaviorPrefixes.some((prefix) => path.startsWith(prefix)),
  );
  if (waived || paths.length === 0) {
    return [];
  }

  const lines = visibleLines(description);
  const sections = lines.flatMap((line, i) =>
    evidenceHeading.test(line) ? [i] : [],
  );
  if (sections.length === 0) {
    return [`Add one visible ${sectionHeading} section.`];
  }

  const problems: Array<string> = [];
  if (sections.length > 1) {
    const duplicate = `Keep exactly one visible ${sectionHeading} section.`;
    problems.push(duplicate);
  }
  for (const start of sections) {
    const fields = readFields(lines.slice(start + 1));
    problems.push(...checkFields(fields, knownIds, paths));
  }
  return [...new Set(problems)];
}

function visibleLines(text: string): Array<string> {
  const lines: Array<string> = [];
  let fence = "";
  let comment = false;
  for (const raw of text.replaceAll("\r\n", "\n").split("\n")) {
    const pattern = /^ {0,3}(`{3,}|~{3,})(.*)$/;
    const [, marker = "", tail = ""] = pattern.exec(raw) ?? [];
    if (fence !== "") {
      if (marker.startsWith(fence) && tail.trim() === "") {
        fence = "";
      }
      continue;
    }
    if (!comment && marker !== "") {
      fence = marker;
      continue;
    }
    const parsed = stripComments(raw, comment);
    comment = parsed.continues;
    lines.push(parsed.line);
  }
  return lines;
}

function stripComments(raw: string, continuing: boolean) {
  const source = continuing ? `<!--${raw}` : raw;
  let continues = false;
  const line = source.replaceAll(/<!--.*?(-->|$)/g, (match) => {
    continues = !match.endsWith("-->");
    return " ".repeat(match.length);
  });
  return { line: line.trimEnd(), continues };
}

function readFields(lines: ReadonlyArray<string>): Fields {
  const fields: Fields = new Map();
  for (const line of lines) {
    if (/^ {0,3}#{1,2}(?:[ \t]|$)/.test(line)) {
      break;
    }
    const field = /^(?:- )?([A-Za-z /]+):[ \t]*(.*)$/;
    const [, label, value] = field.exec(line.trim()) ?? [];
    if (label !== undefined && value !== undefined) {
      fields.set(label, [...(fields.get(label) ?? []), value]);
    }
  }
  return fields;
}

function checkFields(
  fields: Fields,
  knownIds: ReadonlySet<string>,
  paths: ReadonlyArray<string>,
): Array<string> {
  const problems: Array<string> = [];
  if (fields.has("Exception")) {
    const examples = paths
      .slice(0, 3)
      .map((path) => JSON.stringify(path))
      .join(", ");
    problems.push(
      `App behavior files changed (${examples}). Replace Exception: with filled evidence lines.`,
    );
  }

  const reqs = checkIds(fields, knownIds, problems);
  for (const label of noteFields) {
    const [note = "", ...extra] = fields.get(label) ?? [];
    if (extra.length > 0 || !filled(note)) {
      problems.push(`Add one ${label}: line with concrete details.`);
    }
  }
  problems.push(...checkEvidence(fields, reqs));
  return problems;
}

function checkIds(
  fields: Fields,
  knownIds: ReadonlySet<string>,
  problems: Array<string>,
): Set<string> {
  const reqs = readIds(fields.get("REQ") ?? [], "REQ", problems);
  const acs = readIds(fields.get("AC") ?? [], "AC", problems);
  const declared = new Set([...reqs, ...acs]);
  const gapNotes = fields.get("Spec gap") ?? [];
  const gaps = readGaps(gapNotes, declared, problems);
  for (const id of declared) {
    if (!knownIds.has(id) && !gaps.has(id)) {
      problems.push(
        `Unknown ${id}. Use an ID from docs/spec/features/ or add a Spec gap: line for this ID.`,
      );
    }
  }
  return reqs;
}

function readIds(
  values: ReadonlyArray<string>,
  label: "REQ" | "AC",
  problems: Array<string>,
): Set<string> {
  const ids = new Set<string>();
  for (const value of values) {
    if (slug.test(value)) {
      ids.add(`${label}: ${value}`);
    }
  }
  if (ids.size === 0 || values.some((value) => !slug.test(value))) {
    problems.push(
      `List affected IDs on separate ${label}: slug lines. Find IDs in docs/spec/features/.`,
    );
  }
  return ids;
}

function readGaps(
  values: ReadonlyArray<string>,
  declared: ReadonlySet<string>,
  problems: Array<string>,
): Set<string> {
  const gaps = new Set<string>();
  for (const value of values) {
    const [kind = "", id = "", ...notes] = value.split(" | ");
    const note = notes.join(" | ");
    if (gapKinds.has(kind) && declared.has(id) && filled(note)) {
      gaps.add(id);
    } else {
      problems.push(
        "Use Spec gap: missing, new, or stale | listed ID | specific evidence.",
      );
    }
  }
  return gaps;
}

function filled(note: string): boolean {
  const words = note.match(/[A-Za-z0-9]+/g) ?? [];
  return words.length >= 3 && !placeholder.test(note);
}

function checkEvidence(
  fields: Fields,
  reqs: ReadonlySet<string>,
): Array<string> {
  const problems: Array<string> = [];
  const covered = new Set<string>();
  const evidence = ["Check", "Unverified"].flatMap((label) =>
    (fields.get(label) ?? []).map((value) => ({ label, value })),
  );
  for (const { label, value } of evidence) {
    const [id = "", ...notes] = value.split(" | ");
    if (reqs.has(id) && filled(notes.join(" | "))) {
      covered.add(id);
    } else {
      problems.push(
        `Use ${label}: REQ: slug | actual result or specific reason.`,
      );
    }
  }
  for (const id of reqs) {
    if (!covered.has(id)) {
      problems.push(
        `Add a Check: ${id} | actual result or Unverified: ${id} | specific reason line.`,
      );
    }
  }
  return problems;
}

async function readSpecIds(): Promise<Set<string>> {
  const ids = new Set<string>();
  const files = new Bun.Glob("*/README.md").scan("docs/spec/features");
  for await (const path of files) {
    const text = await Bun.file(`docs/spec/features/${path}`).text();
    for (const line of visibleLines(text)) {
      const match = specHeading.exec(line);
      if (match?.[3] !== undefined) {
        ids.add(`${match[1] ?? "AC"}: ${match[3]}`);
      }
    }
  }
  return ids;
}

function readChangedPaths(pages: unknown): Array<string> {
  if (!Array.isArray(pages) || !pages.every(Array.isArray)) {
    throw new Error("Expected pages of changed files from GitHub.");
  }
  return pages.flat().flatMap((file: unknown) => {
    if (
      typeof file !== "object" ||
      file === null ||
      !("filename" in file) ||
      typeof file.filename !== "string"
    ) {
      throw new Error("Expected a filename from GitHub.");
    }
    if (
      "previous_filename" in file &&
      typeof file.previous_filename === "string"
    ) {
      return [file.filename, file.previous_filename];
    }
    return [file.filename];
  });
}

if (import.meta.main) {
  const problems = checkDescription({
    description: process.env["DESCRIPTION"] ?? "",
    changedPaths: readChangedPaths(await Bun.stdin.json()),
    knownIds: await readSpecIds(),
    waived: process.env["WAIVED"] === "true",
  });
  if (problems.length > 0) {
    process.stderr.write(
      `${problems.join("\n")}\nFind spec IDs in docs/spec/features/. A maintainer can waive this check with description::waived.\n`,
    );
    process.exitCode = 1;
  }
}
