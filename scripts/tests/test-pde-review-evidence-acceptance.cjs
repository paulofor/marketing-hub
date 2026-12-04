const { test } = require('node:test');
const assert = require('node:assert/strict');
const { spawnSync } = require('node:child_process');
const { mkdirSync, readFileSync, writeFileSync } = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '../..');
const evidence = path.join(root, 'backend/ads-service/target/review-4109');

test('C1 Revisão PDE preserva a #940 e encaminha as provas sem liberar o gate', () => {
  mkdirSync(evidence, { recursive: true });
  const suites = [
    ['backend', 'backend/ads-service/pom.xml',
      'PdeReviewEvidenceDelegationTest,AgentTaskServiceTest,AgentHarnessCatalogTest,ProcessRunConstructionContinuationPersistenceTest,PdeAgentValidationReworkReadinessProviderTest,PdeOperationalControlEvidenceTest,PdeAgentValidationGateActivityExecutorTest'],
    ['temis', 'meta-ad-approver-worker/pom.xml',
      'CommercialBpmTaskConsumerTest,CodexTransportIntegrationTest,PdeReviewArtifactLoaderTest'],
    ['psique', 'customer-agent-worker/pom.xml',
      'CustomerBpmTaskConsumerTest,PdeAgentValidationHarnessRunnerTest,KitPremiumVisualReviewTest'],
  ];
  for (const [name, pom, tests] of suites) {
    const result = spawnSync('mvn', ['-B', '-f', pom, '-Dtest=' + tests, 'test'], {
      cwd: root,
      env: { ...process.env, JAVA_TOOL_OPTIONS: '-XX:ActiveProcessorCount=4' },
      encoding: 'utf8',
      timeout: 20 * 60_000,
      maxBuffer: 16 * 1024 * 1024,
    });
    const log = path.join(evidence, name + '.log');
    writeFileSync(log, (result.stdout || '') + (result.stderr || ''));
    assert.equal(result.status, 0, result.error?.message || readFileSync(log, 'utf8').slice(-8000));
  }
});
