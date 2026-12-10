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
      const hasDb = Boolean(env.DB);
      const hasGoogleClient = Boolean(env.GOOGLE_CLIENT_ID && env.GOOGLE_CLIENT_SECRET);
      const hasTokenEncryptionKey = Boolean(env.TOKEN_ENCRYPTION_KEY);
      return json({
        service: "multi-live-studio-api",
        backend: "available",
        database: hasDb ? "bound" : "not_configured",
        youtubeOAuth: "not_implemented",
        googleCredentials: hasGoogleClient ? "configured" : "missing",
        tokenEncryption: hasTokenEncryptionKey ? "configured" : "missing",
        liveCreation: "disabled",
        note: "Readiness only. Account linking and live creation are not enabled in this scaffold.",
      });
    }

    if (url.pathname.startsWith("/api/")) {
      return json({ error: "not_implemented", message: "This API route is not enabled yet." }, 501);
    }

    return json({ error: "not_found" }, 404);
  },
};
