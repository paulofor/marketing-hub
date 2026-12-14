// Reúne apenas observações executadas e identifica por conteúdo a implementação homologada.
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {readFile, writeFile} from 'node:fs/promises';
import path from 'node:path';
const sha=bytes=>createHash('sha256').update(bytes).digest('hex');
const [directory, target]=process.argv.slice(2);
const load=async name=>JSON.parse(await readFile(path.join(directory,name),'utf8'));
const controls=await load('controls.json'), matrix=await load('report.json');
assert.equal(controls.status,'PASS');
assert.equal(controls.providerCalls,0);
assert.equal(controls.externalEffects,0);
assert.equal(controls.observations.expiredAccessHttp,401);
assert.equal(controls.observations.revokedAccessHttp,401);
assert.equal(matrix.decision,'APPROVED');
const recovery=matrix.scenarios.filter(s=>s.scenarioCode==='RECOVERY').map(s=>{
  const item=s.recoveryObservation;
  assert.ok(item && s.recovered && s.resumed && s.zipSha256);
  assert.ok(item.saveConfirmation && item.savedSha256===s.zipSha256);
  return {device:s.deviceProfile,observation:item};
});
assert.equal(recovery.length,3);
const base='backend/ads-service/src/main/';
const files=[
  ...['KitPrivateService','KitPrivatePresentation','KitPrivateArtifactStorage','KitArtifactContract'].map(name=>base+'java/com/marketinghub/pde/kit/privateprototype/v1/service/'+name+'.java'),
  ...['prototype.html','prototype.js','prototype.css'].map(name=>base+'resources/private-kit-v1/'+name),
  'infra/testing/private-kit/controls.mjs','customer-agent-worker/src/main/resources/browser/private-kit-harness.mjs',
];
const sourceFiles=Object.fromEntries(await Promise.all(files.map(async file=>[file,sha(await readFile(file))])));
await writeFile(target,JSON.stringify({origin:'LOCAL_MYSQL57_CHROMIUM_SYNTHETIC',...controls,
  contractVersion:'PRIVATE_KIT_TESTED_CONTROLS_V1',sourceFiles,sourceFingerprint:sha(JSON.stringify(sourceFiles)),recovery},null,2)+'\n');
