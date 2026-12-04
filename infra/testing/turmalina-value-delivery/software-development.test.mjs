import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtemp, readFile, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import test from "node:test";
import { materialize } from "../../../scripts/materialize-turmalina-software.mjs";

const root = path.resolve(import.meta.dirname, "../../..");
const run = (command, args, extra = {}, cwd = root) => {
  const childEnv = { ...process.env, ...extra };
  delete childEnv.NODE_TEST_CONTEXT;
  return execFileSync(command, args, {
    cwd,
    env: childEnv,
    stdio: ["ignore", "inherit", "inherit"],
    timeout: 600000,
  });
};

test(
  "Dédalo entrega a versão privada de Vega a Psique na execução 103 e reutiliza o subprocesso para a versão final somente após decisão e aprovação do protótipo",
  { skip: process.env.TURMALINA_E2E !== "1" },
  async () => {
    const env = { MAVEN_OPTS: "-Xmx740m", TURMALINA_MYSQL_TEST: "1" };
    run(
      "mvn",
      [
        "-q",
        "-f",
        "backend/ads-service/pom.xml",
        "-Dtest=SoftwareDevelopmentFlowTest,PrivateSoftwareReleasesTest,SoftwareDevelopmentMysql57Test",
        "-DargLine=-Xmx340m",
        "test",
      ],
      env,
    );
    run(
      "mvn",
      [
        "-q",
        "-f",
        "landing-generator-agent-worker/pom.xml",
        "-Dtest=TurmalinaSoftwareBuildTest",
        "test",
      ],
      env,
    );
    run(
      "npm",
      [
        "test",
        "--",
        "run",
        "--pool=forks",
        "--poolOptions.forks.singleFork",
        "src/pages/product/TurmalinaSoftwareDevelopment.test.tsx",
      ],
      {},
      path.join(root, "frontend"),
    );
    const url =
      "http://127.0.0.1:57188/experiences/musa-consultor-pwa-v1/agent-validation";
    assert.match(
      await (await fetch(url)).text(),
      /src="\/assets\/index-[^"]+\.js"/,
    );
    const target = await mkdtemp(path.join(tmpdir(), "turmalina-private-use-"));
    run(process.execPath, ["infra/testing/musa-consultor/browser.cjs"], {
      PW_EXPERIMENTAL_SERVICE_WORKER_NETWORK_EVENTS: "1",
      MUSA_TEST_URL: url,
      MUSA_CASES: "DESKTOP_1440-ADHERENT",
      MUSA_TEST_OUTPUT: target,
    });
    const report = JSON.parse(
      await readFile(path.join(target, "report.json"), "utf8"),
    );
    assert.equal(report.results.length, 1);
    const [observed] = report.results;
    assert.deepEqual(
      [
        observed.scenario,
        observed.status,
        observed.trafficClass,
        observed.providerCalls,
      ],
      ["ADHERENT", "PASS", "AGENT_VALIDATION", 0],
    );
    assert.deepEqual(observed.photoInputs, ["VERMELHO", "AZUL"]);
  },
);

test("Fontes e testes de uma nova construção de Dédalo são materializados para revisão local", async () => {
  const dir = await mkdtemp(path.join(tmpdir(), "turmalina-source-"));
  const proposal = {
    decision: "READY",
    kind: "SOURCE_PROPOSAL",
    buildId: 207,
    specificationSha256: "b".repeat(64),
    sourceFiles: [
      {
        path: "src/consultor.mjs",
        content: "export const recuperar = (escolhas) => escolhas.at(-1);\n",
      },
    ],
    testFiles: [
      {
        path: "test/consultor.test.mjs",
        content:
          'import test from "node:test";\nimport assert from "node:assert/strict";\nimport { recuperar } from "../src/consultor.mjs";\ntest("retoma a última escolha",()=>assert.equal(recuperar(["azul","verde"]),"verde"));\n',
      },
    ],
  };
  const target = path.join(dir, "revisao");
  const names = await materialize(proposal, target);
  assert.deepEqual(names, ["src/consultor.mjs", "test/consultor.test.mjs"]);
  assert.equal(
    await readFile(path.join(target, names[0]), "utf8"),
    proposal.sourceFiles[0].content,
  );
  run(process.execPath, ["--test", "test/consultor.test.mjs"], {}, target);
  await writeFile(path.join(target, "nota.txt"), "trabalho prévio");
  await assert.rejects(materialize(proposal, target), { code: "EEXIST" });
});
