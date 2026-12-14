// Monta entradas de homologação somente a partir dos pacotes sintéticos que o compositor entregou.
import assert from 'node:assert/strict';
import {writeFile} from 'node:fs/promises';
import path from 'node:path';

const [directory] = process.argv.slice(2);
assert.equal(process.env.PDE_INTERNAL_API_TOKEN, 'kit-local-internal-only');
for (const [index, productId, cycleId, experiment, specialty] of [
  [1, 8037, 7037, 9037, 'barber-v3'], [2, 8048, 7048, 9048, 'hair-v3'],
]) {
  const r = await fetch('http://127.0.0.1:57282/api/pde/kit/private/v1/internal/cycles/'+cycleId+'/report', {
    headers: {'X-PDE-Internal-Token': 'kit-local-internal-only'},
  });
  assert.equal(r.status, 200);
  const {sessions} = await r.json();
  const original = sessions.find(s => s.productId===productId && s.status==='READY' && s.input?.specialtyCode===specialty);
  assert.ok(original?.manifest.zipSha256);
  const sourceReference = 'experiment:'+experiment;
  const input = {sourceReference, productId, productSlug:'kit-local-'+productId, cycleId,
    prototypeVersion:original.prototypeVersion, profileCode:'beauty-v3',
    sourceUrl:'https://127.0.0.1:57284/api/pde/kit/private/v1/prototype',
    reviewEvidenceWork:{sourceReference,productId,cycleId,prototypeVersion:original.prototypeVersion,
      specialtyCode:specialty, packageSha256:original.manifest.zipSha256, fixtureInput:original.input}};
  await writeFile(path.join(directory,'review-'+index+'.json'),JSON.stringify(input));
}
