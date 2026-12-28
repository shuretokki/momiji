import cloudflare from "@cloudflare/oxlint-config";
import { defineConfig } from "oxlint";

export default defineConfig({
  extends: [cloudflare],
  env: cloudflare.env,
  ignorePatterns: [
    ...cloudflare.ignorePatterns,
    "dist/**",
    "reports/**",
    ".stryker-tmp/**",
  ],
  jsPlugins: ["./oxlint-plugin.mjs"],
  options: { typeAware: true },
  overrides: [
    {
      files: [
        "**/{host,sdk,test,tools,plugins}/**/*.{js,jsx,mjs,cjs,ts,tsx,mts,cts}",
      ],
      rules: {
        "eslint/no-restricted-imports": [
          "error",
          {
            patterns: [
              {
                group: ["../*", "../**"],
                message: "Use #host/ for parent imports.",
              },
            ],
          },
        ],
        "typescript/no-unnecessary-condition": "error",
        "typescript/restrict-template-expressions": [
          "error",
          {
            allow: [],
            allowAny: false,
            allowBoolean: false,
            allowNullish: false,
            allowNumber: true,
            allowRegExp: false,
          },
        ],
        "typescript/strict-boolean-expressions": [
          "error",
          {
            allowNullableObject: false,
            allowNumber: false,
            allowString: false,
          },
        ],
        "eslint/max-lines": [
          "error",
          { max: 400, skipBlankLines: true, skipComments: true },
        ],
        "eslint/complexity": ["error", 10],
        "eslint/max-depth": ["error", 3],
        "eslint/max-params": ["error", 3],
        "eslint/max-nested-callbacks": ["error", 3],
      },
    },
    {
      // only a namespace names a whole module type for comparison.
      files: ["**/host/contract.ts"],
      rules: { "import/no-namespace": "off" },
    },
    {
      files: ["**/sdk/**/*.{js,jsx,mjs,cjs,ts,tsx,mts,cts}"],
      rules: {
        "eslint/no-restricted-imports": [
          "error",
          {
            patterns: [
              {
                group: ["#host/*", "#host/**", "../*", "../**"],
                message: "Keep SDK files independent for publication.",
              },
            ],
          },
        ],
      },
    },
    {
      files: ["**/src/**/*.{js,jsx,mjs,cjs,ts,tsx,mts,cts}"],
      plugins: ["jsdoc", "typescript"],
      rules: {
        "jsdoc/check-tag-names": "error",
        "jsdoc/empty-tags": "error",
        "jsdoc/no-blank-blocks": "error",
        "jsdoc/no-defaults": "error",
        "jsdoc/require-param": "error",
        "jsdoc/require-param-description": "error",
        "jsdoc/require-param-name": "error",
        "jsdoc/require-returns": "error",
        "jsdoc/require-returns-description": "error",
        "jsdoc/require-throws-description": "error",
        "jsdoc/require-yields": "error",
        "strict-typescript/no-angle-bracket-assertions": "error",
        "strict-typescript/prefer-result": "error",
        "typescript/consistent-type-assertions": [
          "error",
          { assertionStyle: "never" },
        ],
        "typescript/no-explicit-any": "error",
        "typescript/no-non-null-assertion": "error",
      },
    },
    {
      files: ["**/host/modules.ts", "**/host/host.ts"],
      // synchronous APIs -- Android and plugins expect exceptions.
      rules: { "strict-typescript/prefer-result": "off" },
    },
  ],
});
