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

test("readiness never claims OAuth is enabled", async () => {
  const response = await worker.fetch(new Request("https://example.test/api/v1/readiness"), {});
  const body = await response.json();
  assert.equal(body.youtubeOAuth, "not_implemented");
  assert.equal(body.liveCreation, "disabled");
});

test("unimplemented API routes fail closed", async () => {
  const response = await worker.fetch(new Request("https://example.test/api/v1/youtube/live"), {});
  assert.equal(response.status, 501);
});
