const { test } = require('node:test');
const assert = require('node:assert/strict');
const { spawnSync } = require('node:child_process');
const { mkdirSync, readFileSync, writeFileSync } = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '../..');
const evidence = path.join(root, '.local/continuity-4057');

test('C1 Capella: recibo do ciclo libera kit editorial e preserva a revisão independente', () => {
  mkdirSync(evidence, { recursive: true });
  const steps = [
    ['tls', 'python3', ['scripts/test-clubemusa-tls.py']],
    ['contratos', 'mvn', ['-B', '-f', 'backend/ads-service/pom.xml',
      '-Dtest=KitPrototypeCapabilitiesTest,LearningCycleValueFlowProjectionTest,PdeTechnicalHomologationReadinessProviderTest,LearningCyclePrototypeRegistrationTest', 'test']],
    ['browser', 'bash', ['infra/testing/private-kit/run-local.sh']],
  ];
  for (const [label, command, args] of steps) {
    const result = spawnSync(command, args, {
      cwd: root,
      env: { ...process.env, KIT_TEST_REFERENCE: 'true', KIT_TEST_REFERENCE_VERSION: '3',
        KIT_TEST_BEAUTY_ONLY: 'true', KIT_TEST_EVIDENCE_DIR: evidence },
      encoding: 'utf8',
      timeout: 30 * 60_000,
      maxBuffer: 12 * 1024 * 1024,
    });
    const log = path.join(evidence, label + '.log');
    writeFileSync(log, (result.stdout || '') + (result.stderr || ''));
    assert.equal(result.status, 0, result.error?.message || `${log}\n${readFileSync(log, 'utf8').slice(-6500)}`);
  }
  const technical = JSON.parse(readFileSync(path.join(evidence, 'beauty-report.json')));
  assert.equal(technical.profileCode, 'beauty-v3');
  assert.equal(technical.decision, 'APPROVED');
  assert.equal(technical.scenarios.length, 9);
  assert.equal(technical.providerCalls, 0);
});
