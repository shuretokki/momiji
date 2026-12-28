import { mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import StyleDictionary from "style-dictionary";
import type { TransformedToken } from "style-dictionary/types";

const kotlinPackage = "io.github.shuretokki.momiji.shared";
const kotlinDir = "android/app/src/generated/kotlin";
const webDir = "web/generated";
const generatedPaths = [
  `${webDir}/light.css`,
  `${webDir}/dark.css`,
  `${kotlinDir}/LightColors.kt`,
  `${kotlinDir}/DarkColors.kt`,
  `${kotlinDir}/Dimens.kt`,
];

const isColor = (token: TransformedToken) => token.$type === "color";
const isSize = (token: TransformedToken) => token.$type === "dimension";

async function writeTokens(root: string, theme: "light" | "dark") {
  const light = theme === "light";
  const kotlin = (name: string, filter: typeof isColor) => ({
    destination: `${name}.kt`,
    format: "compose/object",
    filter,
    options: { className: name, packageName: kotlinPackage },
  });
  const dictionary = new StyleDictionary({
    source: ["shared/tokens/base.json", `shared/tokens/${theme}.json`],
    usesDtcg: true,
    log: { verbosity: "silent", warnings: "error" },
    platforms: {
      css: {
        transformGroup: "css",
        buildPath: `${root}/${webDir}/`,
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
        buildPath: `${root}/${kotlinDir}/`,
        files: light
          ? [kotlin("LightColors", isColor), kotlin("Dimens", isSize)]
          : [kotlin("DarkColors", isColor)],
      },
    },
  });
  await dictionary.buildAllPlatforms();
}

async function generate(root: string) {
  await writeTokens(root, "light");
  await writeTokens(root, "dark");
}

async function findStale() {
  const root = await mkdtemp(path.join(tmpdir(), "momiji-sync-"));
  try {
    await generate(root.replaceAll("\\", "/"));
    const same = await Promise.all(
      generatedPaths.map(async (file) => {
        const fresh = await readFile(path.join(root, file), "utf8");
        const saved = await readFile(file, "utf8").catch(() => "");
        return fresh === saved.replaceAll("\r\n", "\n");
      }),
    );
    return generatedPaths.filter((_, i) => same[i] !== true);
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
