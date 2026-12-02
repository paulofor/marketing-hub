// Exercita somente o backend de teste no loopback com fontes RSS sintéticas.
const test = require("node:test");
const assert = require("node:assert/strict");
const { once } = require("node:events");
const { spawn } = require("node:child_process");
const { readFileSync } = require("node:fs");
const { resolve } = require("node:path");
const { setTimeout: delay } = require("node:timers/promises");
const { chromium, devices, expect } = require("@playwright/test");

const backend = "http://127.0.0.1:18481";
const ui = "http://127.0.0.1:18483";
const route = "/api/product-discovery/v1/trends";
const root = resolve(__dirname, "../../..");

async function start(t, command, args, cwd, ready) {
  const child = spawn(command, args, {
    cwd,
    stdio: ["ignore", "pipe", "pipe"],
  });
  let output = "";
  const log = (bytes) => {
    output = (output + bytes.toString()).slice(-3500);
  };
  child.stdout.on("data", log);
  child.stderr.on("data", log);
  t.after(async () => {
    if (child.exitCode === null && child.signalCode === null) {
      const closed = once(child, "close");
      child.kill("SIGTERM");
      await closed;
    }
  });
  for (let attempt = 0; attempt < 180; attempt++) {
    if (child.exitCode !== null || child.signalCode !== null)
      throw new Error(output);
    if (
      await fetch(ready)
        .then((res) => res.ok)
        .catch(() => false)
    )
      return;
    await delay(500);
  }
  throw new Error(`Serviço local indisponível: ${output}`);
}

test("Argos registra tendências no MySQL e o Radar prepara pesquisa com a fonte em desktop e celular", async (t) => {
  const javaDir = resolve(root, "backend/ads-service");
  const classpath = readFileSync(
    resolve(javaDir, "target/trend-test.classpath"),
    "utf8",
  ).trim();
  await start(
    t,
    "java",
    [
      "-Xmx384m",
      "-cp",
      `target/test-classes:target/classes:${classpath}`,
      "com.marketinghub.productdiscovery.v1.trends.TrendRadarLocalApplication",
    ],
    javaDir,
    backend + route,
  );
  await start(
    t,
    process.execPath,
    [
      "node_modules/vite/bin/vite.js",
      "preview",
      "--host",
      "127.0.0.1",
      "--port",
      "18483",
      "--strictPort",
    ],
    resolve(root, "frontend"),
    ui,
  );

  const { createTrendMonitor } = await import(
    "../../../product-discovery-worker/src/trend-radar.js"
  );
  const { startHealthServer } = await import(
    "../../../product-discovery-worker/src/health.js"
  );
  const first = (await (await fetch(backend + route)).json()).collections[0];
  let instant = first
    ? new Date(Date.parse(first.collectionDate) + 36 * 3_600_000)
    : new Date("2026-01-01T12:00:00Z");
  const firstDate = instant.toISOString().slice(0, 10);
  let sourceCalls = 0,
    online = true,
    play = false;
  const logger = {
    info() {},
    warn() {},
    error(...error) {
      console.error(...error);
    },
  };
  const options = {
    backendBaseUrl: backend,
    logger,
    watchedTopics: "slopaganda",
    now: () => instant,
    automaticExecution: { allowsAutomaticExecution: async () => play },
    fetchFn: async (url, init) => {
      if (url.startsWith(backend + "/api/internal/product-discovery/"))
        return fetch(url, init);
      const host = new URL(url).hostname;
      assert.ok(["trends.google.com", "news.google.com"].includes(host));
      sourceCalls++;
      if (!online && host === "news.google.com")
        return new Response("", { status: 503 });
      const title =
        host === "news.google.com"
          ? "Como reconhecer slopaganda"
          : "moda circular";
      const item = `<item><title>${title}</title><link>https://jornal.example/educacao</link><source>Jornal de teste</source><pubDate>${instant.toUTCString()}</pubDate></item>`;
      return new Response(
        `<rss><channel><title>Fixture</title>${online ? item + item : ""}</channel></rss>`,
      );
    },
  };
  let monitor = createTrendMonitor(options);
  const server = startHealthServer({
    host: "127.0.0.1",
    port: 18482,
    logger,
    trendSnapshot: () => monitor.snapshot(),
  });
  await once(server, "listening");
  t.after(() => new Promise((done) => server.close(done)));
  await monitor.tick();
  assert.equal(sourceCalls, 0);
  play = true;
  await monitor.tick();
  const receipt = `${backend}/api/internal/product-discovery/v1/trends/collections/${firstDate}`;
  assert.equal((await fetch(receipt, { method: "HEAD" })).status, 200);
  monitor = createTrendMonitor(options);
  await monitor.tick();
  assert.equal(sourceCalls, 2);
  online = false;
  instant = new Date(instant.getTime() + 86_400_000);
  await monitor.tick();
  const report = await (await fetch(backend + route)).json();
  assert.equal(report.agentKey, "market-radar");
  assert.deepEqual(
    report.collections[0].sources.map((s) => s.status),
    ["EMPTY", "UNAVAILABLE"],
  );
  assert.deepEqual(
    report.collections[1].sources.map((s) => [
      s.signals.length,
      s.signals[0].topic,
    ]),
    [
      [1, "moda circular"],
      [1, "slopaganda"],
    ],
  );
  const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_BIN || "/usr/bin/chromium",
    args: ["--no-sandbox"],
  });
  t.after(() => browser.close());
  for (const device of [
    { viewport: { width: 1280, height: 800 } },
    devices["Pixel 7"],
  ]) {
    const page = await browser.newPage(device);
    const mutations = [];
    await page.route("**/*", async (request) => {
      const url = new URL(request.request().url());
      if (!["localhost", "127.0.0.1"].includes(url.hostname))
        return request.abort();
      if (url.pathname === route) {
        const data = await fetch(backend + route);
        return request.fulfill({
          status: data.status,
          contentType: "application/json",
          body: await data.text(),
        });
      }
      if (url.pathname.startsWith("/api/") || url.pathname.startsWith("/ws/")) {
        if (request.request().method() === "POST")
          mutations.push(request.request().postDataJSON());
        return request.fulfill({
          json: url.pathname.includes("maturity-ranking")
            ? { items: [], recommendedTracks: [] }
            : [],
        });
      }
      return request.continue();
    });
    await page.goto(ui + "/market-radar");
    await expect(
      page.getByText("Fonte indisponível.", { exact: true }),
    ).toBeVisible();
    await expect(
      page.getByText("Sem sinais aderentes.", { exact: true }),
    ).toBeVisible();
    await page.getByLabel("Dia da coleta (UTC)").selectOption(firstDate);
    await expect(
      page.getByText("moda circular", { exact: true }).first(),
    ).toBeVisible();
    const story = page.getByRole("link", {
      name: "Como reconhecer slopaganda",
    });
    await expect(story).toHaveAttribute(
      "href",
      "https://jornal.example/educacao",
    );
    assert.ok(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    );
    await page
      .getByRole("link", {
        name: "Preparar pesquisa sobre slopaganda a partir de Jornal de teste",
      })
      .click();
    await expect(page.getByLabel(/Tema amplo/)).toHaveValue("slopaganda");
    await expect(page.getByLabel("Evidência de origem")).toHaveValue(
      /https:\/\/jornal\.example\/educacao/,
    );
    assert.equal(mutations.length, 0);
    await page.locator("form button[type=submit]").click();
    await expect.poll(() => mutations.length).toBe(1);
    assert.equal(mutations[0].researchMode, "DISCOVER_MARKETS");
    assert.equal(mutations[0].acquisitionChannel, "");
    assert.ok(mutations[0].referenceSources.includes(firstDate));
    await page.close();
  }
});
