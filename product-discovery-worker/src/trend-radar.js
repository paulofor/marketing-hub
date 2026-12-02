import { readFile, rename, writeFile } from "node:fs/promises";
import { createHash } from "node:crypto";
import { XMLParser, XMLValidator } from "fast-xml-parser";

function monitoredSources(watchedTopics) {
  const topics = [
    ...new Set(
      watchedTopics
        .split(",")
        .map((topic) => topic.trim().toLocaleLowerCase("pt-BR")),
    ),
  ]
    .filter((topic) => /^[\p{L}\p{N}][\p{L}\p{N} -]{0,79}$/u.test(topic))
    .slice(0, 5);
  return [
    {
      key: "trending-br",
      kind: "SEARCH_TREND",
      label: "Buscas em alta no Brasil",
      url: "https://trends.google.com/trending/rss?geo=BR",
    },
    ...topics.map((topic) => {
      const query = new URLSearchParams({
        q: `"${topic}" when:30d`,
        hl: "pt-BR",
        gl: "BR",
        ceid: "BR:pt-419",
      });
      return {
        key: `news-${createHash("sha256").update(topic).digest("hex").slice(0, 16)}`,
        kind: "NEWS_COVERAGE",
        label: `Cobertura de ${topic}`,
        topic,
        url: `https://news.google.com/rss/search?${query}`,
      };
    }),
  ];
}
const MAX_RSS_BYTES = 512 * 1024;
const parser = new XMLParser({ parseTagValue: false, ignoreAttributes: true });
const list = (value) =>
  value == null ? [] : Array.isArray(value) ? value : [value];

function text(value, limit) {
  return typeof value === "string"
    ? value.trim().replace(/\s+/g, " ").slice(0, limit)
    : "";
}

function publicLink(value) {
  if (typeof value !== "string" || value.length > 2000) return null;
  try {
    const url = new URL(value);
    return url.protocol === "https:" && !url.username && !url.password
      ? url.href
      : null;
  } catch {
    return null;
  }
}

function signalFromItem(item, source, observedAt) {
  const title = text(item?.title, 400);
  const published = Date.parse(item?.pubDate);
  const age = observedAt.getTime() - published;
  if (
    !title ||
    !Number.isFinite(age) ||
    age < -300_000 ||
    age > 30 * 86_400_000
  )
    return null;
  const publishedAt = new Date(published).toISOString();
  if (source.topic) {
    const url = publicLink(item.link);
    const publisher = text(item.source, 140);
    if (
      !url ||
      !publisher ||
      !title.toLocaleLowerCase("pt-BR").includes(source.topic)
    )
      return null;
    return {
      topic: source.topic,
      headline: title,
      publisher,
      url,
      publishedAt,
      searchTraffic: null,
    };
  }
  const news = list(item["ht:news_item"]).find(
    (entry) =>
      publicLink(entry?.["ht:news_item_url"]) &&
      text(entry["ht:news_item_title"], 400) &&
      text(entry["ht:news_item_source"], 140),
  );
  return {
    topic: text(title, 191),
    headline: news ? text(news["ht:news_item_title"], 400) : title,
    publisher: news ? text(news["ht:news_item_source"], 140) : "Google Trends",
    url: news
      ? publicLink(news["ht:news_item_url"])
      : `https://trends.google.com/trends/explore?geo=BR&q=${encodeURIComponent(title)}`,
    publishedAt,
    searchTraffic: text(item["ht:approx_traffic"], 32) || null,
  };
}

async function readRss(response) {
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  const chunks = [];
  let size = 0;
  for await (const chunk of response.body) {
    size += chunk.length;
    if (size > MAX_RSS_BYTES) throw new Error("RSS acima do limite de leitura");
    chunks.push(chunk);
  }
  return Buffer.concat(chunks).toString("utf8");
}

async function collect(source, observedAt, fetchFn, logger) {
  const { key, kind, label, url } = source;
  const base = { key, kind, label, url };
  const operation = `[argos-trends] date=${observedAt.toISOString().slice(0, 10)} source=${key}`;
  try {
    logger.info(`${operation} GET ${url}`);
    const response = await fetchFn(url, {
      signal: AbortSignal.timeout(10000),
      redirect: "error",
    });
    const raw = await readRss(response);
    logger.info(`${operation} rss=${JSON.stringify(raw)}`);
    if (/<!DOCTYPE|<!ENTITY/i.test(raw) || XMLValidator.validate(raw) !== true)
      throw new Error("XML inválido");
    const channel = parser.parse(raw)?.rss?.channel;
    if (!channel || typeof channel !== "object")
      throw new Error("Canal RSS ausente");
    const items = list(channel.item);
    if (
      items.length &&
      !items.some(
        (item) =>
          text(item?.title, 400) &&
          Number.isFinite(Date.parse(item.pubDate)) &&
          (!source.topic || (publicLink(item.link) && text(item.source, 140))),
      )
    ) {
      throw new Error("Itens RSS sem título, data ou origem utilizável");
    }
    const signals = [];
    const seen = new Set();
    for (const item of items) {
      const signal = signalFromItem(item, source, observedAt);
      if (!signal) continue;
      const identity = source.topic
        ? signal.url
        : signal.topic.toLocaleLowerCase("pt-BR");
      if (seen.has(identity)) continue;
      seen.add(identity);
      signals.push(signal);
    }
    if (source.topic)
      signals.sort((a, b) => b.publishedAt.localeCompare(a.publishedAt));
    return {
      ...base,
      status: signals.length ? "OBSERVED" : "EMPTY",
      detail: signals.length
        ? null
        : "Nenhum item datado e aderente na janela de leitura.",
      signals: signals.slice(0, 10),
    };
  } catch (error) {
    logger.warn(`${operation} falha na coleta`, error);
    return {
      ...base,
      status: "UNAVAILABLE",
      detail: text(error.message, 240),
      signals: [],
    };
  }
}

/** Coleta sinais públicos em PLAY e reapresenta o mesmo resultado se faltar o recibo do backend. */
export function createTrendMonitor({
  backendBaseUrl,
  automaticExecution,
  fetchFn = fetch,
  logger = console,
  now = () => new Date(),
  watchedTopics = process.env.ARGOS_TREND_TOPICS ?? "slopaganda",
  snapshotPath = process.env.ARGOS_TREND_SNAPSHOT_PATH,
}) {
  const feeds = monitoredSources(watchedTopics);
  const collectionUrl = (date) =>
    `${backendBaseUrl}/api/internal/product-discovery/v1/trends/collections/${date}`;
  let snapshot = null;
  let confirmedDate = null;
  let running = false;
  let restored = false;

  async function restore() {
    if (!snapshotPath || restored) return;
    try {
      snapshot = JSON.parse(await readFile(snapshotPath, "utf8"));
    } catch (error) {
      if (error.code !== "ENOENT") throw error;
    }
    restored = true;
  }

  async function confirm() {
    const response = await fetchFn(collectionUrl(snapshot.collectionDate), {
      method: "POST",
      signal: AbortSignal.timeout(12000),
    });
    if (!response.ok)
      throw new Error(`Registro da coleta respondeu HTTP ${response.status}`);
    confirmedDate = snapshot.collectionDate;
    logger.info(`[argos-trends] coleta registrada date=${confirmedDate}`);
  }

  return {
    snapshot: () => snapshot,
    async tick() {
      if (running) return;
      running = true;
      try {
        await restore();
        if (snapshot && confirmedDate !== snapshot.collectionDate)
          await confirm();
        const observedAt = now();
        const collectionDate = observedAt.toISOString().slice(0, 10);
        if (
          confirmedDate === collectionDate ||
          !(await automaticExecution.allowsAutomaticExecution())
        )
          return;
        const receipt = await fetchFn(collectionUrl(collectionDate), {
          method: "HEAD",
          signal: AbortSignal.timeout(5000),
        });
        if (receipt.ok) {
          confirmedDate = collectionDate;
          return;
        }
        if (receipt.status !== 404)
          throw new Error(
            `Consulta do recibo respondeu HTTP ${receipt.status}`,
          );
        const sources = await Promise.all(
          feeds.map((source) => collect(source, observedAt, fetchFn, logger)),
        );
        const captured = {
          collectionDate,
          observedAt: observedAt.toISOString(),
          sources,
        };
        if (snapshotPath) {
          const tempPath = `${snapshotPath}.tmp`;
          await writeFile(tempPath, JSON.stringify(captured), { mode: 0o600 });
          await rename(tempPath, snapshotPath);
        }
        snapshot = captured;
        await confirm();
      } catch (error) {
        logger.error("[argos-trends] coleta ou registro pendente", error);
      } finally {
        running = false;
      }
    },
  };
}
