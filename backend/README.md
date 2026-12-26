# MitiSutra news

The Android News tab reads [GET /api/news](https://mitisutra-news.vercel.app/api/news). Each article has a title, an HTTPS publisher URL and a publication time in Unix milliseconds. The app displays Nepal time and opens publisher pages in a restricted in-app reader. The response sets `partial` when a source fails or uses stale data.

The Vercel project `mitisutra-news` deploys only this directory. Configure `MONGODB_URI` as a sensitive production environment variable. Use a database account limited to the required reads and upserts in `mitisutra.rss_cache`. Rotate exposed credentials in Atlas, update the production variable, then redeploy. Keep credentials out of Gradle, Android resources and source control.

The function refreshes [Onlinekhabar](https://www.onlinekhabar.com/feed) and [Setopati](https://www.setopati.com/feed) on demand after five minutes. Each source has one MongoDB document. The CDN can serve cached responses for three minutes with stale revalidation. If a publisher fails, its last saved headlines are eligible for up to 24 hours. A database outage falls back to direct RSS fetches. No personal events, location or device identifiers are sent by the app to this API.

Run `npm ci` and `node news.test.js` from this directory. Check production with `curl -i https://mitisutra-news.vercel.app/api/news`. The X-News-Cache header reports the status for Onlinekhabar followed by Setopati. A CDN hit repeats the original function response headers.
