import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

test("health endpoint identifies the API", async () => {
  const response = await worker.fetch(new Request("https://example.test/health"), {});
  assert.equal(response.status, 200);
  assert.equal((await response.json()).service, "multi-live-studio-api");
});

test("readiness reports configured D1 and TikTok integration", async () => {
  const env = {
    DB: { prepare: () => ({ first: async () => ({ ok: 1 }) }) },
    TIKTOK_CLIENT_KEY: "test-key",
    TIKTOK_CLIENT_SECRET: "test-secret",
    TIKTOK_REDIRECT_URI: "https://example.test/oauth/tiktok/callback",
    TOKEN_ENCRYPTION_KEY: "dGVzdA==",
  };
  const response = await worker.fetch(new Request("https://example.test/api/v1/readiness"), env);
  const body = await response.json();
  assert.equal(response.status, 200);
  assert.equal(body.database, "connected");
  assert.equal(body.tiktokOAuth, "configured");
  assert.equal(body.liveCreation, "disabled");
});

test("OAuth exchange fails closed when server credentials are missing", async () => {
  const response = await worker.fetch(new Request(
    "https://example.test/api/v1/oauth/tiktok/exchange",
    { method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ code: "one-time-code", code_verifier: "a".repeat(43),
        redirect_uri: "https://example.test/oauth/tiktok/callback" }) },
  ), {});
  assert.equal(response.status, 503);
  assert.equal((await response.json()).error, "integration_not_configured");
});

test("OAuth exchange rejects mismatched redirect URI", async () => {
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
