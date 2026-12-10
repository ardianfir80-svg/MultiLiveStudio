import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

test("health endpoint reports scaffold service", async () => {
  const response = await worker.fetch(new Request("https://example.test/health"), {});
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.ok, true);
  assert.equal(body.mode, "scaffold");
});

test("readiness verifies an actual D1 query and keeps OAuth disabled", async () => {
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
