const assert = require("node:assert/strict");
const { test } = require("node:test");
const { chromium, devices, expect } = require("@playwright/test");
const { fillProductTypeForm } = require("./lib/fill-product-type-form.cjs");
const definition = require("../config/product-types/ai-social-media-management-v1.json");

const baseUrl = process.env.PRODUCT_TYPE_E2E_BASE_URL || "http://127.0.0.1:4173";
assert.ok(["127.0.0.1", "localhost"].includes(new URL(baseUrl).hostname));

const initialTypes = [
  {
    id: 1,
    code: "PDE",
    name: "PDE - Produto Digital Experiencial",
    internalName: "Opala",
    aliases: ["Experiência guiada"],
    status: "ACTIVE",
    productCount: 4,
  },
  {
    id: 2,
    code: "IMMERSIVE_PRODUCT",
    name: "Produto imersivo",
    internalName: "Granada",
    aliases: ["Experiência imersiva"],
    status: "PROPOSED",
    productCount: 0,
  },
].map((type) => ({
  ...type,
  blueprint: null,
  constructionReady: false,
  missingBlueprintFields: ["Versão da base"],
}));

async function runScenario(context, newTypeId) {
  const page = await context.newPage();
  const types = [...initialTypes];
  const writes = [];
  await page.route((url) => url.pathname.startsWith("/api/"), async (route) => {
    const request = route.request();
    const url = new URL(request.url());
    if (request.method() !== "GET") {
      writes.push({ method: request.method(), path: url.pathname, body: request.postDataJSON() });
    }
    if (url.pathname === "/api/product-types") {
      if (request.method() === "POST") {
        const item = {
          ...request.postDataJSON(),
          id: newTypeId,
          constructionReady: true,
          missingBlueprintFields: [],
          productCount: 0,
        };
        types.push(item);
        return route.fulfill({ json: item });
      }
      const query = (url.searchParams.get("query") || "").toLowerCase();
      const matches = types.filter((type) =>
        [type.code, type.name, type.internalName, ...type.aliases].some((value) =>
          value.toLowerCase().includes(query),
        ),
      );
      return route.fulfill({ json: matches });
    }
    return route.fulfill({ json: [] });
  });

  await page.goto(`${baseUrl}/product-types`, { waitUntil: "domcontentloaded" });
  await expect(page.getByText("Experiência guiada", { exact: true })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Produto imersivo" })).toBeVisible();

  await fillProductTypeForm(page, definition);
  const save = page.getByRole("button", { name: "Cadastrar tipo" });
  const job = page.getByLabel("Trabalho do cliente");
  await job.fill("");
  await save.click();
  assert.equal(await job.evaluate((field) => field.validity.valueMissing), true);
  assert.equal(writes.length, 0);
  await job.fill(definition.blueprint.customerJob);
  await save.click();
  await expect(page.getByLabel("Nome canônico")).toHaveValue("");

  await page.reload({ waitUntil: "domcontentloaded" });
  await page.getByRole("textbox", { name: "Buscar tipo por nome, mineral, código ou apelido" }).fill("Instagram");
  const card = page.getByRole("article").filter({ hasText: definition.name });
  await expect(page.getByRole("article")).toHaveCount(1);
  await expect(card.getByText("Base pronta")).toBeVisible();
  await card.getByText("Ver base de construção").click();
  await expect(card.getByText(definition.blueprint.expectedOutputs)).toBeVisible();
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));

  await page.goto(`${baseUrl}/products/new`, { waitUntil: "domcontentloaded" });
  const selector = page.getByLabel("Tipo de produto *");
  await expect(selector.getByRole("option", { name: initialTypes[0].name })).toHaveCount(1);
  await expect(selector.getByRole("option", { name: initialTypes[1].name })).toHaveCount(0);
  await selector.selectOption({ label: definition.name });
  await expect(selector).toHaveValue(String(newTypeId));
  await expect(page.getByRole("button", { name: "Salvar", exact: true })).toBeEnabled();
  assert.deepEqual(writes, [{ method: "POST", path: "/api/product-types", body: definition }]);
}

test("Gestão de redes sociais com IA pode ser cadastrada, localizada por Instagram e selecionada em um novo produto", async (t) => {
  const browser = await chromium.launch({ executablePath: process.env.CHROMIUM_BIN || "/usr/bin/chromium" });
  try {
    for (const [name, options, id] of [
      ["desktop", { viewport: { width: 1440, height: 1000 } }, 41],
      ["iPhone 15 Pro", devices["iPhone 15 Pro"], 72],
      ["Pixel 7", devices["Pixel 7"], 105],
    ]) {
      await t.test(name, async () => {
        const context = await browser.newContext(options);
        try {
          await runScenario(context, id);
        } finally {
          await context.close();
        }
      });
    }
  } finally {
    await browser.close();
  }
});
