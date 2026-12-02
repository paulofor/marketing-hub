import test from "node:test";
import { mkdtemp, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import assert from "node:assert/strict";
import { createTrendMonitor } from "../src/trend-radar.js";

const rss = (items) =>
  `<rss xmlns:ht="https://trends.google.com/trending/rss"><channel><title>Fonte de teste</title>${items}</channel></rss>`;
const time = new Date("2026-12-02T12:00:00Z");

function item(title, path, additional = "") {
  return `<item><title>${title}</title><pubDate>Wed, 2 Dec 2026 11:00:00 GMT</pubDate><link>https://jornal.example/${path}</link><source>Jornal de teste</source>${additional}</item>`;
}

function setup({
  play = true,
  watchedTopics,
  fetchFeed,
  failFirstReceipt = false,
}) {
  const receipts = new Map();
  const requests = [];
  let rejectReceipt = failFirstReceipt;
  const options = {
    backendBaseUrl: "http://backend.example",
    automaticExecution: { allowsAutomaticExecution: async () => play },
    watchedTopics,
    now: () => time,
    logger: { info() {}, warn() {}, error() {} },
    fetchFn: async (url, init) => {
      requests.push([url, init?.method || "GET"]);
      if (init.method === "HEAD")
        return new Response(null, { status: receipts.has(url) ? 200 : 404 });
      if (init.method === "POST") {
        if (rejectReceipt) {
          rejectReceipt = false;
          throw new Error("callback interrompido");
        }
        receipts.set(url, monitor.snapshot());
        return new Response(null, { status: 204 });
      }
      return fetchFeed(new URL(url));
    },
  };
  const monitor = createTrendMonitor(options);
  return {
    monitor,
    restart: () => createTrendMonitor(options),
    receipts,
    requests,
  };
}

test("Argos descobre termos novos e acompanha assuntos configurados com fonte, data e deduplicação", async () => {
  const story = item("Slopaganda e alfabetização midiática", "materia");
  const { monitor, requests } = setup({
    watchedTopics: "slopaganda,busca visual,Slopaganda",
    fetchFeed: (url) => {
      if (url.hostname === "trends.google.com") {
        const trend = item(
          "moda circular",
          "gen",
          "<ht:approx_traffic>5.000+</ht:approx_traffic><ht:news_item><ht:news_item_url>https://revista.example/moda</ht:news_item_url><ht:news_item_title>Nova procura por reparos</ht:news_item_title><ht:news_item_source>Revista</ht:news_item_source></ht:news_item>",
        );
        return new Response(rss(trend + trend));
      }
      return new Response(
        rss(
          url.searchParams.get("q").includes("slopaganda")
            ? story + story + item("Outro assunto", "ruido")
            : item("Busca visual de peças", "busca"),
        ),
      );
    },
  });
  await monitor.tick();
  const { collectionDate, sources } = monitor.snapshot();
  assert.equal(collectionDate, "2026-12-02");
  assert.deepEqual(
    sources.map((s) => [s.status, s.signals.length, s.signals[0].topic]),
    [
      ["OBSERVED", 1, "moda circular"],
      ["OBSERVED", 1, "slopaganda"],
      ["OBSERVED", 1, "busca visual"],
    ],
  );
  assert.deepEqual(sources[0].signals[0], {
    topic: "moda circular",
    headline: "Nova procura por reparos",
    publisher: "Revista",
    url: "https://revista.example/moda",
    publishedAt: "2026-12-02T11:00:00.000Z",
    searchTraffic: "5.000+",
  });
  assert.equal(sources[1].signals[0].searchTraffic, null);
  assert.equal(requests.filter(([, method]) => method === "GET").length, 3);
});

test("recibo interrompido reaproveita a fotografia e um executor reiniciado reconhece a coleta persistida", async () => {
  const { monitor, restart, requests, receipts } = setup({
    failFirstReceipt: true,
    fetchFeed: () => new Response(rss("")),
  });
  await Promise.all([monitor.tick(), monitor.tick()]);
  const original = monitor.snapshot();
  assert.equal(receipts.size, 0);
  await monitor.tick();
  await restart().tick();
  assert.equal([...receipts.values()][0], original);
  assert.equal(requests.filter(([, method]) => method === "GET").length, 2);
  assert.equal(requests.filter(([, method]) => method === "POST").length, 2);
});

test("STOP preserva o estado sem consultar fontes nem criar recibo", async () => {
  const { monitor, requests } = setup({ play: false });
  await monitor.tick();
  assert.deepEqual(requests, []);
  assert.equal(monitor.snapshot(), null);
});

test("fonte com falha, XML inválido e leitura sem sinais permanecem distinguíveis por origem", async () => {
  for (const invalid of [
    new Response("<html/>"),
    new Response(rss("<item><title>Sem data</title></item>")),
    new Response("<rss><"),
    new Response("<!DOCTYPE rss><rss/>"),
    new Response("", { status: 503 }),
  ]) {
    const { monitor } = setup({
      fetchFeed: (url) =>
        url.hostname === "trends.google.com"
          ? invalid
          : new Response(
              rss(item("Slopaganda antiga", "antiga").replace("2026", "2024")),
            ),
    });
    await monitor.tick();
    assert.deepEqual(
      monitor.snapshot().sources.map((s) => s.status),
      ["UNAVAILABLE", "EMPTY"],
    );
  }
});

test("reinício antes do recibo entrega a fotografia de disco em STOP sem repetir as fontes", async (t) => {
  const dir = await mkdtemp(join(tmpdir(), "argos-trends-"));
  t.after(() => rm(dir, { recursive: true, force: true }));
  const options = {
    backendBaseUrl: "http://backend.example",
    snapshotPath: join(dir, "coleta.json"),
    automaticExecution: { allowsAutomaticExecution: async () => true },
    now: () => time,
    logger: { info() {}, warn() {}, error() {} },
    fetchFn: async (url, init) => {
      if (init.method === "HEAD") return new Response(null, { status: 404 });
      if (init.method === "POST") throw new Error("backend indisponível");
      return new Response(rss(item("Slopaganda no noticiário", "materia")));
    },
  };
  const original = createTrendMonitor(options);
  await original.tick();
  const requests = [];
  const resumed = createTrendMonitor({
    ...options,
    automaticExecution: { allowsAutomaticExecution: async () => false },
    fetchFn: async (url, init) => {
      requests.push(init.method);
      return new Response(null, { status: 204 });
    },
  });
  await resumed.tick();
  assert.deepEqual(requests, ["POST"]);
  assert.equal(
    resumed.snapshot().sources[1].signals[0].headline,
    "Slopaganda no noticiário",
  );
  assert.deepEqual(resumed.snapshot(), original.snapshot());
});
