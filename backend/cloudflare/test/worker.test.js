import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

test("health endpoint reports scaffold service", async () => {
  const response = await worker.fetch(new Request("https://example.test/health"), {});
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.ok, true);
  assert.equal(body.mode, "oauth");
});

test("readiness verifies D1 and reports TikTok OAuth configuration", async () => {
  let sql = "";
  const env = {
    DB: {
      prepare(query) {
        sql = query;
        return { first: async () => ({ ok: 1 }) };
      },
    },
  };
  const response = await worker.fetch(new Request("https://example.test/api/v1/readiness"), env);
  const body = await response.json();
  assert.equal(response.status, 200);
  assert.equal(sql, "SELECT 1 AS ok");
  assert.equal(body.database, "connected");
  assert.equal(body.youtubeOAuth, "not_implemented");
  assert.equal(body.tiktokOAuth, "missing_credentials");
  assert.equal(body.liveCreation, "disabled");
});

test("readiness reports missing D1 binding as degraded", async () => {
  const response = await worker.fetch(new Request("https://example.test/api/v1/readiness"), {});
  const body = await response.json();
  assert.equal(response.status, 503);
  assert.equal(body.backend, "degraded");
  assert.equal(body.database, "not_configured");
});

test("readiness reports D1 query failures without leaking database errors", async () => {
  const env = {
    DB: {
      prepare() {
        return { first: async () => { throw new Error("private database detail"); } };
      },
    },
  };
  const response = await worker.fetch(new Request("https://example.test/api/v1/readiness"), env);
  const body = await response.json();
  assert.equal(response.status, 503);
  assert.equal(body.database, "unavailable");
  assert.equal(JSON.stringify(body).includes("private database detail"), false);
});

test("unimplemented API routes fail closed", async () => {
  const response = await worker.fetch(new Request("https://example.test/api/v1/youtube/live"), {});
  assert.equal(response.status, 501);
});

test("TikTok exchange rejects a redirect URI that does not match server configuration", async () => {
  const env = {
    DB: {},
    TIKTOK_CLIENT_KEY: "test-key",
    TIKTOK_CLIENT_SECRET: "test-secret",
    TIKTOK_REDIRECT_URI: "https://example.test/oauth/tiktok/callback",
    TOKEN_ENCRYPTION_KEY: "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
  };
  const response = await worker.fetch(new Request(
    "https://example.test/api/v1/oauth/tiktok/exchange",
    { method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ code: "one-time-code", code_verifier: "a".repeat(43),
        redirect_uri: "https://attacker.example/callback" }) },
  ), env);
  assert.equal(response.status, 400);
  assert.equal((await response.json()).error, "invalid_oauth_payload");
});

test("TikTok exchange fails closed if server secrets are missing", async () => {
  const response = await worker.fetch(new Request(
    "https://example.test/api/v1/oauth/tiktok/exchange",
    { method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ code: "one-time-code", code_verifier: "a".repeat(43),
        redirect_uri: "https://example.test/oauth/tiktok/callback" }) },
  ), {});
  assert.equal(response.status, 503);
  assert.equal((await response.json()).error, "integration_not_configured");
});
