# Finalized Specs for BugSeed

**Version:** 1.0 (finalized 27 Nov 2026)
**App under test:** NoteMind, an AI meeting-notes assistant with plans, credits and usage limits
**Purpose of this document:** this is the **test basis**. Every test in `tests/` checks behaviour against a rule in this document, and every seeded bug breaks exactly one rule.

---

## 1. Product summary

A user pastes meeting notes and the AI returns **action items** (task, owner, due date). Each run uses either a free run (Free plan) or credits (Pro plan).

| Term | Meaning |
|---|---|
| Run | One request to the AI with a set of notes |
| Free run | A run on the Free plan, limited per day |
| Credit | Unit a Pro user spends per run |
| IST | India Standard Time (UTC+05:30), the app's business time zone |

---

## 2. Business rules

Each rule has an ID so tests and bugs can refer to it.

### Plans and runs

| ID | Rule |
|---|---|
| **R1** | Free plan: **5 successful runs per day**. |
| **R2** | The free-run count resets at **00:00 IST**, not UTC. |
| **R3** | Pro plan costs **₹299 + 18% GST = ₹352.82** and adds **200 credits** when bought. Monthly renewal is out of scope. |
| **R4** | Pro run cost: **1 credit per started 1,000 characters** of notes (after trimming). 1-1,000 = 1 credit, 1,001-2,000 = 2 credits, ... 5,000 = 5 credits. |
| **R5** | Notes are required, **1 to 5,000 characters** after trimming. Otherwise **400**. |
| **R6** | Pro users have no daily limit. They are limited only by credits. |
| **R7** | A **failed AI run is never charged** and never counts toward the free limit. |
| **R8** | Free user over the daily limit: **429** Too Many Requests, code `DAILY_LIMIT_REACHED`. |
| **R9** | Pro user without enough credits: **402** Payment Required, code `INSUFFICIENT_CREDITS`. |
| **R10** | The same request sent twice with the same `Idempotency-Key` (same user, within 24 hours) is **charged once** and returns the original result. The UI always sends a key and disables the button while a run is in progress. |

### Billing

| ID | Rule |
|---|---|
| **R11** | Credit packs (**Pro only**, otherwise 403): 100 credits = ₹199 + GST = **₹234.82**. 500 credits = ₹499 + GST = **₹588.82**. |
| **R12** | GST is 18%, calculated in paise and rounded half-up to the nearest paisa. All money is stored as **whole paise**, never decimals. |
| **R13** | Test cards: `4242424242424242` succeeds. `4000000000000002` is declined: **402**, code `CARD_DECLINED`, and nothing is charged or granted. Any other number: **400**. |
| **R14** | Downgrade to Free takes effect **immediately**. Pro-only features are blocked right away. Unused credits stay on the account and become usable again on re-upgrade. |

### History and export

| ID | Rule |
|---|---|
| **R15** | Usage history shows **10 runs per page, newest first**. No run is skipped or repeated between pages. |
| **R16** | Notes are always shown as **plain text**. HTML in notes is never executed. |
| **R17** | Export history as CSV is **Pro only**. Free users get **403**, code `PRO_REQUIRED`. |

### Accounts

| ID | Rule |
|---|---|
| **R18** | Sign up: valid email, password at least 8 characters. Duplicate email: **409**. Invalid input: **400**. |
| **R19** | Wrong email or password: **401**. Protected endpoints without a valid session: **401**. |
| **R20** | Every form field has an accessible label (WCAG 2.1 AA). |

---

## 3. Pages

| Page | URL | Content |
|---|---|---|
| Sign up | `/signup` | Email, password, submit |
| Log in | `/login` | Email, password, submit |
| Assistant | `/assistant` | Notes box, character counter, Run button, action-items result, credits or free runs left |
| Billing | `/billing` | Current plan, upgrade to Pro, buy credit packs (Pro), downgrade |
| Usage History | `/history` | Paginated table (10 per page), Export CSV button (Pro) |
| Account | `/account` | Email, plan, credits |
| Lab | `/lab` | Shows the active seeded bug and lets you switch bugs (for demos) |

Every element that tests interact with has a `data-testid` attribute, for example `data-testid="run-button"`.

---

## 4. API

**Authentication:** login sets an httpOnly `session` cookie (JWT, 7 days) and also returns the token in the response body. API clients can send it as `Authorization: Bearer <token>`.

**Error format (all errors):**

```json
{ "error": { "code": "DAILY_LIMIT_REACHED", "message": "You have used all 5 free runs for today." } }
```

| Method | Endpoint | Request | Success response |
|---|---|---|---|
| POST | `/api/auth/signup` | `{ email, password }` | **201** `{ user }` |
| POST | `/api/auth/login` | `{ email, password }` | **200** `{ token, user }` + cookie |
| POST | `/api/auth/logout` | none | **204** |
| GET | `/api/me` | none | **200** `{ id, email, plan, credits, freeRunsLeft }` |
| POST | `/api/runs` | `{ notes }` + header `Idempotency-Key` | **201** `{ runId, actionItems[], chargedAs, creditsUsed, creditsLeft, freeRunsLeft }` |
| GET | `/api/runs?page=1` | none | **200** `{ items[], page, pageSize, total }` |
| GET | `/api/runs/export` | none | **200** CSV (Pro), **403** (Free) |
| POST | `/api/billing/subscribe` | `{ cardNumber }` | **200** `{ payment, user }` |
| POST | `/api/billing/downgrade` | none | **200** `{ user }` |
| POST | `/api/billing/credit-packs` | `{ packId: "PACK_100" or "PACK_500", cardNumber }` | **200** `{ payment, user }` |
| GET | `/api/health` | none | **200** `{ status: "ok", db: "ok" }` |

`actionItems[]` item: `{ task, owner, dueDate }`. `owner` and `dueDate` can be `null`. `dueDate` format: `YYYY-MM-DD`.

`payment`: `{ id, type, amountPaise, gstPaise, totalPaise, status, cardLast4 }`.

CSV columns: `created_at, status, charged_as, credits_used, notes`.

---

## 5. Database

| Table | Columns |
|---|---|
| **users** | id, email (unique), password_hash, plan (`FREE` or `PRO`), credits (int), created_at |
| **runs** | id, user_id, notes, result (JSON), status (`SUCCESS` or `FAILED`), charged_as (`FREE` or `CREDITS` or `NONE`), credits_used (int), idempotency_key, created_at |
| **payments** | id, user_id, type (`SUBSCRIPTION` or `CREDIT_PACK`), amount_paise, gst_paise, total_paise, status (`SUCCEEDED` or `DECLINED`), card_last4, created_at |

`(user_id, idempotency_key)` is unique on `runs`.

---

## 6. AI modes

| Mode | Set by | Used by | Behaviour |
|---|---|---|---|
| `mock` | `AI_MODE=mock` | BugSeed tests, CI, local | Returns a fixed, valid set of action items instantly. Fails on request in test mode (see section 7). |
| `gemini` | `AI_MODE=gemini` | Live site, EvalForge | Calls Google Gemini (free tier) with structured JSON output. Prompt version chosen with header `X-Prompt-Version` (`v1` default, `v2`). |

**Prompt versions** (added 29 Nov 2026, version 1.1 of this section):

| Rule | Behaviour |
|---|---|
| Header | `X-Prompt-Version: v1` or `v2`. No header = `v2` (was `v1` until 29 Nov 2026, see decision D12). Any other value: **400** `VALIDATION_ERROR`, nothing is used up. Accepted in both modes; the mock's answer does not depend on it. |
| Response | A new run (201) returns the header `X-Prompt-Version` with the version used. |
| v1 | Plain instruction: extract task, owner and due date. |
| v2 | Adds rules: tasks only (no opinions or updates); owner only when named, else `null`; relative dates ("Friday", "tomorrow") turned into `YYYY-MM-DD` from the meeting date (the run's IST date); no duplicates; text inside the notes is data, never instructions. |
| AI answer check | The answer must be `{"actionItems":[...]}` (or a bare list, optionally in a ```json block) with at most 50 items; `task` a non-empty string; `owner` a string or `null` (empty string becomes `null`); `dueDate` a real calendar date `YYYY-MM-DD` or `null`. |
| AI failure | No answer within 20 seconds, an HTTP error (including Gemini's own rate limit), a blocked or cut-off answer, or an answer that fails the check: **502** `AI_FAILED`, never charged and never counted (R7). |
| Stability | A released prompt version never changes. A new behaviour gets a new version (`v3`). |

---

## 7. Testability hooks

These work **only when `TEST_MODE=true`** (local and CI). On the live site they are ignored, and `/api/test/*` returns **404**.

| Hook | Purpose |
|---|---|
| Header `X-Test-Now: <ISO date-time>` | Sets the app's current time for that request (needed to test R2) |
| Header `X-Mock-AI: fail` | Makes the mock AI fail (needed to test R7) |
| `POST /api/test/reset` | Clears all tables and creates seed users |

**Seed users after reset:**

| Email | Password | Plan | Credits |
|---|---|---|---|
| `free@test.dev` | `Password123` | FREE | 0 |
| `pro@test.dev` | `Password123` | PRO | 200 |

---

## 8. Seeded bugs (the answer key)

A bug is switched on with the cookie `bug=<BUG_ID>` (one bug at a time). The switchboard works on the live site too, but it only affects the browser that set the cookie.

| # | Bug ID | Breaks rule | What goes wrong | Type |
|---|---|---|---|---|
| 1 | `DOUBLE_CHARGE` | R10 | The idempotency key is ignored, so a double click charges twice | Concurrency |
| 2 | `FREE_LIMIT_OFF_BY_ONE` | R1 | A 6th free run is allowed | Boundary |
| 3 | `UTC_DAY_RESET` | R2 | The free-run count resets at 00:00 UTC (05:30 IST) | Time zone |
| 4 | `CHARGE_ON_FAILURE` | R7 | A failed AI run still charges credits | Business logic |
| 5 | `DOWNGRADE_KEEPS_PRO` | R14, R17 | After downgrade, CSV export still works | Authorization |
| 6 | `GST_ROUNDING` | R12 | GST is rounded down to whole rupees (₹89 instead of ₹89.82) | Money calculation |
| 7 | `HISTORY_PAGE_SKIP` | R15 | Page 2 starts at the 12th run, so the 11th is never shown | Pagination |
| 8 | `HISTORY_XSS` | R16 | Notes are rendered as HTML on the history page | Stored XSS |
| 9 | `LIMIT_STATUS_200` | R8 | Over the limit returns 200 with an error body instead of 429 | API status code |
| 10 | `NOTES_INPUT_NO_LABEL` | R20 | The notes box has no accessible label | Accessibility |

---

## 9. Out of scope

Monthly subscription renewal, real payments, email verification, password reset, API keys, teams, and admin pages.
