import { XMLParser } from "fast-xml-parser";

export const feeds = ["www.onlinekhabar.com", "www.setopati.com"];

export function headlines(xml, host) {
  if (/<!DOCTYPE/i.test(xml)) throw new Error("Unexpected XML declaration");
  const items = new XMLParser({ parseTagValue: false, htmlEntities: true }).parse(xml).rss?.channel?.item;
  const rows = [];
  for (const entry of [items ?? []].flat()) {
    let url;
    try { url = new URL(entry.link); } catch { continue; }
    const published = Date.parse(entry.pubDate);
    const title = typeof entry.title === "string" && entry.title.trim();
    if (url.origin !== "https://" + host || url.username || url.password ||
        !title || !Number.isFinite(published)) continue;
    rows.push({ title: title.slice(0, 400), url: url.href, published });
    if (rows.length === 15) break;
  }
  return rows;
}

export async function fetchHeadlines(host) {
  const response = await fetch("https://" + host + "/feed", {
    signal: AbortSignal.timeout(6500), redirect: "error",
    headers: { "User-Agent": "MitiSutra/1.0 RSS reader" }
  });
  if (!response.ok) throw new Error("Feed unavailable");
  const chunks = [];
  let size = 0;
  for await (const chunk of response.body) {
    size += chunk.length;
    if (size > 2000000) throw new Error("Feed too large");
    chunks.push(chunk);
  }
  const articles = headlines(Buffer.concat(chunks).toString("utf8"), host);
  if (!articles.length) throw new Error("No articles");
  return articles;
}
