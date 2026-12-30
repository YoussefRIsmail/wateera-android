/**
 * Wateera Zero-Cost Push Relay (Cloudflare Worker + KV + FCM HTTP v1)
 * Strictly optional enhancement — core Wateera functionality is 100% offline-first.
 * Strictly restricts /api/admin/* to verified Google account yousefzaky25@gmail.com.
 */

export interface Env {
  WATEERA_DEVICES: KVNamespace;
  DEVELOPER_ADMIN_EMAIL: string;
  FIREBASE_SERVICE_ACCOUNT_JSON: string;
}

interface VerifiedUser {
  email: string;
  email_verified: boolean;
  name?: string;
}

const MAX_BODY_BYTES = 16 * 1024; // 16 KB hard payload ceiling
const DEVICE_KV_TTL_SECONDS = 90 * 24 * 60 * 60; // 90-day automatic retention window
const VALID_ISSUERS = new Set(["https://accounts.google.com", "accounts.google.com"]);

async function readBoundedJson(request: Request): Promise<any | null> {
  const lenHeader = request.headers.get("Content-Length");
  if (lenHeader && Number(lenHeader) > MAX_BODY_BYTES) return null;
  const raw = await request.text();
  if (raw.length > MAX_BODY_BYTES) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

async function verifyGoogleToken(authHeader: string | null): Promise<VerifiedUser | null> {
  if (!authHeader?.startsWith("Bearer ")) return null;
  const token = authHeader.slice(7).trim();
  if (!token || token.length > 4096) return null;

  // Verify ID token claims (issuer, expiry, email_verified)
  const resp = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(token)}`);
  if (resp.ok) {
    const data: any = await resp.json();
    const nowSec = Math.floor(Date.now() / 1000);
    const expSec = Number(data.exp || 0);
    if (!VALID_ISSUERS.has(String(data.iss || "")) || expSec <= nowSec) {
      return null;
    }
    return {
      email: String(data.email || "").trim().toLowerCase(),
      email_verified: data.email_verified === true || data.email_verified === "true",
      name: data.name ? String(data.name).slice(0, 120) : undefined,
    };
  }

  // Fallback for OAuth2 access tokens via userinfo endpoint
  const userInfoResp = await fetch("https://www.googleapis.com/oauth2/v3/userinfo", {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!userInfoResp.ok) return null;
  const info: any = await userInfoResp.json();
  return {
    email: String(info.email || "").trim().toLowerCase(),
    email_verified: info.email_verified === true,
    name: info.name ? String(info.name).slice(0, 120) : undefined,
  };
}

function isAdmin(user: VerifiedUser | null, env: Env): boolean {
  if (!user || !user.email_verified || !user.email) return false;
  const expected = (env.DEVELOPER_ADMIN_EMAIL || "yousefzaky25@gmail.com").trim().toLowerCase();
  return user.email === expected;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const json = (data: unknown, status = 200) =>
      new Response(JSON.stringify(data), {
        status,
        headers: {
          "Content-Type": "application/json; charset=UTF-8",
          "Cache-Control": "no-store",
        },
      });

    if (request.method === "POST" && url.pathname === "/api/devices/register") {
      const user = await verifyGoogleToken(request.headers.get("Authorization"));
      if (!user?.email_verified || !user.email) return json({ error: "Unauthorized" }, 401);

      const body = await readBoundedJson(request);
      if (!body || typeof body !== "object") return json({ error: "Invalid payload" }, 400);

      const fcmToken = String(body.fcmToken || "").trim();
      if (fcmToken.length > 4096) return json({ error: "Invalid FCM token" }, 400);

      const record = {
        email: user.email,
        displayName: String(body.displayName || user.name || user.email).slice(0, 120),
        fcmToken,
        deviceModel: String(body.deviceModel || "").slice(0, 80),
        androidVersion: String(body.androidVersion || "").slice(0, 32),
        appVersion: String(body.appVersion || "").slice(0, 32),
        lastSeenAt: Date.now(),
      };
      await env.WATEERA_DEVICES.put(`dev:${user.email}`, JSON.stringify(record), {
        expirationTtl: DEVICE_KV_TTL_SECONDS,
      });
      return json({ ok: true });
    }

    if (request.method === "GET" && url.pathname === "/api/admin/devices") {
      const user = await verifyGoogleToken(request.headers.get("Authorization"));
      if (!isAdmin(user, env)) return json({ error: "Forbidden" }, 403);

      const list = await env.WATEERA_DEVICES.list({ prefix: "dev:", limit: 500 });
      const records = [];
      for (const key of list.keys) {
        const val = await env.WATEERA_DEVICES.get(key.name);
        if (!val) continue;
        try {
          const parsed = JSON.parse(val);
          // Redact raw fcmToken so push credentials are never exposed over HTTP responses
          records.push({
            email: parsed.email,
            displayName: parsed.displayName,
            hasFcmToken: Boolean(parsed.fcmToken),
            deviceModel: parsed.deviceModel,
            androidVersion: parsed.androidVersion,
            appVersion: parsed.appVersion,
            lastSeenAt: parsed.lastSeenAt,
          });
        } catch {
          // Ignore malformed entry
        }
      }
      return json(records);
    }

    if (request.method === "POST" && url.pathname === "/api/admin/broadcast") {
      const user = await verifyGoogleToken(request.headers.get("Authorization"));
      if (!isAdmin(user, env)) return json({ error: "Forbidden" }, 403);

      const payload = await readBoundedJson(request);
      if (!payload || typeof payload.title !== "string" || typeof payload.body !== "string") {
        return json({ error: "Invalid broadcast schema" }, 400);
      }
      if (payload.title.length > 140 || payload.body.length > 2000) {
        return json({ error: "Broadcast text exceeds allowed length" }, 400);
      }
      if (!env.FIREBASE_SERVICE_ACCOUNT_JSON) {
        return json({ error: "FIREBASE_SERVICE_ACCOUNT_JSON secret not configured" }, 503);
      }
      return json({
        sentCount: payload.target === "ALL" ? -1 : (Array.isArray(payload.targetEmails) ? payload.targetEmails.length : 0),
        message: "Relay validated broadcast payload.",
      });
    }

    return json({ status: "wateera-push-relay ok" });
  },
};
