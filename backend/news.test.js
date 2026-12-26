import test from "node:test";
import assert from "node:assert/strict";
import { headlines, feeds } from "./news.js";

const item = (url, date = "Sat, 26 Dec 2026 09:07:29 +0545") =>
  `<item><title><![CDATA[ नेपाल समाचार ]]></title><link> ${url} </link><pubDate>${date}</pubDate></item>`;
const rss = items => `<rss><channel>${items.join("")}</channel></rss>`;

test("Nepali CDATA titles and Nepal time survive RSS parsing", () => {
  const url = "https://www.setopati.com/blog/123";
  assert.deepEqual(headlines(rss([item(url)]), feeds[1]), [
    { title: "नेपाल समाचार", url, published: Date.UTC(2026, 11, 26, 3, 22, 29) }
  ]);
});

test("rejects invalid dates, external hosts and non-HTTPS links", () => {
  const url = "https://www.onlinekhabar.com/news";
  assert.deepEqual(headlines(rss([
    item(url, "bad-date"), item("http://www.onlinekhabar.com/news"),
    item("https://www.onlinekhabar.com.invalid/news"), item("javascript:void(0)")
  ]), feeds[0]), []);
  assert.throws(() => headlines("<!DOCTYPE rss><rss/>", feeds[0]));
});

test("caps articles per source", () => {
  const xml = rss(Array.from({length: 25}, (_, i) => item("https://www.setopati.com/" + i)));
  assert.equal(headlines(xml, feeds[1]).length, 15);
});
