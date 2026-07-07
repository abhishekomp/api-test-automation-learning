# Phase 4: Continuous Integration with GitHub Actions

## Goal

By the end of this phase you will be able to:
- Explain **what CI is** and why teams run tests automatically on every push/PR
- Read and write a **GitHub Actions workflow** (`.github/workflows/ci.yml`)
- Understand the standard steps: **checkout → set up JDK → run Maven → upload reports**
- Know how a red CI check **blocks a merge** (branch protection)

New idea: your tests stop being "works on my machine" and become an **automated quality gate**
for the whole team. This is one of the highest-value skills on a Swedish QA/SDET CV.

---

## Why the pom still matters here

CI runs your build on a **fresh machine** with `mvn -B clean verify`. If your pom relied on
something only present locally, CI would fail. That's exactly why every phase **pins plugin
and dependency versions** — reproducibility. CI is the ultimate test of a clean pom.

---

## What is CI?

**Continuous Integration**: every time code is pushed, an automated server checks out the
code, builds it, and runs the tests on a clean environment. If anything fails, the team is
told immediately and (with branch protection) the change can't be merged.

```
push / open PR
      │
      ▼
GitHub spins up a fresh Ubuntu runner
      │  checkout → install Java → mvn verify
      ▼
✅ green  → safe to merge        ❌ red → fix before merge
```

---

## Read `.github/workflows/ci.yml` line by line

Open `.github/workflows/ci.yml` — every line is commented. The essentials:

```yaml
on:                         # WHEN to run
  push: { branches: [ main ] }
  pull_request:
  workflow_dispatch:        # manual "Run workflow" button

jobs:
  build-and-test:
    runs-on: ubuntu-latest  # the runner OS
    steps:
      - uses: actions/checkout@v4          # 1. get the code
      - uses: actions/setup-java@v4         # 2. install JDK 21 + cache ~/.m2
        with: { distribution: temurin, java-version: '21', cache: maven }
      - run: mvn -B clean verify            # 3. build + test
      - uses: actions/upload-artifact@v4    # 4. save reports (even on failure)
        if: always()
```

Key concepts:
| Term | Meaning |
|---|---|
| **workflow** | the whole YAML file (a pipeline) |
| **event** (`on:`) | what triggers it (push, pull_request, manual) |
| **job** | a unit that runs on one runner; jobs can run in parallel |
| **runner** | the fresh VM GitHub provides (`ubuntu-latest`) |
| **step** | one action or shell command |
| **action** (`uses:`) | a reusable building block (e.g. `actions/checkout`) |
| **artifact** | files saved from a run (here: the test reports) |

> **Where does this file live?** At the **repository root**: `<repo>/.github/workflows/ci.yml`.
> It's inside this phase folder so you can study it beside the lesson. The top-level
> `LEARNING_PATH.md` explains how to wire a root workflow that builds **all** phases.

---

## Step 1: Run locally exactly what CI runs

CI just runs Maven. Reproduce it:
```bash
cd phase4-github-actions-ci
mvn -B clean verify
```
If this passes locally on a clean checkout, it will pass in CI. (`-B` = batch mode = the
quiet, non-interactive output CI uses.)

## Step 2: See it run on GitHub (optional but recommended for your portfolio)

1. Create a public GitHub repo and push this learning project.
2. Move/copy a workflow to the **repo root** `.github/workflows/` (see the top-level README).
3. Open the **Actions** tab — you'll see the workflow run on your push, with logs and the
   downloadable `surefire-reports` artifact.
4. Add the **status badge** to your README (GitHub shows the snippet on the workflow page).
   A green CI badge on a public repo is exactly the kind of proof recruiters like.

## Step 3: Break it on purpose

Change an assertion in `PizzaApiTest` to fail, commit, and push (or just run `mvn verify`).
The build goes **red**. In a real repo with **branch protection**, that red check prevents
the PR from being merged — the whole point of CI. Fix it and it goes green again.

---

## Real-world connection

`boost-system-test` runs this same idea at scale: on every change, CI runs `mvn verify`
(failsafe + Cucumber) on a runner and fails the pipeline if any scenario breaks. The tool
might be Jenkins/GitLab CI instead of GitHub Actions, but the **concept is identical**:
*automated build + test on every change, blocking merges on failure.*

---

## What You Now Know

- **CI** runs your build/tests automatically on every push/PR on a clean machine
- A GitHub Actions **workflow** = events + jobs + steps, in `.github/workflows/*.yml`
- The standard Java pipeline: **checkout → setup-java → mvn verify → upload artifacts**
- A pinned, reproducible **pom** is what makes CI reliable
- Red CI + branch protection = broken changes can't be merged

---

## One Question to Think About

> Our `PizzaServer` is an in-memory fake. Real services depend on a **real database** (or
> Kafka, etc.). How do you spin up a *real* Postgres for an integration test — automatically,
> on any machine and in CI — without installing anything by hand?

That is **Phase 5: Testcontainers** — real dependencies in disposable Docker containers.

👉 [Move to Phase 5](../phase5-testcontainers-intro/README.md)

