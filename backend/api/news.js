import { MongoClient } from "mongodb";
import { feeds, fetchHeadlines } from "../news.js";

let client;
let pending;
const freshFor = 5 * 60 * 1000;

async function loadNews() {
  let collection, previous = [];
  try {
    client ??= new MongoClient(process.env.MONGODB_URI, {
      maxPoolSize: 3, serverSelectionTimeoutMS: 3500, socketTimeoutMS: 4000
    });
    collection = client.db("mitisutra").collection("rss_cache");
    previous = await collection.find({ _id: { $in: feeds } }).toArray();
  } catch {
    collection = null;
    console.warn("News cache unavailable");
  }

  const results = await Promise.all(feeds.map(async host => {
    const cached = previous.find(row => row._id === host);
    const age = cached ? Date.now() - cached.updated : Infinity;
    if (age < freshFor) return { ...cached, status: "hit" };
    let articles;
    try {
      articles = await fetchHeadlines(host);
    } catch {
      return age < 86400000 ? { ...cached, status: "stale" } : { articles: [], status: "miss" };
    }
    const row = { articles, updated: Date.now() };
    if (collection) {
      try {
        await collection.updateOne({ _id: host }, { $set: row }, { upsert: true });
        return { ...row, status: "stored" };
      } catch { console.warn("News cache write unavailable"); }
    }
    return { ...row, status: "uncached" };
  }));
  const articles = results.flatMap(row => row.articles).sort((a,b) => b.published - a.published);
  return { articles, partial: results.some(r => ["miss", "stale"].includes(r.status)),
    cache: results.map(r => r.status).join(",") };
}

export default async function handler(req, res) {
  if (req.method !== "GET") return res.status(405).end();
  pending ??= loadNews().finally(() => { pending = null; });
  const { articles, partial, cache } = await pending;
  if (!articles.length) return res.status(503).json({ articles: [] });
  res.setHeader("Cache-Control", "public, max-age=60, s-maxage=180, stale-while-revalidate=300");
  res.setHeader("X-News-Cache", cache);
  return res.json({ articles, partial });
}
