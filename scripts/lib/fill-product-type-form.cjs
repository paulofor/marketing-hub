/** Preenche a classificação e a base pelos mesmos controles usados no catálogo administrativo. */
async function fillProductTypeForm(page, definition) {
  const input = (field) => page.locator(`#product-type-${field}`);
  await input("name").fill(definition.name);
  await input("internal-name").fill(definition.internalName);
  await input("code").fill(definition.code);
  await input("description").fill(definition.description);
  await input("aliases").fill(definition.aliases.join("\n"));
  await input("status").selectOption(definition.status);

  const blueprintIds = {
    version: "blueprint-version",
    primaryChannel: "primary-channel",
    backendSdkModule: "backend-sdk",
    frontendSdkModule: "frontend-sdk",
  };
  for (const [key, value] of Object.entries(definition.blueprint)) {
    await input(blueprintIds[key] || key).fill(value);
  }
}

module.exports = { fillProductTypeForm };
