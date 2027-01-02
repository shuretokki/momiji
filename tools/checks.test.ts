import { expect, test } from "bun:test";
import { z } from "zod";

test("complete depends on every other check and always runs", async () => {
  const file = Bun.file(
    new URL("../.github/workflows/checks.yml", import.meta.url),
  );
  const { jobs } = z
    .object({ jobs: z.record(z.string(), z.unknown()) })
    .parse(Bun.YAML.parse(await file.text()));
  const { complete, ...checks } = jobs;
  const { if: condition, needs } = z
    .object({ if: z.string(), needs: z.array(z.string()) })
    .parse(complete);

  expect(condition).toBe("always()");
  expect(needs.sort()).toEqual(Object.keys(checks).sort());
});
