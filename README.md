# BugSeed - Test Suite Effectiveness Lab

> Green tests do not prove a suite catches bugs. BugSeed plants known bugs in a real app and measures how many the test suite catches.

**Status:** in progress

## What is inside

| Folder | What it is |
|---|---|
| `app/` | NoteMind, the AI SaaS app under test (plans, credits, usage limits) |
| `tests/` | Java test suite: UI, API and accessibility tests |
| `documentation/` | Specs, decisions, test plan, bug catalog, architecture |
| `.github/workflows/` | CI on every push and the mutation run (one job per seeded bug) |
