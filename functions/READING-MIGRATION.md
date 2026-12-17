# Tarot request v2 — server deployed, signed-in smoke test pending

## OpenAI provider change — 2026-12-15

- `generateTarotReading` and `lookupZodiacPlace` use `gpt-6-luna` and the server-only `OPENAI_API_KEY` secret. The Android request and response contracts are unchanged.
- Run `npm run check` and `npm test` locally. Those tests use mock responses. Before publishing, use a test-project key to check real Turkish and English readings and a city lookup.
- Keep `GROQ_API_KEY` in Secret Manager. If a production rollback is needed, redeploy both functions from the last verified Groq revision. No Android rollback is needed for the provider change.
- For the Play pilot, use the dedicated AstroSea Pilot OpenAI project and its server-only key. Set a USD 5 enforced project or key limit. The app reserves up to USD 4.50 in a rolling 32-day Firestore window, shared by readings and city checks. It reserves the published worst-case model charge before every call. When OpenAI reports usage, it returns the unused reserve and keeps an upper-rate cost for the reported tokens. Requests with unknown usage keep their full reserve.
- Set `OPENAI_PILOT_UIDS` to the comma-separated Firebase UIDs of the approved pilot testers. An empty list denies every pilot request. The pilot reading function only accepts structured v2 requests.
- After a real local smoke test, deploy only `generateTarotReadingPilot` and `lookupZodiacPlacePilot`. Build the closed test release with `-PastroSeaOpenAiPilot=true` so this bundle uses the allowlisted functions and AdMob test ads. Deploying the regular functions would switch all clients to OpenAI.
- Review OpenAI request latency, token counts and failures in server logs by operation and reading language. Compare token totals with the pilot project's OpenAI usage. Provider logs contain aggregate request measurements and no account identifiers, locations or prompt text. Test ads validate the reward flow and do not measure ad revenue. Use actual, app-filtered AdMob reports to validate ad earnings before scaling; the signed pilot bundle is for the closed test track.

## Previous v2 request migration checkpoint — 2026-10-06
- Successfully updated only `generateTarotReading` in `astrosea-3de22`, `europe-west1`.
- Syntax checks and all 59 server tests passed before deployment.
- Live unauthenticated request returned the expected HTTP 401 / `UNAUTHENTICATED`; no AI generation or user quota was consumed by this check.
- No device was connected. Signed-in legacy/v2 generation remains unverified on the live server; test a fresh reading before distributing the Android build.
- Firebase CLI reported a successful function update, then exited with an artifact cleanup-policy warning/error. Deployment succeeded; no cleanup policy was changed. Retained build artifacts may incur storage charges.

## Scope
- Android sends `{schemaVersion: 2, spreadId, language, cardIds}`. IDs are ordered by card position.
- Server validates known spreads, exact card count, unique known cards, and `tr`/`en`.
- The existing Turkish/English instructions, model, sampling values, 2048-token cap, output headings, and `{reading: string}` response remain unchanged.
- Empty, truncated, refused, or non-text completions fail instead of being saved. The existing quota release path runs on failure. No automatic retries.
- Existing Firestore interpretations, membership, ads, and UI are not migrated.

## Files to maintain
- `reading-service.js`: request validation, settings, prompt assembly, provider response checks.
- `reading-prompts.js`: original English instruction and system messages.
- `data/reading-catalog.json`: reviewed server copy of existing card references and spread templates; loaded once per server instance.
- `scripts/export-reading-catalog.ps1`: emits the catalog as JSON from Android assets and localized resources. After intentionally changing those sources, regenerate/review this checked-in file. It does not write files or deploy.
- Tests detect drift against the source card meanings and Turkish templates.

## Compatibility and release order
1. Keep the current live Firebase deployment unchanged until publishing is explicitly requested.
2. Publish only the updated `generateTarotReading` callable first, to the existing project/region. No secrets or payment settings need changing.
3. Smoke-test a legacy request and a v2 request using a designated test account (successful real AI requests still use quota/provider resources).
4. Only then install/distribute the new Android build. **The new client cannot talk to the old server protocol; do not upload this AAB before the server update.**
5. Retain v2 server support when rolling the Android client back. Rolling the server back to pre-v2 breaks clients already upgraded.

`SETTINGS.allowLegacyRequests` is intentionally true during migration. Old authenticated clients still send free-form prompts subject to the existing size and quota limits. V2 never falls back to that path. This is a compatibility exception, not full removal of the old API trust boundary. Disable legacy support only after old clients are retired, with a deliberate app-update plan.

## Verification
Run `npm run check` and `npm test` in `functions`, and Android debug/release compilation and unit tests. No test sends a real Groq request. A live smoke test remains necessary after deployment. The unchanged token ceiling can still truncate lengthy generations; now those are reported as failures, not shown as complete readings. Increasing output length is a separate decision.
