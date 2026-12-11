const json = (data, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
    },
  });

const decodeBase64 = (value) => Uint8Array.from(atob(value), (char) => char.charCodeAt(0));
const encodeBase64 = (value) => btoa(String.fromCharCode(...value));

async function encryptToken(value, encodedKey) {
  const rawKey = decodeBase64(encodedKey);
  if (rawKey.byteLength !== 32) throw new Error("invalid_encryption_key");
  const key = await crypto.subtle.importKey("raw", rawKey, { name: "AES-GCM" }, false, ["encrypt"]);
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ciphertext = new Uint8Array(await crypto.subtle.encrypt(
    { name: "AES-GCM", iv },
    key,
    new TextEncoder().encode(value),
  ));
  const combined = new Uint8Array(iv.length + ciphertext.length);
  combined.set(iv);
  combined.set(ciphertext, iv.length);
  return encodeBase64(combined);
}

async function exchangeTikTokCode(request, env) {
  if (!env.DB || !env.TIKTOK_CLIENT_KEY || !env.TIKTOK_CLIENT_SECRET ||
      !env.TIKTOK_REDIRECT_URI || !env.TOKEN_ENCRYPTION_KEY) {
    return json({ error: "integration_not_configured" }, 503);
  }

  let input;
  try {
    const length = Number(request.headers.get("content-length") || 0);
    if (length > 8192) return json({ error: "request_too_large" }, 413);
    input = await request.json();
  } catch {
    return json({ error: "invalid_json" }, 400);
  }

  const code = typeof input.code === "string" ? input.code.trim() : "";
  const verifier = typeof input.code_verifier === "string" ? input.code_verifier.trim() : "";
  const redirectUri = typeof input.redirect_uri === "string" ? input.redirect_uri.trim() : "";
  if (!code || code.length > 4096 || !verifier || verifier.length < 43 ||
      verifier.length > 128 || redirectUri !== env.TIKTOK_REDIRECT_URI) {
    return json({ error: "invalid_oauth_payload" }, 400);
  }

  const form = new URLSearchParams({
    client_key: env.TIKTOK_CLIENT_KEY,
    client_secret: env.TIKTOK_CLIENT_SECRET,
    code,
    grant_type: "authorization_code",
    redirect_uri: env.TIKTOK_REDIRECT_URI,
    code_verifier: verifier,
  });

  let tokenResponse;
  try {
    const response = await fetch("https://open.tiktokapis.com/v2/oauth/token/", {
      method: "POST",
      headers: { "content-type": "application/x-www-form-urlencoded" },
      body: form,
    });
    tokenResponse = await response.json();
    if (!response.ok || !tokenResponse.access_token || !tokenResponse.refresh_token ||
        !tokenResponse.open_id) {
      return json({ error: "provider_token_exchange_failed" }, 502);
    }
  } catch {
    return json({ error: "provider_unavailable" }, 502);
  }

  try {
    const access = await encryptToken(tokenResponse.access_token, env.TOKEN_ENCRYPTION_KEY);
    const refresh = await encryptToken(tokenResponse.refresh_token, env.TOKEN_ENCRYPTION_KEY);
    const now = Math.floor(Date.now() / 1000);
    const expiresAt = now + Number(tokenResponse.expires_in || 0);
    const refreshExpiresAt = now + Number(tokenResponse.refresh_expires_in || 0);
    const id = crypto.randomUUID();

    await env.DB.prepare(
      `INSERT INTO connected_accounts
       (id, provider, provider_subject, encrypted_access_token, encrypted_refresh_token,
        token_expires_at, refresh_token_expires_at, granted_scopes, created_at, updated_at)
       VALUES (?, 'tiktok', ?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT(provider, provider_subject) DO UPDATE SET
         encrypted_access_token = excluded.encrypted_access_token,
         encrypted_refresh_token = excluded.encrypted_refresh_token,
         token_expires_at = excluded.token_expires_at,
         refresh_token_expires_at = excluded.refresh_token_expires_at,
         granted_scopes = excluded.granted_scopes,
         updated_at = excluded.updated_at`,
    ).bind(
      id,
      tokenResponse.open_id,
      access,
      refresh,
      expiresAt,
      refreshExpiresAt,
      tokenResponse.scope || "",
      now,
      now,
    ).run();

    return json({
      connected: true,
      provider: "tiktok",
      open_id: tokenResponse.open_id,
      scope: tokenResponse.scope || "",
      expires_at: expiresAt,
      refresh_expires_at: refreshExpiresAt,
    });
  } catch {
    return json({ error: "secure_token_storage_failed" }, 503);
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, service: "multi-live-studio-api", mode: "oauth" });
    }

    if (request.method === "GET" && url.pathname === "/api/v1/readiness") {
      const hasGoogleClient = Boolean(env.GOOGLE_CLIENT_ID && env.GOOGLE_CLIENT_SECRET);
      const hasTokenEncryptionKey = Boolean(env.TOKEN_ENCRYPTION_KEY);
      const hasTikTokCredentials = Boolean(env.TIKTOK_CLIENT_KEY && env.TIKTOK_CLIENT_SECRET &&
        env.TIKTOK_REDIRECT_URI);
      let database = "not_configured";

      if (env.DB) {
        try {
          const result = await env.DB.prepare("SELECT 1 AS ok").first();
          database = result?.ok === 1 ? "connected" : "unavailable";
        } catch {
          database = "unavailable";
        }
      }

      const ready = database === "connected";
      return json({
        service: "multi-live-studio-api",
        backend: ready ? "available" : "degraded",
        database,
        youtubeOAuth: "not_implemented",
        googleCredentials: hasGoogleClient ? "configured" : "missing",
        tiktokOAuth: hasTikTokCredentials && hasTokenEncryptionKey ? "configured" : "missing_credentials",
        tokenEncryption: hasTokenEncryptionKey ? "configured" : "missing",
        liveCreation: "disabled",
        note: "TikTok account token exchange is available when secrets and D1 are configured. Live creation remains disabled.",
      }, ready ? 200 : 503);
    }

    if (request.method === "POST" && url.pathname === "/api/v1/oauth/tiktok/exchange") {
      return exchangeTikTokCode(request, env);
    }

    if (url.pathname.startsWith("/api/")) {
      return json({ error: "not_implemented", message: "This API route is not enabled yet." }, 501);
    }

    return json({ error: "not_found" }, 404);
  },
};
