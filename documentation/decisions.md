# Decisions Log

Each decision records what was chosen and why. Newest decisions go at the bottom.

## D1 - Repository layout (27 Nov 2026)

**Decision:** Two repos. `bugseed` holds the NoteMind app (`app/`) and the Java test suite (`tests/`). `evalforge` is a separate repo that tests the NoteMind AI API over HTTP.

**Why:** The seeded bugs live in the app code, and the mutation run needs the app and the suite in one pipeline. EvalForge tests the AI as a black box, the way a QA team tests another team's service.

## D2 - Tech stack (27 Nov 2026)

| Area | Choice | Why |
|---|---|---|
| Framework | Next.js + TypeScript | Runs natively on Vercel; pages (Selenium) and REST API routes (REST Assured) in one project |
| Database | PostgreSQL via Prisma: Neon free tier (live), Docker Postgres (CI) | Credits and limits need real transactions (double-charge bug); tests can verify data with SQL; CI never touches live data |
| Login | Own email + password, JWT in an httpOnly cookie | API tests log in with one call; no third-party login page to automate; allows the downgrade/authorization bug |
| AI provider | Google Gemini free tier, plus a mock mode (`AI_MODE=mock`) | BugSeed tests the product around the AI with a fixed, fast, free mock that can also fail on request; EvalForge tests the real AI |
| Payments | Fake payment (test cards) | Enough to test billing logic and GST without Stripe |
| UI | Tailwind CSS, `data-testid` on every element tests use | Stable Selenium locators that do not break when styling changes |

**Cost:** free (Vercel Hobby, Neon free, Gemini free tier, GitHub Actions on public repos). Free-tier limits are re-checked during setup.

## D3 - Local database port (27 Nov 2026)

**Decision:** Local Postgres runs in Docker on port **5434** (`docker-compose.yml`).

**Why:** Port 5433 is already used by the Creovio database container on the same machine. A separate port keeps the two projects fully independent.

## D4 - Account API details not fixed by the spec (28 Nov 2026)

| Question | Decision | Why |
|---|---|---|
| `freeRunsLeft` for Pro users | `null` | Pro has no daily limit (R6); `0` would wrongly suggest "blocked" |
| Email case | Trimmed and lower-cased on sign up and log in | `Free@Test.dev` and `free@test.dev` are one account, so a duplicate in another case is still 409 |
| Login with a malformed body (not JSON, missing field) | **400** `VALIDATION_ERROR` | It is bad input, not wrong credentials; 401 is kept for R19 |
| Unknown email vs wrong password | Same **401** `INVALID_CREDENTIALS` and message | Does not reveal which emails have accounts |
| Logout without a session | **204** | The end state (logged out) is the same |
| Token for a deleted user (after `/api/test/reset`) | **401** | Every request loads the user from the database |
| Error codes so far | `VALIDATION_ERROR`, `INVALID_CREDENTIALS`, `UNAUTHORIZED`, `NOT_FOUND`, `EMAIL_TAKEN` | One list in `app/src/lib/errors.ts` |

## D5 - Runs API details (28 Nov 2026)

| Question | Decision | Why |
|---|---|---|
| How two requests from one user are kept apart | Each run is one transaction that starts with `SELECT ... FOR UPDATE` on the user's row | Requests from the same user wait for each other, so credits and the free limit are never counted twice. Simple to explain, no extra tables |
| Repeated `Idempotency-Key` within 24 hours | **201** with the original `runId` and action items, plus header `Idempotent-Replay: true`; nothing is charged | "Returns the original result" (R10); the header lets tests tell a replay from a new run |
| `Idempotency-Key` missing | Allowed; every request is a new run | The UI always sends one (R10); API clients may not |
| Key older than 24 hours | Treated as new; the old run's key is cleared | R10 only covers 24 hours, and `(user_id, idempotency_key)` must stay unique |
| Failed AI run | Saved as `FAILED` / `NONE` / 0 credits, **without** the key; answer **502** `AI_FAILED` | Never charged (R7); the user can retry with the same key |
| Order of checks | 401, then 400 (notes, `X-Test-Now`), then replay, then 429 / 402, then AI | Bad input is rejected before any limit is touched |
| History order | `created_at DESC, id DESC` | `id` breaks ties between runs with the same time, so no run is skipped or repeated (R15) |
| Bad `page` (0, -1, `abc`, 1.5) | **400** `VALIDATION_ERROR` | Clear error instead of a guess |
| Bad `X-Test-Now` value | **400** | A test with a typo fails loudly instead of using the real time |

## D6 - Hosting the live site (28 Nov 2026)

**Decision:** Vercel (existing account, Hobby plan) with a Neon Postgres database created from Vercel's Storage tab. Not Cloudflare D1.

**Why:**
- D1 is SQLite and is used from Cloudflare Workers. NoteMind needs Postgres row locks (`SELECT ... FOR UPDATE`) for credits and limits (D5), and local and CI already run Postgres.
- Creating Neon from inside Vercel needs no new account and fills in `DATABASE_URL` (pooled) and `DATABASE_URL_UNPOOLED` (direct) automatically.

**How:** Vercel project root `app/`, build command `npm run vercel-build` (applies migrations with `prisma migrate deploy`, then `next build`). `prisma generate` runs on install (`postinstall`). Live settings: `TEST_MODE=false`, `AI_MODE=mock` until the Gemini part, and a long random `JWT_SECRET`.

## D7 - Seeded bug details (28 Nov 2026)

| Bug | How it is planted |
|---|---|
| `DOWNGRADE_KEEPS_PRO` | Export checks "has ever paid for Pro" instead of the current plan |
| `CHARGE_ON_FAILURE` | Charges Pro credits on a failed run (Free runs have no credit cost) |
| `HISTORY_XSS` | Notes inserted with `dangerouslySetInnerHTML`. Note: a `<script>` tag inserted this way does not run in browsers, so tests should use an `<img src=x onerror=...>` payload or check that the notes text is shown exactly |
| `NOTES_INPUT_NO_LABEL` | Removes the label **and** the placeholder, because axe accepts a placeholder as an accessible name |
| Unknown bug id in the cookie | Ignored: the app stays correct |
