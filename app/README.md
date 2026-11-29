# NoteMind

The app under test in [BugSeed](../README.md). Paste meeting notes and get the action items back (task, owner, due date). Free users get 5 runs a day; Pro users pay credits per run.

**Live:** [bugseed.vercel.app](https://bugseed.vercel.app). Hosted on Vercel (function region Singapore, set in `vercel.json`) with a Neon Postgres database in Singapore.

Every behaviour follows a rule in [the spec](../documentation/finalized-specs-for-bugseed.md) (R1 to R20).

## Run it

```bash
docker compose up -d          # from the repo root: Postgres on port 5434
cp .env.example .env
npm ci                        # also generates the Prisma client
npx prisma migrate deploy     # create the tables
npm run dev                   # http://localhost:3000 (or: npm run build && npm start)
```

## Settings (`.env`)

| Variable | Local / CI | Live site | Meaning |
|---|---|---|---|
| `DATABASE_URL` | local Docker Postgres | Neon (pooled) | Database for the app |
| `DATABASE_URL_UNPOOLED` | same as above | Neon (direct) | Used by migrations |
| `JWT_SECRET` | any text | long random value | Signs login tokens |
| `AI_MODE` | `mock` | `gemini` | `mock` returns a fixed answer instantly; `gemini` calls Google Gemini |
| `GEMINI_API_KEY` | empty | from Google AI Studio | Only for `gemini`. Never commit it |
| `GEMINI_MODEL` | empty | optional | Model id, default `gemini-3.5-flash-lite` |
| `GEMINI_API_URL` | empty | empty | Only to point the app at a fake Gemini server in tests |
| `TEST_MODE` | `true` | `false` | Turns the test hooks on or off |

## Pages

| URL | What |
|---|---|
| `/signup`, `/login` | Create an account, log in |
| `/assistant` | Notes box, character counter, Run, action items, free runs or credits left |
| `/history` | Past runs, 10 per page, Export CSV (Pro) |
| `/billing` | Upgrade to Pro, credit packs, downgrade (test cards only) |
| `/account` | Email, plan, credits |
| `/lab` | Switch a seeded bug on or off in this browser |

## API

| Method | Endpoint | What |
|---|---|---|
| POST | `/api/auth/signup`, `/api/auth/login`, `/api/auth/logout` | Accounts (login returns a token and sets a cookie) |
| GET | `/api/me` | Plan, credits, free runs left |
| POST | `/api/runs` | Run the AI on notes (headers `Idempotency-Key`, `X-Prompt-Version: v2` (default) or `v1` (legacy)) |
| GET | `/api/runs?page=1`, `/api/runs/export` | History, CSV export (Pro) |
| POST | `/api/billing/subscribe`, `/api/billing/credit-packs`, `/api/billing/downgrade` | Billing |
| GET | `/api/health` | App and database status |

Errors always look like `{ "error": { "code": "...", "message": "..." } }`. Full details: spec section 4.

## Built for testing

- **`data-testid`** on every element the tests use.
- **Test hooks**, only when `TEST_MODE=true` (spec section 7):
  - header `X-Test-Now` sets the app's clock for one request
  - header `X-Mock-AI: fail` makes the AI fail
  - `POST /api/test/reset` clears the data and creates two seed users
- **Bug switchboard** (spec section 8): the cookie `bug=<ID>` switches on one seeded bug. The list is in `src/lib/bugs.ts`. Each planted bug is marked in the code with a `Seeded bug` comment.

## Code map

| Folder | What |
|---|---|
| `src/app/` | Pages and API routes (Next.js App Router) |
| `src/components/` | Shared UI (navigation, login form, active bug hook) |
| `src/lib/` | Business rules: runs, limits, money and GST, cards, sessions, bugs |
| `prisma/` | Database schema and migrations |
