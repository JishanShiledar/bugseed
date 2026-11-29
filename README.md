# BugSeed - Test Suite Effectiveness Lab

[![CI](https://github.com/JishanShiledar/bugseed/actions/workflows/ci.yml/badge.svg)](https://github.com/JishanShiledar/bugseed/actions/workflows/ci.yml)
[![Mutation run](https://github.com/JishanShiledar/bugseed/actions/workflows/mutation.yml/badge.svg)](https://github.com/JishanShiledar/bugseed/actions/workflows/mutation.yml)

**Live demo:** [bugseed.vercel.app](https://bugseed.vercel.app) (NoteMind with the real Gemini AI; test cards only, please do not paste confidential notes)

> Green tests do not prove a suite catches bugs. BugSeed plants 10 known bugs in a real app, runs the test suite once per bug, and measures how many the suite catches.

| Result | |
|---|---|
| **Kill score** | **10 of 10 seeded bugs caught**, each by at least 2 tests |
| Test suite | 78 test runs: API, UI, BDD and accessibility, about 1 minute |
| Baseline | All tests pass on the correct app |
| Runs on | Every push: CI job + mutation run (one GitHub Actions job per bug) |

The latest bug-kill report is on the [Mutation run](https://github.com/JishanShiledar/bugseed/actions/workflows/mutation.yml) page: open the newest run and read its summary.

![NoteMind demo: sign up, paste notes, real Gemini action items, history, upgrade to Pro with GST receipt, bug Lab](documentation/images/notemind-demo.gif)

*NoteMind on the live site: sign up, run notes through Gemini, history, upgrade to Pro (₹299 + ₹53.82 GST), and the Lab page that switches the seeded bugs.*

---

## The idea

Code coverage says which lines ran, not whether a wrong result would be noticed. Mutation testing answers the real question: **if this code had a bug, would a test fail?**

BugSeed applies that idea with realistic, hand-planted bugs instead of random code changes:

1. **NoteMind**, a small AI SaaS app (plans, credits, daily limits, billing with GST), built from a written spec of 20 business rules.
2. **10 seeded bugs**, each breaking exactly one rule, the kind that reach production: a double charge, an off-by-one limit, a time-zone reset, stored XSS, a wrong status code. Each bug is switched on with a cookie, `bug=<ID>`, so the bugs never touch the normal code path.
3. **A Java test suite** written only from the spec (black box).
4. **A mutation run** that switches each bug on, runs the whole suite, and reports which bugs were caught (**killed**) and which got through (**survived**).

## How it works

```mermaid
flowchart LR
    subgraph Suite["Java test suite - tests/"]
        API["API tests<br/>REST Assured"]
        UI["UI tests<br/>Selenium, Page Objects"]
        BDD["BDD flows<br/>Cucumber"]
        A11Y["Accessibility<br/>axe-core"]
    end

    subgraph App["NoteMind - app/ (Next.js)"]
        Pages["Pages<br/>assistant, history, billing, account"]
        Routes["API routes<br/>runs, billing, auth"]
        Switch["Bug switchboard<br/>cookie bug=ID"]
        AI["Mock AI"]
    end

    DB[("PostgreSQL")]

    API -- "HTTP, Bearer token" --> Routes
    UI --> Pages
    BDD --> Pages
    BDD --> Routes
    A11Y --> Pages
    Pages --> Routes
    Routes --> DB
    Routes --> AI
    Switch -. "turns one bug on" .-> Routes
    Switch -.-> Pages
    API -. "SQL checks" .-> DB
```

**The mutation run** ([`mutation.yml`](.github/workflows/mutation.yml)):

```mermaid
flowchart TD
    Push["Push to main"] --> List["List the bugs<br/>read from app/src/lib/bugs.ts"]
    List --> Base["Baseline: no bug<br/>suite must PASS"]
    List --> Bug1["DOUBLE_CHARGE on<br/>suite must FAIL"]
    List --> BugN["... one job per bug ..."]
    List --> Bug10["NOTES_INPUT_NO_LABEL on<br/>suite must FAIL"]
    Base --> Report["Bug-kill report<br/>kill score + catching tests"]
    Bug1 --> Report
    BugN --> Report
    Bug10 --> Report
```

- The baseline must pass first. If the suite already fails on the correct app, a "kill" means nothing.
- A bug job is green when at least one test fails (killed) and red when the suite stays green (survived).
- Missing results count as an error, never as a kill.

## The seeded bugs

| # | Bug | Breaks | Type | What goes wrong | Caught by |
|---|---|---|---|---|---|
| 1 | `DOUBLE_CHARGE` | R10 | Concurrency | The idempotency key is ignored, so a double click charges twice | 2 API tests |
| 2 | `FREE_LIMIT_OFF_BY_ONE` | R1 | Boundary | A 6th free run is allowed | 2 API tests, 1 BDD |
| 3 | `UTC_DAY_RESET` | R2 | Time zone | The free-run count resets at 00:00 UTC (05:30 IST) | 1 API test, 1 BDD |
| 4 | `CHARGE_ON_FAILURE` | R7 | Business logic | A failed AI run still charges credits | 2 API tests |
| 5 | `DOWNGRADE_KEEPS_PRO` | R14, R17 | Authorization | After a downgrade, CSV export still works | 1 API test, 1 UI test |
| 6 | `GST_ROUNDING` | R12 | Money | GST rounded down to whole rupees (₹89 instead of ₹89.82) | 3 API runs, 2 UI tests, 1 BDD |
| 7 | `HISTORY_PAGE_SKIP` | R15 | Pagination | Page 2 starts at the 12th run, the 11th is never shown | 1 API test, 1 UI test |
| 8 | `HISTORY_XSS` | R16 | Stored XSS | Notes are rendered as HTML on the history page | 2 UI tests |
| 9 | `LIMIT_STATUS_200` | R8 | Status code | Over the limit returns 200 with an error body instead of 429 | 2 API tests, 1 BDD |
| 10 | `NOTES_INPUT_NO_LABEL` | R20 | Accessibility | The notes box has no accessible label | 1 axe scan, 1 UI test |

Which test catches which bug: [tests/README.md](tests/README.md#mutation-run-does-the-suite-catch-bugs).

## The test suite

| Layer | Tools | Runs | Examples |
|---|---|---|---|
| API | REST Assured, TestNG, AssertJ, JDBC | 51 | Credit cost per 1,000 characters, IST midnight reset with a test clock, a real double click with two parallel requests, GST to the paisa |
| UI | Selenium 4, Page Object Model | 15 | Sign up and log in, run notes, XSS payloads shown as text, GST receipts, paging |
| Accessibility | axe-core, WCAG 2.1 AA | 8 | Every page scanned |
| BDD | Cucumber 7 | 4 | Sign up to first run, upgrade to Pro, free daily limit |

Design choices:
- **Every test owns its data.** Each test signs up its own user, so tests run in any order.
- **Test hooks from the spec.** `X-Test-Now` sets the app's clock for one request, to test midnight IST. `X-Mock-AI: fail` makes the AI fail.
- **Stable locators.** Elements are found by `data-testid` only, and there are no sleeps.
- **Evidence on failure.** Allure attaches every API request and response, plus screenshots of failed UI tests.

Details and the rule-by-rule coverage table: [tests/README.md](tests/README.md).

## Tech stack

| Area | Choice |
|---|---|
| App | Next.js 16 + TypeScript, Prisma, PostgreSQL, JWT login, Google Gemini (prompt v1 and v2) or a mock AI |
| Tests | Java 21, Maven, TestNG, REST Assured, Selenium 4, Cucumber 7, axe-core, AssertJ |
| Reports | Allure, Cucumber HTML, bug-kill report (`tests/scripts/BugKill.java`) |
| CI | GitHub Actions: Postgres service, app in test mode, suite, Allure artifact, mutation matrix |

## Run it locally

Needs Docker, Node 24, Java 21, Maven and Chrome.

```bash
# database (port 5434)
docker compose up -d

# app in test mode
cd app
cp .env.example .env
npm ci
npx prisma migrate deploy
npm run build && npm start        # http://localhost:3000

# tests (another terminal)
cd tests
mvn test                          # the whole suite
mvn test -Dbug=GST_ROUNDING       # one seeded bug on: some tests must fail
bash scripts/run-mutation.sh      # every bug, then the bug-kill report
```

## Repository

| Folder | What it is |
|---|---|
| [`app/`](app/README.md) | NoteMind, the app under test |
| [`tests/`](tests/README.md) | Java test suite and the mutation tools |
| [`documentation/`](documentation/) | [The spec](documentation/finalized-specs-for-bugseed.md) (rules R1 to R20, the test basis) and the [decision log](documentation/decisions.md) |
| [`.github/`](.github/) | CI, the mutation run, and the shared app setup |

## Related project: EvalForge

BugSeed tests the product **around** the AI: limits, credits, billing. [EvalForge](https://github.com/JishanShiledar/evalforge) tests the **AI answers** themselves, with a golden dataset, accuracy thresholds, prompt-injection and consistency checks. Its first evaluation found that prompt v1 followed an injected instruction and got only 29% of due dates right. NoteMind's default was then switched to v2 ([decision D12](documentation/decisions.md)). See the [results page](https://jishanshiledar.github.io/evalforge/).

## Author

**Jishan Shiledar** - QA Automation Engineer, Pune
[GitHub](https://github.com/JishanShiledar) · [LinkedIn](https://linkedin.com/in/jishanshiledar22)
