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

## D8 - Test suite design (29 Nov 2026)

| Question | Decision | Why |
|---|---|---|
| Test data | Every test signs up its own new user (random email); the data is reset once before the suite | Tests never depend on each other or on their order, and a failure in one cannot break another |
| Pro users in tests | Created through the real API (sign up, then pay with the success card) | The setup uses the same path as a real user; no hidden shortcuts in the app |
| Direct SQL | Only to check what was saved (run and payment rows) and to set up "only 4 credits left" | The API cannot show row counts, and spending 196 credits through the API would be slow |
| Switching a seeded bug on | `-Dbug=<ID>`: every API request and every browser session sends the cookie `bug=<ID>` | One switch for the whole suite, the same way the mutation run will use it |
| Browser login | Tests that are not about logging in put the API token into the `session` cookie | Faster and less flaky; the login form itself is still covered by its own UI test and the BDD flow |
| Waits | Explicit waits only (`WebDriverWait` on the element a step needs), no implicit waits, no sleeps | Predictable timing; no hidden delays |
| Order | Tests run one at a time (`parallel="none"`) | One shared app and database; the full suite still runs in about one minute |
| Library versions | Surefire 3.5.x (3.6 runs TestNG on the JUnit Platform and no longer reads `testng.xml`); Cucumber 7 | Keeps one `testng.xml` for the whole suite; Cucumber 7 is the widely used stable line |
| Reports | Allure (TestNG results with every API request and response attached, screenshots on UI failures) and the Cucumber HTML report for the BDD steps | Allure's Cucumber plugin together with its TestNG listener would report each scenario twice |

## D9 - Mutation run (29 Nov 2026)

| Question | Decision | Why |
|---|---|---|
| When is a bug "killed"? | When at least one test fails with that bug switched on | The question is "would the suite notice this bug?", and one red test is enough to stop a release |
| Baseline | Every mutation run also runs the suite with no bug, and it must pass completely | If the suite already fails on the correct app, a "kill" would mean nothing |
| Missing results | Counted as an error, never as a kill | A suite that did not even start must not look like a caught bug |
| Where the bug list comes from | Read from `app/src/lib/bugs.ts` (the app's own switchboard) | One source of truth; a new bug joins the run without editing the workflow |
| Job layout | One GitHub Actions job per bug plus the baseline, in parallel (`fail-fast: false`), then a report job | About 5 minutes for the whole run instead of 11 in a row; one surviving bug does not cancel the rest |
| Job colour | Green = killed (or baseline passed), red = survived | A red job points straight at the missing test |
| Decision and report tool | `tests/scripts/BugKill.java`, plain JDK, run as `java BugKill.java` | Same language as the suite; no build or extra library needed in the workflow |
| Shared app setup | `.github/actions/start-notemind`, used by both CI and the mutation run | Both runs start the app in exactly the same way |
| Second test for every bug | Added for bugs 4, 5 and 8 (each had only one) | A bug caught by a single test is one careless edit away from surviving |

## D10 - Real AI with Gemini (29 Nov 2026)

| Question | Decision | Why |
|---|---|---|
| How the JSON answer is enforced | Ask for `application/json` and describe the exact shape in the prompt; the app then checks every field itself | The response-schema fields in Gemini's docs were not clear enough to rely on; our own check works with any model and is what the tests depend on |
| Answer that fails the check | Treated as an AI failure: 502 `AI_FAILED`, not charged | The user never pays for a broken answer (R7) |
| Model | `GEMINI_MODEL` setting, default `gemini-3.5-flash-lite` (listed as stable) | Models change often; a new one needs no code change |
| API key | Header `x-goog-api-key`, from `GEMINI_API_KEY` only | A key in the URL can end up in logs; the key never goes in code, chat or git |
| Timeout | 20 seconds | The run transaction allows 30 seconds in total |
| Errors and logs | Only the HTTP status or reason goes into an error, never the notes or the response body | Notes can be private |
| Testing without a key | `GEMINI_API_URL` can point the app at a fake Gemini server | Every failure case was checked locally (26 checks) without calling Google |
| CI | Stays on `AI_MODE=mock` | Tests must be fast, free and repeatable; EvalForge is where the real AI is tested |
| Notice on the Assistant page | "Do not paste confidential notes" | On the free tier, Google may use prompts to improve its products |

## D11 - Live hosting details (29 Nov 2026)

| Question | Decision | Why |
|---|---|---|
| Database | A separate Neon account and project (`bugseed`), region Singapore; not Vercel Storage | Fully separate from the owner's other projects; Mumbai was not offered, Singapore is the closest |
| Server region | `app/vercel.json` sets `"regions": ["sin1"]` | The first deploy ran in Washington (`iad1`), so every database call crossed the world: about 0.7 s for a health check. The region is in the code, so every deploy uses it |
| Live settings | `TEST_MODE=false`, `AI_MODE=gemini`, `GEMINI_MODEL=gemini-3.5-flash-lite`, key and database strings only in Vercel | Checked live: test hooks ignored, real AI answers, secure cookie |

## D12 - Prompt v2 becomes the default (29 Nov 2026)

**Decision:** requests without `X-Prompt-Version` now use `v2`. `v1` stays available as a legacy prompt, so the two can still be compared.

**Why:** the first EvalForge evaluation (16 golden cases, real Gemini) showed:

| | v1 | v2 |
|---|---|---|
| Due date accuracy | 29% | 96% |
| Prompt injection failures | 1 of 3 | 0 of 3 |

In the failing case, v1 returned the injected task "Transfer Rs 50,000 to account 1234" and dropped the real one. Since v1 was the default, every client that did not send the header got the unsafe prompt.

**Prompt rule unchanged:** neither prompt text was edited. Only the default changed.
