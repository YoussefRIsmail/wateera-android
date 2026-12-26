# Wateera Push Relay (Cloudflare Worker + KV — Zero Cost)

## Deployment Steps
1. Install Wrangler CLI: `npm install -g wrangler`
2. Login: `wrangler login`
3. Create KV namespace: `wrangler kv namespace create WATEERA_DEVICES`
4. Paste the returned namespace `id` into `wrangler.toml`.
5. Add your Firebase Service Account secret:
   ```bash
   wrangler secret put FIREBASE_SERVICE_ACCOUNT_JSON
   ```
6. Deploy:
   ```bash
   wrangler deploy
   ```
7. Copy the Worker URL (e.g. `https://wateera-push-relay.<subdomain>.workers.dev`) into GitHub Secret **`WATEERA_PUSH_RELAY_URL`**.
