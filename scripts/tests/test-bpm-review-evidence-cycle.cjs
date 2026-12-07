const { test } = require('node:test');
const assert = require('node:assert/strict');
const { spawnSync } = require('node:child_process');
const { existsSync, mkdirSync, readFileSync, writeFileSync } = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '../..');
const results = path.join(root, 'backend/ads-service/target/review-cycle-4138');

function verify(label, executable, args, cwd = root, environment = {}) {
  const run = spawnSync(executable, args, {
    cwd, encoding: 'utf8', maxBuffer: 32 * 1024 * 1024,
    env: { ...process.env, NODE_ENV:'test', ...environment, JAVA_TOOL_OPTIONS: '-Xmx1024m -XX:ActiveProcessorCount=2 -XX:+UseSerialGC' },
  });
  const log = (run.stdout || '') + (run.stderr || '');
  writeFileSync(path.join(results, label + '-unit.log'), log);
  assert.equal(run.status, 0, run.error?.message || label + (run.signal ? " interrompido por "+run.signal : "") + '\n' + log.slice(-8000));
}

test('C1 Capella e outro produto geram as provas faltantes pelo BPM e retornam à revisão independente de Têmis', async () => {
  mkdirSync(results, {recursive:true});
  const tests = [
    ['backend','backend/ads-service','PdeReviewEvidenceCycleTest,PdeReviewEvidenceClaimGuardTest,DedaloClaimReceiptTest,PdeReviewEvidenceDelegationTest,ProcessRunReviewEvidenceGuidanceTest,AgentTaskServiceTest,AgentHarnessCatalogTest,PdeAgentValidationReworkReadinessProviderTest,PdeAgentValidationGateActivityExecutorTest,ProcessRunConstructionContinuationPersistenceTest,ProcessRunCorrectionBudgetTest,ProcessRunProjectedActivityPersistenceTest,MusaContinuousScenarioMatrixV1Test,MusaConsultorServiceTest'],
    ['dedalo','landing-generator-agent-worker','ReviewControlProofTest,PdeConstructionBpmTaskConsumerTest'],
    ['psique','customer-agent-worker','CustomerBpmTaskConsumerTest,KitPremiumVisualReviewTest,PdeAgentValidationHarnessRunnerTest,MiraScenarioEvidenceBindingTest'],
    ['temis','meta-ad-approver-worker','CommercialBpmTaskConsumerTest,CommercialBpmCycleIntegrationTest,PdeReviewArtifactLoaderTest'],
  ];
  for(const [label,module,suite] of tests)
    verify(label,'mvn',['-q','-f',module+'/pom.xml','-DargLine=-Xmx512m -XX:ActiveProcessorCount=2','-Dtest='+suite,'test']);
  verify('painel','npm',['exec','--','vitest','run','--maxWorkers=1','--minWorkers=1','src/pages/agent/ActiveAgentTasksPage.test.tsx'],path.join(root,'frontend'));
  verify('compatibilidade-das-atestacoes', 'node', [
    'scripts/build-commercial-review-evidence.mjs', '.', path.join(results, 'commercial-review-evidence'),
  ]);
  const {resolveDeploymentPlan} = await import('../resolve-pde-frontend-deploy-target.mjs');
  const compatibility = await resolveDeploymentPlan(root, [
    'pde-platform/contracts/mira-private-candidate-v96.json',
    'pde-platform/contracts/vega-style-v15-preparation-v18.json',
  ]);
  assert.equal(compatibility.hasDeployment, false, 'Compatibilidade técnica deve preservar as superfícies de Mira e Vega');
  const scopes = ['barber-v3', 'hair-v3'];
  if (scopes.some(scope => !existsSync(path.join(results,'scenario-results',scope,'scope.json')))) {
    verify('kit-local','bash',['infra/testing/private-kit/run-local.sh'],root,{
      KIT_TEST_REVIEW_CYCLE:'true', KIT_TEST_EVIDENCE_DIR:results,
      KIT_TEST_COMPOSE_PROJECT:process.env.KIT_TEST_COMPOSE_PROJECT || 'pde-review-cycle-'+process.pid,
    });
  }
  const coverage = JSON.parse(readFileSync(path.join(results,'beauty-coverage/report.json'),'utf8'));
  assert.equal(coverage.results.length,12);
  assert.equal(coverage.providerCalls,0);
  for(const [index,specialty] of scopes.entries()) {
    const envelope=JSON.parse(readFileSync(path.join(results,'scenario-results',specialty,'scope.json'),'utf8'));
    const scored=JSON.parse(readFileSync(path.join(results,'scenario-results',specialty,'ADHERENT.json'),'utf8'));
    const original=coverage.results.find(r => r.productId===scored.productId && r.specialty===specialty);
    assert.equal(envelope.specialtyCode,specialty);
    assert.equal(envelope.zipSha256,original.sha256);
    assert.equal(envelope.prototypeVersion,scored.prototypeVersion);
    assert.equal(new Set(envelope.screenshotEvidenceIds).size,4);
    assert.equal(scored.sourceReference,'experiment:'+([9037,9048][index]));
  }
  const proof = JSON.parse(readFileSync(path.join(root,'landing-generator-agent-worker/src/main/resources/proofs/private-kit/v1/controls.json'),'utf8'));
  assert.equal(proof.origin,'LOCAL_MYSQL57_CHROMIUM_SYNTHETIC');
  assert.deepEqual(proof.observations.parallelReservations,{requested:4,accepted:2,refused:2,queued:2});
  assert.equal(proof.observations.expiredAccessHttp,401);
  assert.equal(proof.observations.revokedAccessHttp,401);
  assert.equal(proof.providerCalls,0);
});
