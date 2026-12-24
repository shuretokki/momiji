import { mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import StyleDictionary from "style-dictionary";
import type { TransformedToken } from "style-dictionary/types";

const KOTLIN_PACKAGE = "io.github.shuretokki.reader.shared";
const KOTLIN_DIR = "android/app/src/generated/kotlin";
const WEB_DIR = "src/generated";
const SCHEMA = "shared/schema/novel.schema.json";
const FILES = [
  `${WEB_DIR}/light.css`,
  `${WEB_DIR}/dark.css`,
  `${WEB_DIR}/novel.ts`,
  `${KOTLIN_DIR}/LightColors.kt`,
  `${KOTLIN_DIR}/DarkColors.kt`,
  `${KOTLIN_DIR}/Dimens.kt`,
  `${KOTLIN_DIR}/Novel.kt`,
];

const isColor = (token: TransformedToken) => token.$type === "color";
const isSize = (token: TransformedToken) => token.$type === "dimension";

async function writeTokens(root: string, theme: "light" | "dark") {
  const light = theme === "light";
  const kotlin = (name: string, filter: typeof isColor) => ({
    destination: `${name}.kt`,
    format: "compose/object",
    filter,
    options: { className: name, packageName: KOTLIN_PACKAGE },
  });
  const dictionary = new StyleDictionary({
    source: ["shared/tokens/base.json", `shared/tokens/${theme}.json`],
    usesDtcg: true,
    log: { verbosity: "silent", warnings: "error" },
    platforms: {
      css: {
        transformGroup: "css",
        buildPath: `${root}/${WEB_DIR}/`,
        files: [
          {
            destination: `${theme}.css`,
            format: "css/variables",
            filter: (token) => light || isColor(token),
            options: {
              selector: light
                ? ":root"
                : ["@media (prefers-color-scheme: dark)", ":root"],
            },
          },
        ],
      },
      compose: {
        transforms: [
          "name/camel",
          "color/composeColor",
          "size/compose/dp",
        ],
        buildPath: `${root}/${KOTLIN_DIR}/`,
        files: light
          ? [kotlin("LightColors", isColor), kotlin("Dimens", isSize)]
          : [kotlin("DarkColors", isColor)],
      },
    },
  });
  await dictionary.buildAllPlatforms();
}

async function writeTypes(out: string, options: Array<string>) {
  const run = Bun.spawn(
    [
      process.execPath,
      "node_modules/quicktype/dist/index.js",
      "--src-lang",
      "schema",
      "--out",
      out,
      ...options,
      SCHEMA,
    ],
    { stderr: "inherit" },
  );
  if ((await run.exited) !== 0) {
    throw new Error(`quicktype failed for ${out}`);
  }
}

async function generate(root: string) {
  await writeTokens(root, "light");
  await writeTokens(root, "dark");
  await Promise.all([
    writeTypes(`${root}/${WEB_DIR}/novel.ts`, [
      "--lang",
      "typescript-zod",
    ]),
    writeTypes(`${root}/${KOTLIN_DIR}/Novel.kt`, [
      "--lang",
      "kotlin",
      "--framework",
      "kotlinx",
      "--package",
      KOTLIN_PACKAGE,
    ]),
  ]);
}

async function findStale() {
  const root = await mkdtemp(path.join(tmpdir(), "reader-sync-"));
  try {
    await generate(root.replaceAll("\\", "/"));
    const same = await Promise.all(
      FILES.map(async (file) => {
        const fresh = await readFile(path.join(root, file), "utf8");
        const saved = await readFile(file, "utf8").catch(() => "");
        return fresh === saved.replaceAll("\r\n", "\n");
      }),
    );
    return FILES.filter((_, i) => same[i] !== true);
  } finally {
    await rm(root, { recursive: true });
  }
}

if (process.argv.includes("--check")) {
  const stale = await findStale();
  if (stale.length > 0) {
    process.stderr.write(
      `Run "just sync". Out of date:\n${stale.join("\n")}\n`,
    );
    process.exitCode = 1;
  }
} else {
  await generate(".");
}
