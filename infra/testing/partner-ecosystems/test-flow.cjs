// A aplicação Spring e o bundle administrativo devem estar nos endereços locais da matriz.
const test = require("node:test");
const assert = require("node:assert/strict");
const { randomUUID } = require("node:crypto");
const { chromium, devices, expect } = require("@playwright/test");

const backend = "http://127.0.0.1:18343";
const ui = "http://127.0.0.1:18344";
const directory = "/api/partners";
const type = {
  id: 971,
  internalName: "Jaspe",
  name: "Fabricação sob demanda",
  code: "AI_DESIGNED_MANUFACTURED_PRODUCT",
  status: "PROPOSED",
  aliases: [],
  missingBlueprintFields: [],
  constructionReady: false,
  productCount: 0,
};
const products = [971, 972].map((id) => ({
  id,
  internalName: `Produto QA ${id}`,
  automaticExecutionStatus: "STOP",
  productTypeId: 972,
}));

async function api(path, method = "GET", payload) {
  return fetch(backend + directory + path, {
    method,
    headers:
      payload === undefined ? {} : { "content-type": "application/json" },
    body: payload === undefined ? undefined : JSON.stringify(payload),
  });
}

async function roles(scope, id, partnerId) {
  const response = await api(`/ecosystems/${scope}/${id}`);
  assert.equal(response.status, 200);
  return (await response.json())
    .filter((member) => member.partner.id === partnerId)
    .map((member) => member.role);
}

test("Cadastro de parceiros organiza fabricação e entrega em Jaspe e em ecossistemas independentes por produto", async (t) => {
  assert.equal((await api("")).status, 200);
  const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_BIN || "/usr/bin/chromium",
    args: ["--no-sandbox"],
  });
  t.after(() => browser.close());
  const suffix = randomUUID().slice(0, 8);
  const name = `Oficina QA ${suffix}`;
  const carrier = `Entregas QA ${suffix}`;
  let loseConfirmation = false;

  async function pageFor(device) {
    const page = await browser.newPage(device);
    // As consultas auxiliares recebem fixtures. Toda operação de parceiros passa pelo Spring e MySQL.
    await page.route("**/*", async (route) => {
      const req = route.request();
      const url = new URL(req.url());
      if (url.hostname !== "127.0.0.1") return route.abort();
      if (
        url.pathname === directory ||
        url.pathname.startsWith(directory + "/")
      ) {
        const response = await route.fetch({
          url: backend + url.pathname + url.search,
        });
        if (loseConfirmation && req.method() === "PUT" && response.ok()) {
          loseConfirmation = false;
          return route.abort("failed");
        }
        return route.fulfill({ response });
      }
      if (url.pathname === "/api/product-types")
        return route.fulfill({ json: [type] });
      if (url.pathname === "/api/products")
        return route.fulfill({ json: products });
      if (url.pathname.startsWith("/api/") || url.pathname.startsWith("/ws/"))
        return route.fulfill({ json: [] });
      return route.continue();
    });
    return page;
  }

  const desktop = await pageFor({ viewport: { width: 1440, height: 900 } });
  await desktop.goto(ui + "/product-types");
  await desktop
    .getByRole("article")
    .filter({ hasText: "Mineral: Jaspe" })
    .getByRole("link", { name: "Parceiros", exact: true })
    .click();
  const target = desktop.getByLabel("Tipo ou produto");
  await expect(target).toHaveValue("productTypeId/971");
  const register = async (page, title, services) => {
    await page.getByRole("button", { name: "Cadastrar parceiro" }).click();
    const save = page.getByRole("button", { name: "Salvar parceiro" });
    await expect(save).toBeDisabled();
    await page.getByLabel("Nome do parceiro").fill(title);
    await page.getByLabel("Serviços e cobertura").fill(services);
    await save.click();
    await expect(page.getByText(`Ficha de ${title} salva.`)).toBeVisible();
  };
  await register(desktop, name, "Impressão plana sob demanda");
  await register(desktop, carrier, "Transporte de pequenos volumes");
  const list = await (await api("")).json();
  const factory = list.find((partner) => partner.name === name);
  const shipper = list.find((partner) => partner.name === carrier);
  assert.ok(factory.id && shipper.id && factory.id !== shipper.id);
  assert.equal(factory.contact, null);

  async function assign(page, id, role, uncertain = false) {
    await page
      .getByLabel("Parceiro *", { exact: true })
      .selectOption(String(id));
    await page.getByLabel("Responsabilidade").selectOption(role);
    loseConfirmation = uncertain;
    const save = page.getByRole("button", { name: "Salvar vínculo" });
    await save.click();
    if (uncertain) {
      await expect(page.getByText(/Não foi possível confirmar/)).toBeVisible();
      await save.click();
    }
    await expect(page.getByText("Responsabilidade salva.")).toBeVisible();
  }

  await assign(desktop, factory.id, "MANUFACTURING", true);
  await assign(desktop, shipper.id, "DELIVERY");
  assert.deepEqual(await roles("PRODUCT_TYPE", 971, factory.id), [
    "MANUFACTURING",
  ]);
  assert.deepEqual(await roles("PRODUCT_TYPE", 971, shipper.id), ["DELIVERY"]);
  assert.deepEqual(await roles("PRODUCT", 971, factory.id), []);

  await desktop
    .getByRole("button", { name: `Editar ${name}`, exact: true })
    .click();
  await desktop.getByLabel("Nome do parceiro").fill(carrier);
  await desktop.getByRole("button", { name: "Salvar parceiro" }).click();
  await expect(
    desktop.getByText("Já existe um parceiro com esse nome."),
  ).toBeVisible();
  await desktop.getByLabel("Nome do parceiro").fill(name);
  await desktop.getByLabel("Contato ou site").fill("https://oficina.example");
  await desktop.getByRole("button", { name: "Salvar parceiro" }).click();
  await desktop.reload();
  await expect(
    desktop.getByText("https://oficina.example", { exact: true }),
  ).toBeVisible();
  const region = desktop.getByRole("region", {
    name: "Ecossistema de parceiros",
  });
  await expect(
    region.getByRole("listitem").filter({ hasText: name }),
  ).toHaveCount(1);

  const phone = await pageFor(devices["Pixel 7"]);
  await phone.goto(ui + "/products/all");
  await phone
    .getByRole("link", { name: "Parceiros de Produto QA 971" })
    .click();
  await assign(phone, factory.id, "MANUFACTURING_AND_DELIVERY");
  await phone.getByLabel("Tipo ou produto").selectOption("productId/972");
  await assign(phone, factory.id, "DELIVERY");
  await phone.reload();
  const row = phone
    .getByRole("region", { name: "Ecossistema de parceiros" })
    .getByRole("listitem")
    .filter({ hasText: name });
  await expect(row.getByText("Entrega", { exact: true })).toBeVisible();
  await assign(phone, factory.id, "MANUFACTURING");
  assert.deepEqual(await roles("PRODUCT", 972, factory.id), ["MANUFACTURING"]);
  await row.getByRole("button", { name: `Desvincular ${name}` }).click();
  await expect(row).toHaveCount(0);
  assert.equal(
    (await api(`/ecosystems/PRODUCT/972/${factory.id}`, "DELETE")).status,
    204,
  );
  assert.deepEqual(await roles("PRODUCT", 971, factory.id), [
    "MANUFACTURING_AND_DELIVERY",
  ]);
  assert.deepEqual(await roles("PRODUCT_TYPE", 971, factory.id), [
    "MANUFACTURING",
  ]);
  assert.deepEqual(await roles("PRODUCT", 972, factory.id), []);
  await expect(
    phone.getByRole("button", { name: `Editar ${name}`, exact: true }),
  ).toBeVisible();

  for (const [path, role, status] of [
    [`/ecosystems/PRODUCT/999999/${factory.id}`, "DELIVERY", 404],
    ["/ecosystems/PRODUCT/971/999999", "DELIVERY", 404],
    [`/ecosystems/PRODUCT/971/${factory.id}`, "INVALID", 400],
  ])
    assert.equal((await api(path, "PUT", { role })).status, status);
  assert.equal(
    (await api("", "POST", { name: " ", services: "Teste" })).status,
    400,
  );
  const collisions = await Promise.all(
    [1, 2].map(() =>
      api("", "POST", {
        name: `Concorrente QA ${suffix}`,
        services: "Entrega",
      }),
    ),
  );
  assert.deepEqual(
    collisions.map((response) => response.status).sort(),
    [201, 409],
  );
});
