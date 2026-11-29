# BugSeed test suite

Java tests for NoteMind. Every test checks a rule from [the spec](../documentation/finalized-specs-for-bugseed.md) (R1 to R20).

| Layer | Tools | Where |
|---|---|---|
| API | REST Assured, TestNG, AssertJ, JDBC (Postgres) | `src/test/java/dev/bugseed/api` |
| UI | Selenium 4, Page Object Model | `src/test/java/dev/bugseed/ui` |
| BDD | Cucumber 7 (Gherkin) | `src/test/resources/features`, `src/test/java/dev/bugseed/bdd` |
| Accessibility | axe-core (WCAG 2.1 A and AA) | `src/test/java/dev/bugseed/a11y` |
| Reports | Allure, Cucumber HTML | `target/` after a run |

## Run it

Needs Java 21, Maven, Chrome, and NoteMind running in test mode (`TEST_MODE=true`) on a Postgres database.

```bash
# 1. database and app
docker compose up -d                  # from the repo root
cd app && npm ci && npx prisma migrate deploy && npm run build && npm start

# 2. the suite (another terminal)
cd tests
mvn test                              # everything
mvn test -Dheadless=false             # watch the browser
mvn test -Dbug=GST_ROUNDING           # switch one seeded bug on: some tests must fail
mvn allure:serve                      # open the Allure report
```

| Setting | Default | Meaning |
|---|---|---|
| `-DbaseUrl` | `http://localhost:3000` | Where NoteMind runs |
| `-Dbug` | none | Seeded bug to switch on (spec section 8) |
| `-Dheadless` | `true` | `false` opens a visible Chrome window |
| `-DdbUrl`, `-DdbUser`, `-DdbPassword` | local Docker database | Test database for SQL checks |

## How the suite is built

- **Independent tests.** Each test signs up its own user, so tests can run in any order. Data is reset once before the suite (`SuiteSetup`).
- **Readable requests.** `RunRequest.as(user).notes("...").at(ist("2026-12-01T03:00")).key("k1").send()`
- **Test hooks** from spec section 7: `X-Test-Now` (pretend it is a given time, for the IST midnight rule) and `X-Mock-AI: fail` (a failed AI run).
- **Stable locators.** Page objects find elements by `data-testid` only.
- **Failure evidence.** Allure attaches every API request and response, and a screenshot when a UI test fails.

## Rules covered

| Rule | What | Tests |
|---|---|---|
| R1, R8 | 5 free runs per day, then 429 | `FreeLimitApiTest`, `AssistantUiTest`, `free_daily_limit.feature` |
| R2 | Free-run day starts at 00:00 IST | `FreeLimitApiTest.limitResetsAtMidnightIst`, `free_daily_limit.feature` |
| R3 | Pro price with GST, 200 credits | `BillingApiTest`, `BillingUiTest`, `upgrade_to_pro.feature` |
| R4 | 1 credit per started 1,000 characters | `RunsApiTest.proRunCostsCreditsByLength`, `AssistantUiTest.proUserSeesRunCost` |
| R5 | Notes 1 to 5,000 characters after trimming | `RunsApiTest.invalidNotesAreRejected`, `AssistantUiTest.runIsDisabledForBlankNotes` |
| R6 | No daily limit on Pro | `RunsApiTest.proHasNoDailyLimit` |
| R7 | Failed AI runs are never charged or counted, also when retried | `FailedRunApiTest` |
| R9 | 402 when credits run out | `RunsApiTest.notEnoughCreditsIsRejected` |
| R10 | Same Idempotency-Key is charged once, also on a double click | `IdempotencyApiTest` |
| R11 | Credit pack prices, Pro only | `BillingApiTest`, `BillingUiTest.creditPackReceiptShowsPaise` |
| R12 | GST to the paisa | `BillingApiTest`, `BillingUiTest` |
| R13 | Test cards: success, declined (402), other (400) | `BillingApiTest`, `BillingUiTest`, `upgrade_to_pro.feature` |
| R14 | Downgrade is immediate, credits kept | `DowngradeExportApiTest.downgradeIsImmediateAndKeepsCredits`, `BillingUiTest.downgradeBlocksExportAtOnce` |
| R15 | 10 per page, newest first, nothing skipped | `HistoryApiTest`, `HistoryUiTest.secondPageShowsTheRest` |
| R16 | Notes shown as plain text, never executed | `HistoryUiTest.notesAreShownAsPlainText`, `markupInNotesIsNotRendered` |
| R17 | CSV export is Pro only | `DowngradeExportApiTest`, `HistoryUiTest.exportButtonIsProOnly` |
| Spec 6 | `X-Prompt-Version`: v2 default, v1 legacy, unknown is 400 | `RunsApiTest.promptVersionIsReported`, `unknownPromptVersionIsRejected` |
| R18, R19 | Sign up and log in rules, 401 without a session | `AuthApiTest`, `AuthUiTest`, `signup_to_first_run.feature` |
| R20 | Accessible labels, WCAG 2.1 AA | `AccessibilityTest` (8 pages), `AssistantUiTest.notesBoxHasLabel` |

## Mutation run: does the suite catch bugs?

Green tests alone prove nothing. The mutation run switches each seeded bug on (spec section 8), runs the whole suite, and expects **at least one test to fail**. A bug that makes a test fail is **killed**; a bug that leaves the suite green **survived** and shows a missing test.

| Where | How |
|---|---|
| GitHub | Workflow [Mutation run](../.github/workflows/mutation.yml), on every push to `main` or with "Run workflow". One job per bug plus a baseline job with no bug, all in parallel. The **bug-kill report** is on the run's summary page and saved as an artifact. |
| Local | `bash tests/scripts/run-mutation.sh` (app must be running, about 1 minute per bug). Writes `tests/target/bug-kill-report.md`. |

Rules of the run:
- The bug list is read from the app's own `app/src/lib/bugs.ts`, so a new seeded bug joins the run without editing the workflow.
- **Baseline first:** with no bug, the suite must pass completely, otherwise a "kill" means nothing.
- A job is green when its bug is killed, red when it survives. Missing results (the suite did not start) count as an error, never as a kill.
- `tests/scripts/BugKill.java` makes the decision and writes the report. It uses only the JDK and runs without a build: `java tests/scripts/BugKill.java`.

Every bug is caught by at least two tests:

| # | Bug | Caught by |
|---|---|---|
| 1 | `DOUBLE_CHARGE` | `IdempotencyApiTest` (repeated key, double click) |
| 2 | `FREE_LIMIT_OFF_BY_ONE` | `FreeLimitApiTest` (2 tests), BDD free limit |
| 3 | `UTC_DAY_RESET` | `FreeLimitApiTest.limitResetsAtMidnightIst`, BDD free limit |
| 4 | `CHARGE_ON_FAILURE` | `FailedRunApiTest` (failed run, retry after failure) |
| 5 | `DOWNGRADE_KEEPS_PRO` | `DowngradeExportApiTest`, `BillingUiTest.downgradeBlocksExportAtOnce` |
| 6 | `GST_ROUNDING` | `BillingApiTest` (3 runs), `BillingUiTest` (2 tests), BDD upgrade |
| 7 | `HISTORY_PAGE_SKIP` | `HistoryApiTest`, `HistoryUiTest.secondPageShowsTheRest` |
| 8 | `HISTORY_XSS` | `HistoryUiTest` (script payload, HTML tags) |
| 9 | `LIMIT_STATUS_200` | `FreeLimitApiTest` (2 tests), BDD free limit |
| 10 | `NOTES_INPUT_NO_LABEL` | `AccessibilityTest` (axe on `/assistant`), `AssistantUiTest.notesBoxHasLabel` |
