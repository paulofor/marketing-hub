import assert from "node:assert/strict";
import { mkdir, readFile, writeFile } from "node:fs/promises";
import path from "node:path";
import { pathToFileURL } from "node:url";

// Prepara o resultado preservado de Dédalo em um diretório novo para revisão e testes locais.
export async function materialize(proposal, destination) {
  assert.equal(proposal.decision, "READY");
  assert.equal(proposal.kind, "SOURCE_PROPOSAL");
  assert.ok(Number.isSafeInteger(proposal.buildId) && proposal.buildId > 0);
  assert.match(proposal.specificationSha256, /^[a-f0-9]{64}$/);
  const files = new Map();
  for (const group of [proposal.sourceFiles, proposal.testFiles]) {
    assert.ok(Array.isArray(group) && group.length && group.length <= 40);
    for (const { path: name, content } of group) {
      assert.ok(
        typeof name === "string" &&
          name.length <= 200 &&
          name
            .split("/")
            .every((part) => /^[A-Za-z0-9_-][A-Za-z0-9_.-]*$/.test(part)),
      );
      assert.ok(
        typeof content === "string" &&
          content.trim().length &&
          content.length <= 512000 &&
          !files.has(name),
      );
      files.set(name, content);
    }
  }
  await mkdir(destination, { mode: 0o700 });
  for (const [name, content] of files) {
    const target = path.join(destination, name);
    await mkdir(path.dirname(target), { recursive: true });
    await writeFile(target, content, { flag: "wx", mode: 0o600 });
  }
  return [...files.keys()];
}

if (
  process.argv[1] &&
  import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href
) {
  const [source, destination] = process.argv.slice(2);
  assert.ok(
    source && destination,
    "Informe o JSON da tarefa e um diretório local novo.",
  );
  const proposal = JSON.parse(await readFile(source, "utf8"));
  const files = await materialize(proposal, destination);
  process.stdout.write(
    `Ordem #${proposal.buildId} · ${files.length} arquivos preparados para revisão.\n`,
  );
}
