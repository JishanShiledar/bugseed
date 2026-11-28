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
