module.exports = {
  forbidden: [
    {
      name: "no-circular",
      severity: "error",
      from: {},
      to: { circular: true },
    },
    {
      name: "no-orphan-source",
      severity: "error",
      module: {
        path: "^(?:host|sdk)/",
        pathNot: String.raw`\.d\.ts$`,
        numberOfDependentsLessThan: 1,
      },
      from: { path: "^(?:host|sdk|test)/" },
    },
    {
      name: "no-source-to-test",
      severity: "error",
      from: { path: "^(?:host|sdk)/" },
      to: { path: "^test/" },
    },
    {
      name: "no-sdk-external-imports",
      severity: "error",
      from: { path: "^sdk/" },
      to: { pathNot: "^sdk/" },
    },
    {
      name: "no-unexported-package-subpaths",
      severity: "error",
      from: {},
      to: {
        path: "^[A-Za-z0-9@_-][^:]*?/",
        // sdk/modules.d.ts declares these names, and no file holds them.
        pathNot: "^@libs/",
        couldNotResolve: true,
      },
    },
  ],
  options: {
    doNotFollow: { path: "(?:^|/)node_modules/" },
    tsConfig: { fileName: "tsconfig.json" },
    tsPreCompilationDeps: true,
    enhancedResolveOptions: {
      exportsFields: ["exports"],
      conditionNames: [
        "bun",
        "browser",
        "import",
        "require",
        "default",
      ],
    },
  },
};
