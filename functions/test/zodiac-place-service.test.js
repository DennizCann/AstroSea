const { test } = require("node:test");
const assert = require("node:assert/strict");
const { createZodiacPlaceService, findPlace } = require("../zodiac-place-service");

function mockResponse(place) {
  return { ok: true, json: async () => ({ choices: [{ finish_reason: "stop", message: { content: JSON.stringify(place) } }] }) };
}

test("only canonical public place names reach OpenAI, and simultaneous lookups share a call", async () => {
  const requests = [];
  const answer = { latitude: 50.1155, longitude: 8.6842, zone: "Europe/Berlin" };
  const service = createZodiacPlaceService({
    fetchImpl: async (url, request) => {
      assert.equal(url, "https://api.openai.com/v1/chat/completions");
      assert.equal(request.headers.Authorization, "Bearer test-key");
      requests.push(JSON.parse(request.body));
      return mockResponse(answer);
    },
  });
  const input = { city: " Frankfurt ", country: "Almanya" };
  const first = service.lookup(input, "test-key");
  const second = service.lookup({ city: "Frankfurt am Main", country: "Germany" }, "test-key");
  assert.equal(first, second);
  assert.deepEqual(await first, answer);
  assert.equal(requests.length, 1);
  assert.equal(requests[0].model, "gpt-6-luna");
  assert.equal(requests[0].reasoning_effort, "none");
  assert.equal(requests[0].max_completion_tokens, 512);
  assert.equal(requests[0].store, false);
  assert.equal(requests[0].response_format.json_schema.strict, true);
  assert.deepEqual(JSON.parse(requests[0].messages[1].content), { city: "Frankfurt am Main", country: "Germany" });
});

test("rejects unknown places, extra profile fields, and ambiguous city names", () => {
  const service = createZodiacPlaceService({ fetchImpl: () => assert.fail("Unexpected provider call") });
  assert.equal(service.lookup({ city: "Test Person", country: "Türkiye" }, "test-key"), null);
  assert.equal(service.lookup({ city: "constructor", country: "Türkiye" }, "test-key"), null);
  assert.equal(service.lookup({ city: "Ankara", country: "Türkiye", birthTime: "10:15" }, "test-key"), null);
  assert.equal(service.lookup({ city: "Springfield", country: "United States" }, "test-key"), null);
});

test("recognizes existing picker labels and typed cities outside the picker", () => {
  assert.equal(findPlace({ city: "Kocaeli", country: "Türkiye" }).zone, "Europe/Istanbul");
  assert.equal(findPlace({ city: "Aydın", country: "Türkiye" }).id, 322830);
  assert.equal(findPlace({ city: "Münster", country: "Almanya" }).id, 2867543);
  assert.equal(findPlace({ city: "Lyon", country: "Fransa" }).zone, "Europe/Paris");
});

test("uses public reference when the provider returns the wrong coordinates or time zone, or is unavailable", async () => {
  const input = { city: "Frankfurt", country: "Almanya" };
  const reference = findPlace(input);
  const expected = { latitude: reference.latitude, longitude: reference.longitude, zone: reference.zone };
  for (const fetchImpl of [
    async () => mockResponse({ latitude: 52.5, longitude: 13.4, zone: "Europe/Berlin" }),
    async () => mockResponse({ ...expected, zone: "Europe/Istanbul" }),
    async () => ({ ok: false, status: 429 }),
    async () => ({ ok: true, json: async () => ({ choices: [{ finish_reason: "length", message: { content: JSON.stringify({ ...expected, latitude: expected.latitude + 0.001 }) } }] }) }),
    async () => { throw new Error("Network failure"); },
  ]) {
    const service = createZodiacPlaceService({ fetchImpl });
    assert.deepEqual(await service.lookup(input, "test-key"), expected);
  }
});
