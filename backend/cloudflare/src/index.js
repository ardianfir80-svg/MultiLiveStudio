const json = (data, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
    },
  });

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, service: "multi-live-studio-api", mode: "scaffold" });
    }

    if (request.method === "GET" && url.pathname === "/api/v1/readiness") {
      const hasGoogleClient = Boolean(env.GOOGLE_CLIENT_ID && env.GOOGLE_CLIENT_SECRET);
      const hasTokenEncryptionKey = Boolean(env.TOKEN_ENCRYPTION_KEY);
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
        tokenEncryption: hasTokenEncryptionKey ? "configured" : "missing",
        liveCreation: "disabled",
        note: "Readiness only. Account linking and live creation are not enabled in this scaffold.",
      }, ready ? 200 : 503);
    }

    if (url.pathname.startsWith("/api/")) {
      return json({ error: "not_implemented", message: "This API route is not enabled yet." }, 501);
    }

    return json({ error: "not_found" }, 404);
  },
};
