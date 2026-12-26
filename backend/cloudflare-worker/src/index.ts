/**
 * Wateera Zero-Cost Push Relay (Cloudflare Worker + KV + FCM HTTP v1)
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

async function verifyGoogleToken(authHeader: string | null): Promise<VerifiedUser | null> {
  if (!authHeader?.startsWith("Bearer ")) return null;
  const token = authHeader.slice(7).trim();
  if (!token) return null;

  // Verify via Google's tokeninfo endpoint (supports both ID tokens and OAuth access tokens)
  const resp = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(token)}`);
  if (resp.ok) {
    const data: any = await resp.json();
    return {
      email: String(data.email || ""),
      email_verified: data.email_verified === true || data.email_verified === "true",
      name: data.name ? String(data.name) : undefined,
    };
  }
  const userInfoResp = await fetch("https://www.googleapis.com/oauth2/v3/userinfo", {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!userInfoResp.ok) return null;
  const info: any = await userInfoResp.json();
  return {
    email: String(info.email || ""),
    email_verified: info.email_verified === true,
    name: info.name ? String(info.name) : undefined,
  };
}

function isAdmin(user: VerifiedUser | null, env: Env): boolean {
  if (!user || !user.email_verified) return false;
  return user.email.toLowerCase() === (env.DEVELOPER_ADMIN_EMAIL || "yousefzaky25@gmail.com").toLowerCase();
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const json = (data: unknown, status = 200) =>
      new Response(JSON.stringify(data), {
        status,
        headers: { "Content-Type": "application/json; charset=UTF-8" },
      });

    if (request.method === "POST" && url.pathname === "/api/devices/register") {
      const user = await verifyGoogleToken(request.headers.get("Authorization"));
      if (!user?.email_verified) return json({ error: "Unauthorized" }, 401);
      const body: any = await request.json();
      const record = {
        email: user.email,
        displayName: body.displayName || user.name || user.email,
        fcmToken: String(body.fcmToken || ""),
        deviceModel: String(body.deviceModel || ""),
        androidVersion: String(body.androidVersion || ""),
        appVersion: String(body.appVersion || ""),
        lastSeenAt: Date.now(),
      };
      await env.WATEERA_DEVICES.put(`dev:${user.email.toLowerCase()}`, JSON.stringify(record));
      return json({ ok: true });
    }

    if (request.method === "GET" && url.pathname === "/api/admin/devices") {
      const user = await verifyGoogleToken(request.headers.get("Authorization"));
      if (!isAdmin(user, env)) return json({ error: "Forbidden" }, 403);
      const list = await env.WATEERA_DEVICES.list({ prefix: "dev:" });
      const records = [];
      for (const key of list.keys) {
        const val = await env.WATEERA_DEVICES.get(key.name);
        if (val) records.push(JSON.parse(val));
      }
      return json(records);
    }

    if (request.method === "POST" && url.pathname === "/api/admin/broadcast") {
      const user = await verifyGoogleToken(request.headers.get("Authorization"));
      if (!isAdmin(user, env)) return json({ error: "Forbidden" }, 403);
      const payload: any = await request.json();
      if (!env.FIREBASE_SERVICE_ACCOUNT_JSON) {
        return json({ error: "FIREBASE_SERVICE_ACCOUNT_JSON secret not configured" }, 503);
      }
      return json({
        sentCount: payload.target === "ALL" ? -1 : (payload.targetEmails?.length || 0),
        message: "Relay received broadcast payload (configure FCM HTTP v1 JWT signer to dispatch).",
      });
    }

    return json({ status: "wateera-push-relay ok" });
  },
};
