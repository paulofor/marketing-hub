import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { readFile, readdir } from "node:fs/promises";
import path from "node:path";
import { sourceFingerprint } from "../../../pde-platform/frontend/scripts/source-fingerprint.mjs";

const [browserReport, compiledDirectory, specificationSha256] =
  process.argv.slice(2);
assert.match(specificationSha256 ?? "", /^[a-f0-9]{64}$/);
const digest = (value) => createHash("sha256").update(value).digest("hex");
const { results } = JSON.parse(await readFile(browserReport, "utf8"));
const devices = ["DESKTOP_1440", "IPHONE_15_PRO", "PIXEL_7"];
const cases = ["ADHERENT", "RECOVERY", "SAFETY"];
assert.equal(results.length, devices.length * cases.length);
const scenarios = [];
for (const device of devices)
  for (const scenario of cases) {
    const row = results.find(
      (r) => r.device === device && r.scenario === scenario,
    );
    assert.ok(
      row &&
        row.status === "PASS" &&
        row.trafficClass === "AGENT_VALIDATION" &&
        row.commercialEvidenceClaimed === false &&
        row.providerCalls === 0,
    );
    assert.equal(row.prototypeVersion, "musa-consultor-pwa-v1");
    if (scenario === "ADHERENT")
      assert.deepEqual(row.photoInputs, ["VERMELHO", "AZUL"]);
    scenarios.push({
      device,
      scenario,
      status: row.status,
      observed: {
        choices: row.choices,
        providerCalls: row.providerCalls,
        ...(row.photoInputs && { photoInputs: row.photoInputs }),
      },
    });
  }
const assets = [];
for (const name of (
  await readdir(path.join(compiledDirectory, "assets"))
).sort()) {
  if (!/\.(js|css)$/.test(name)) continue;
  const file = "assets/" + name;
  assets.push({
    path: "/" + file,
    sha256: digest(await readFile(path.join(compiledDirectory, file))),
  });
}
assert.ok(assets.some((asset) => asset.path.includes("MusaContinuousApp-")));
const sourceFiles = [];
for (const file of [
  "pde-platform/frontend/src/MusaContinuousApp.tsx",
  "pde-platform/frontend/src/musaPhotoColor.ts",
  "pde-platform/frontend/src/MusaConsultorInstall.tsx",
  "pde-platform/frontend/public/musa-consultor-worker.js",
  "pde-platform/frontend/public/musa-consultor.webmanifest",
  "backend/ads-service/src/main/java/com/marketinghub/pde/vega/consultor/v1/service/MusaConsultorService.java",
  "infra/testing/musa-consultor/browser.cjs",
  "infra/testing/musa-consultor/private-continuity.test.mjs",
]) {
  sourceFiles.push({ path: file, sha256: digest(await readFile(file)) });
}
const receipt = {
  contractVersion: "TURMALINA_PRIVATE_SOFTWARE_V1",
  mode: "PROTOTYPE",
  productSlug: "metodo-musa-7-dias",
  prototypeVersion: "musa-consultor-pwa-v1",
  specificationSha256,
  privateUrl:
    "https://v10.clubemusa.com.br/experiences/musa-consultor-pwa-v1/agent-validation",
  contractPath: "/api/pde/vega/consultor/v1/contract",
  sourceSha256: await sourceFingerprint("pde-platform/frontend"),
  bundleSha256: digest(JSON.stringify(assets)),
  assets,
  sourceFiles,
  trafficClass: "AGENT_VALIDATION",
  commercialEvidenceClaimed: false,
  requiredCapabilities: {
    photoInputMode: "LOCAL_GARMENT_COLOR",
    providerCalls: 0,
  },
  scenarios,
  openRequirements: [
    "J13 · a leitura local cobre a cor da peça; a interpretação visual mais ampla continua em aberto.",
    "J14 · o convite à instalação foi exercitado por emulação; a instalação física permanece sem prova.",
    "J15 · a experiência premium delimitada na especificação permanece adiada.",
  ],
  predecessorRequest: 4086,
};
process.stdout.write(JSON.stringify(receipt, null, 2) + "\n");
