"use strict";

const { test } = require("node:test");
const assert = require("node:assert/strict");
const { OPENAI_CHAT_URL, OPENAI_MODEL, createBudgetedOpenAiFetch, requestReservation } = require("../openai-budget");

const dayMs = 24 * 60 * 60 * 1000;
const options = {
  body: JSON.stringify({
    model: OPENAI_MODEL, service_tier: "default", max_completion_tokens: 2048,
    messages: [{ role: "user", content: "Türkçe deneme" }],
  }),
};
const cost = requestReservation(OPENAI_CHAT_URL, options.body);

function harness({ limitNanos = cost, fetchImpl } = {}) {
  const state = { document: null, clock: Date.UTC(2026, 11, 17), calls: 0, log: null };
  let previous = Promise.resolve();
  const reference = {};
  const db = {
    collection: () => ({ doc: () => reference }),
    runTransaction(action) {
      const next = previous.then(() => action({
        get: async () => ({ exists: !!state.document, get: key => structuredClone(state.document[key]) }),
        set: (_ref, document) => { state.document = structuredClone(document); },
      }));
      previous = next.catch(() => {});
      return next;
    },
  };
  const request = createBudgetedOpenAiFetch({
    db,
    clock: () => state.clock,
    limitNanos,
    logger: { info: (_event, data) => { state.log = data; } },
    fetchImpl: async (_url, requestOptions) => {
      state.calls++;
      assert.equal(requestOptions.redirect, "error");
      if (fetchImpl) return fetchImpl();
      return Response.json({ usage: { prompt_tokens: 1500, completion_tokens: 800 } });
    },
  });
  return { request, state };
}

test("a shared reservation admits only one simultaneous provider request at the cap", async () => {
  const { request, state } = harness();
  const results = await Promise.allSettled([
    request(OPENAI_CHAT_URL, options, { operation: "tarot-reading", language: "tr" }),
    request(OPENAI_CHAT_URL, options),
  ]);
  assert.equal(results[0].status, "fulfilled");
  assert.equal(results[1].reason.code, "provider-budget-exhausted");
  assert.equal(state.calls, 1);
  assert.equal(state.log.promptTokens, 1500);
  assert.equal(state.log.completionTokens, 800);
  assert.equal(state.log.operation, "tarot-reading");
  assert.equal(state.log.language, "tr");
  assert.ok(state.log.latencyMs >= 0);
  assert.equal(state.document.days[0].nanos, 1500 * 275 + 800 * 825);
  assert.equal(state.log.coveredNanos, state.document.days[0].nanos);
});

test("reported usage releases only the unused part of the request reserve", async () => {
  const firstBill = 1500 * 275 + 800 * 825;
  const { request, state } = harness({ limitNanos: cost + firstBill });
  await request(OPENAI_CHAT_URL, options);
  await request(OPENAI_CHAT_URL, options);
  assert.equal(state.calls, 2);
  assert.equal(state.document.days[0].nanos, 2 * firstBill);
});

test("missing usage holds the full reserve until the rolling window expires", async () => {
  const { request, state } = harness({ fetchImpl: () => Response.json({ choices: [] }) });
  await request(OPENAI_CHAT_URL, options);
  await assert.rejects(request(OPENAI_CHAT_URL, options), { code: "provider-budget-exhausted" });
  assert.equal(state.document.days[0].nanos, cost);
});

test("a timed-out request retains its reserve across the calendar boundary", async () => {
  const { state, request } = harness({ fetchImpl: () => { throw new Error("timeout"); } });
  await assert.rejects(request(OPENAI_CHAT_URL, options, { operation: "zodiac-place" }), /timeout/);
  assert.equal(state.log.operation, "zodiac-place");
  assert.equal(state.log.status, null);
  assert.equal(state.log.errorCode, "network_error");
  state.clock += 31 * dayMs;
  await assert.rejects(request(OPENAI_CHAT_URL, options), { code: "provider-budget-exhausted" });
  state.clock += dayMs;
  await assert.rejects(request(OPENAI_CHAT_URL, options), /timeout/);
  assert.equal(state.calls, 2);
  assert.equal(state.document.days.length, 1);
});

test("the budget rejects a changed model, non-standard tier, or additional completions", async () => {
  const { request, state } = harness();
  for (const modification of [{ model: "other" }, { service_tier: "priority" }, { n: 2 }]) {
    const body = JSON.stringify({ ...JSON.parse(options.body), ...modification });
    await assert.rejects(request(OPENAI_CHAT_URL, { body }), { code: "unbudgeted-provider-request" });
  }
  assert.equal(state.calls, 0);
});
