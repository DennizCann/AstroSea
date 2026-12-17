const { readFileSync } = require("node:fs");
const { join } = require("node:path");
const { gunzipSync } = require("node:zlib");
const { OPENAI_CHAT_URL, OPENAI_MODEL } = require("./openai-budget");

function placeKey(value) {
  return value.toLowerCase().normalize("NFKD")
    .replace(/\p{M}/gu, "").replace(/ı/g, "i").replace(/ß/g, "ss")
    .replace(/[^\p{L}\p{N}]+/gu, " ").trim();
}

// These abbreviated labels are also offered in the Android birth-place picker.
const pickerAliases = {
  TR: { hatay: "Antakya", kocaeli: "İzmit", sakarya: "Adapazarı" },
  DE: {
    frankfurt: "Frankfurt am Main", freiburg: "Freiburg im Breisgau",
    halle: "Halle (Saale)", mulheim: "Mülheim an der Ruhr",
    ludwigshafen: "Ludwigshafen am Rhein", offenbach: "Offenbach am Main",
    munih: "Munich",
  },
};

// Resolve existing picker labels that match multiple towns in the same country.
const pickerCityIds = {
  TR: { aydin: 322830, aksaray: 324496, karaman: 309527, igdir: 311665, karabuk: 744562, duzce: 747764 },
  DE: { essen: 2928810, munster: 2867543, oberhausen: 2860410, hagen: 2912621, hamm: 2911240 },
};

let directory;
function placeDirectory() {
  if (directory) return directory;
  const countries = JSON.parse(gunzipSync(readFileSync(join(__dirname, "data/zodiac-places.json.gz"))));
  const countryNames = new Map();
  const displayNames = ["en", "tr", "de"].map(locale => new Intl.DisplayNames(locale, { type: "region" }));
  for (const [code, country] of Object.entries(countries)) {
    for (const name of [code, country.name, ...displayNames.map(names => names.of(code))]) {
      countryNames.set(placeKey(name), code);
    }
  }
  countryNames.set("turkey", "TR");
  directory = { countries, countryNames };
  return directory;
}

function findPlace(data) {
  if (!data || Object.keys(data).length !== 2 ||
      !["city", "country"].every(key =>
        typeof data[key] === "string" && data[key].length <= 120 && data[key].trim())) {
    return null;
  }

  const { countries, countryNames } = placeDirectory();
  const countryCode = countryNames.get(placeKey(data.country));
  if (!countryCode) return null;
  const country = countries[countryCode];
  const inputKey = placeKey(data.city);
  const pickerName = pickerAliases[countryCode]?.[inputKey];
  const cityKey = typeof pickerName === "string" ? placeKey(pickerName) : inputKey;
  if (!cityKey) return null;

  const exact = [];
  const aliases = [];
  for (const city of country.cities) {
    if (placeKey(city[1]) === cityKey) exact.push(city);
    else if (city[5].includes(cityKey)) aliases.push(city);
  }
  const preferredId = pickerCityIds[countryCode]?.[inputKey];
  const preferred = exact.find(city => city[0] === preferredId);
  const matches = preferred ? [preferred] : exact.length ? exact : aliases;
  if (matches.length !== 1) return null;

  const [id, city, latitude, longitude, zone] = matches[0];
  return { id, city, country: country.name, latitude, longitude, zone };
}

const schema = {
  type: "object",
  properties: {
    latitude: { type: "number" },
    longitude: { type: "number" },
    zone: { type: "string" },
  },
  required: ["latitude", "longitude", "zone"],
  additionalProperties: false,
};

function zoneId(zone) {
  try {
    return new Intl.DateTimeFormat("en", { timeZone: zone }).resolvedOptions().timeZone;
  } catch {
    return null;
  }
}

function matchesReference(answer, reference) {
  if (!answer || typeof answer.zone !== "string" ||
      !Number.isFinite(answer.latitude) || Math.abs(answer.latitude) > 90 ||
      !Number.isFinite(answer.longitude) || Math.abs(answer.longitude) > 180 ||
      zoneId(answer.zone) !== zoneId(reference.zone)) return false;

  // Compare on the globe so the tolerance behaves consistently at high latitude.
  const radians = Math.PI / 180;
  const haversine = Math.sin((answer.latitude - reference.latitude) * radians / 2) ** 2 +
    Math.cos(answer.latitude * radians) * Math.cos(reference.latitude * radians) *
    Math.sin((answer.longitude - reference.longitude) * radians / 2) ** 2;
  return 2 * 6371 * Math.asin(Math.min(1, Math.sqrt(haversine))) <= 2;
}

async function requestCoordinates(place, apiKey, fetchImpl) {
  const response = await fetchImpl(OPENAI_CHAT_URL, {
    method: "POST",
    headers: { Authorization: "Bearer " + apiKey, "Content-Type": "application/json" },
    signal: AbortSignal.timeout(8000),
    body: JSON.stringify({
      model: OPENAI_MODEL,
      service_tier: "default",
      reasoning_effort: "none",
      store: false,
      max_completion_tokens: 512,
      messages: [
        { role: "system", content: "Give the public city center latitude and longitude in decimal degrees, with its IANA time zone ID." },
        { role: "user", content: JSON.stringify({ city: place.city, country: place.country }) },
      ],
      response_format: {
        type: "json_schema",
        json_schema: { name: "city_coordinates", strict: true, schema },
      },
    }),
  }, { operation: "zodiac-place" });
  if (!response.ok) return null;
  const body = await response.json();
  const choice = body?.choices?.[0];
  const message = choice?.message;
  if (choice?.finish_reason !== "stop" || message?.refusal || typeof message?.content !== "string") return null;
  return JSON.parse(message.content);
}

function createZodiacPlaceService({ fetchImpl = fetch } = {}) {
  const cache = new Map();

  async function resolve(place, apiKey) {
    const reference = { latitude: place.latitude, longitude: place.longitude, zone: place.zone };
    try {
      const answer = await requestCoordinates(place, apiKey, fetchImpl);
      if (matchesReference(answer, reference)) {
        return { ...reference, latitude: answer.latitude, longitude: answer.longitude };
      }
    } catch {
      // The public reference is also usable when OpenAI is unavailable.
    }
    return reference;
  }

  function lookup(data, apiKey) {
    const place = findPlace(data);
    if (!place) return null;
    const cached = cache.get(place.id);
    if (cached && cached.expires > Date.now()) return cached.result;
    if (cache.size >= 512) cache.delete(cache.keys().next().value);
    const result = resolve(place, apiKey);
    cache.set(place.id, { expires: Date.now() + 60 * 60 * 1000, result });
    return result;
  }

  return { lookup };
}

module.exports = { createZodiacPlaceService, findPlace, placeKey };
