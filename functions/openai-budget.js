"use strict";

const OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions";
const OPENAI_MODEL = "gpt-6-luna";
const DAY_MS = 24 * 60 * 60 * 1000;
const USD_NANOS = 1_000_000_000;

// Standard GPT-6 Luna. These upper rates include long-context, cache-write
// and regional premiums. The input ceiling includes provider-side framing.
// https://developers.openai.com/api/docs/models/gpt-6-luna
const RESERVATION_LIMIT_NANOS = 4.5 * USD_NANOS;
const MAX_CONTEXT_TOKENS = 1_050_000;
const MAX_INPUT_NANOS_PER_TOKEN = 275;
const MAX_OUTPUT_NANOS_PER_TOKEN = 825;

function fail(code) {
  throw Object.assign(new Error(code), { code });
}

function requestReservation(url, body) {
  if (url !== OPENAI_CHAT_URL || typeof body !== "string") fail("unbudgeted-provider-request");
  const payload = JSON.parse(body);
  const outputCap = payload.max_completion_tokens;
  if (payload.model !== OPENAI_MODEL || payload.service_tier !== "default" ||
      !Number.isSafeInteger(outputCap) || outputCap < 1 || outputCap > 2048) {
    fail("unbudgeted-provider-request");
  }
  if (payload.n !== undefined || payload.tools !== undefined || payload.stream === true) {
    fail("unbudgeted-provider-request");
  }
  return MAX_CONTEXT_TOKENS * MAX_INPUT_NANOS_PER_TOKEN + outputCap * MAX_OUTPUT_NANOS_PER_TOKEN;
}

function coveredUsageNanos(usage, reservedNanos) {
  const input = usage?.prompt_tokens;
  const output = usage?.completion_tokens;
  if (!Number.isSafeInteger(input) || input < 1 || input > MAX_CONTEXT_TOKENS ||
      !Number.isSafeInteger(output) || output < 0 || output > 2048) return reservedNanos;
  const covered = input * MAX_INPUT_NANOS_PER_TOKEN + output * MAX_OUTPUT_NANOS_PER_TOKEN;
  return Math.min(covered, reservedNanos);
}

function createBudgetedOpenAiFetch({
  db, logger, fetchImpl = fetch, clock = Date.now, limitNanos = RESERVATION_LIMIT_NANOS,
}) {
  const reference = db.collection("serverUsage").doc("openAiBudget");

  return async function budgetedFetch(url, options, metrics) {
    const reservedNanos = requestReservation(url, options.body);
    const chargedDay = await db.runTransaction(async transaction => {
      const day = Math.floor(clock() / DAY_MS);
      const snapshot = await transaction.get(reference);
      const savedDays = snapshot.exists ? snapshot.get("days") : [];
      if (!Array.isArray(savedDays) || savedDays.some(bucket =>
        !Number.isSafeInteger(bucket.day) || !Number.isSafeInteger(bucket.nanos) || bucket.nanos < 0)) {
        fail("invalid-provider-budget");
      }
      // A rolling 32-day window covers any calendar month and requests near month-end.
      const days = savedDays.filter(bucket => bucket.day >= day - 31);
      const reserved = days.reduce((sum, bucket) => sum + bucket.nanos, 0);
      if (reserved + reservedNanos > limitNanos) fail("provider-budget-exhausted");

      const current = days.find(bucket => bucket.day === day);
      if (current) current.nanos += reservedNanos;
      else days.push({ day, nanos: reservedNanos });
      transaction.set(reference, { days });
      return day;
    });

    // Retain the full reserve when the provider does not report usage.
    // A timeout does not establish that the provider stopped processing.
    const startedAt = performance.now();
    const context = {
      operation: metrics?.operation === "zodiac-place" ? "zodiac-place" : "tarot-reading",
      language: ["tr", "en"].includes(metrics?.language) ? metrics.language : null,
      reservedNanos,
    };
    let response;
    try {
      response = await fetchImpl(url, { ...options, redirect: "error" });
    } catch (error) {
      logger.info("OpenAI request", {
        ...context,
        latencyMs: Math.round(performance.now() - startedAt),
        status: null,
        errorCode: options.signal?.aborted ? "timeout" : "network_error",
      });
      throw error;
    }
    const payload = await response.clone().json().catch(() => null);
    const usage = payload?.usage;
    const errorCode = payload?.error?.code;
    const coveredNanos = response.ok ? coveredUsageNanos(usage, reservedNanos) : reservedNanos;
    if (coveredNanos < reservedNanos) {
      try {
        await db.runTransaction(async transaction => {
          const current = await transaction.get(reference);
          const days = current.get("days");
          const today = days.find(bucket => bucket.day === chargedDay);
          if (!today || today.nanos < reservedNanos) fail("invalid-provider-budget");
          today.nanos -= reservedNanos - coveredNanos;
          transaction.set(reference, { days });
        });
      } catch {
        // Leave the worst case reserved if reconciliation cannot be verified.
        logger.warn("OpenAI budget reconciliation unavailable");
      }
    }
    logger.info("OpenAI request", {
      ...context,
      coveredNanos,
      latencyMs: Math.round(performance.now() - startedAt),
      status: response.status,
      promptTokens: Number.isSafeInteger(usage?.prompt_tokens) ? usage.prompt_tokens : null,
      completionTokens: Number.isSafeInteger(usage?.completion_tokens) ? usage.completion_tokens : null,
      cachedTokens: Number.isSafeInteger(usage?.prompt_tokens_details?.cached_tokens) ?
        usage.prompt_tokens_details.cached_tokens : null,
      errorCode: typeof errorCode === "string" && /^[a-z_]{1,64}$/.test(errorCode) ? errorCode : null,
    });
    return response;
  };
}

module.exports = { OPENAI_CHAT_URL, OPENAI_MODEL, createBudgetedOpenAiFetch, requestReservation };
