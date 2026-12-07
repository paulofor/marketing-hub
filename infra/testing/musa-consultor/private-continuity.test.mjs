import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const output = resolve(
  process.env.MUSA_TEST_OUTPUT ?? "artifacts/vega-4070/private-browser",
);
const devices = ["DESKTOP_1440", "IPHONE_15_PRO", "PIXEL_7"];
const scenarios = ["ADHERENT", "RECOVERY", "SAFETY"];
const allCases = devices.flatMap((device) =>
  scenarios.map((scenario) => `${device}-${scenario}`),
);

test("MUSA recupera o repertório privado, revisa preferências, usa a cor de uma foto e oferece instalação após o primeiro valor", () => {
  const selected = process.env.MUSA_CASES?.split(",") ?? allCases;
  assert.ok(selected.every((name) => allCases.includes(name)));
  const result = execFileSync(
    process.execPath,
    [fileURLToPath(new URL("./browser.cjs", import.meta.url))],
    {
      encoding: "utf8",
      env: {
        ...process.env,
        MUSA_TEST_OUTPUT: output,
        PW_EXPERIMENTAL_SERVICE_WORKER_NETWORK_EVENTS: "1",
      },
      timeout: 240_000,
    },
  );
  const { results } = JSON.parse(
    readFileSync(resolve(output, "report.json"), "utf8"),
  );
  assert.equal(results.length, selected.length);
  assert.deepEqual(
    new Set(results.map(({ device, scenario }) => `${device}-${scenario}`)),
    new Set(selected),
  );
  for (const run of results) {
    assert.equal(run.status, "PASS");
    if (run.scenario === "ADHERENT") assert.deepEqual(run.photoInputs, ["VERMELHO", "AZUL"]);
    assert.equal(run.providerCalls, 0);
    assert.equal(run.prototypeVersion, "musa-consultor-pwa-v1");
    assert.equal(run.trafficClass, "AGENT_VALIDATION");
  }
  assert.equal(JSON.parse(result.trim().split("\n").at(-1)).passed, selected.length);
});
