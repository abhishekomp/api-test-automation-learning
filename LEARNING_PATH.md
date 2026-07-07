# Learning Path: API Test Automation (RestAssured → CI → Testcontainers)

## What This Learning Path Is About

This path takes you from your **first API test** to a **full, database-backed integration
test running in CI** — the exact skill set Swedish backend test-automation / SDET roles ask
for. Each phase adds **one concept**, with a runnable Pizza example and a heavily-commented
`pom.xml` (the pom explanation is treated as a first-class part of every lesson).

| You will learn | Phase |
|---|---|
| Call an API and assert on it (given/when/then) | 0 |
| Params, headers, extracting & chaining responses | 1 |
| POST/PUT/DELETE + POJO ↔ JSON serialization | 2 |
| JSON Schema validation + reusable specs | 3 |
| Run the suite automatically in **CI** (GitHub Actions) | 4 |
| Start a **real Postgres** in a container (Testcontainers) | 5 |
| **Capstone**: API tested end-to-end over a real DB | 6 |
| **Performance** testing with k6 (load + thresholds) | 7 |

---

## Why This Matters for Your Career

- **RestAssured** is the most-named Java API-testing library in Swedish job ads.
- **CI/CD** turns "tests on my laptop" into a team quality gate — a top hiring signal.
- **Testcontainers** is the modern way to integration-test against real dependencies.

Your current project (`boost-system-test`) uses Spring's `WebTestClient` + generated clients,
**not** RestAssured — so this path fills a real gap on your CV. The end (Phase 6) mirrors how
that project tests real services end-to-end.

---

## Prerequisites

| Tool | Check | Needed for |
|---|---|---|
| Java 21+ | `java -version` | all phases |
| Maven 3.9+ | `mvn -version` | all phases |
| Docker | `docker ps` | **Phases 5–6 only** |

---

## The Phases

| Phase | Folder | Concept | Run |
|---|---|---|---|
| 0 | `phase0-restassured-basics/` | given/when/then, status & body | `mvn test` |
| 1 | `phase1-params-and-extracting/` | params, headers, extract, chaining | `mvn test` |
| 2 | `phase2-post-and-serialization/` | POST/PUT/DELETE + POJO↔JSON | `mvn test` |
| 3 | `phase3-schema-and-specs/` | JSON Schema + request/response specs | `mvn test` |
| 4 | `phase4-github-actions-ci/` | CI with GitHub Actions | `mvn verify` |
| 5 | `phase5-testcontainers-intro/` | real Postgres in a container | `mvn test` (Docker) |
| 6 | `phase6-testcontainers-restassured/` | **capstone**: API over a real DB | `mvn test` (Docker) |
| 7 | `phase7-k6-performance/` | load testing + thresholds (k6) | `k6 run` (needs k6) |

👉 **Start at [phase0-restassured-basics/README.md](phase0-restassured-basics/README.md).**

> Stuck on a Docker/Testcontainers error? See **[TROUBLESHOOTING.md](TROUBLESHOOTING.md)**.

---

## Running the Testcontainers phases (Docker)

Phases 5–6 need a Docker engine. On a standard Docker install, plain `mvn test` works.

This repo was verified with **Colima** on macOS, where (because of a very new Docker version)
three environment settings were needed — useful to know, as Docker-host quirks are common:

```bash
colima start
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"
export TESTCONTAINERS_HOST_OVERRIDE=localhost
mvn -B clean test -DargLine="-Dapi.version=1.44"
```

| Setting | Fixes |
|---|---|
| `DOCKER_HOST` | tells tools where the Docker engine listens (Colima's socket) |
| `TESTCONTAINERS_HOST_OVERRIDE=localhost` | how tests reach the container's mapped port |
| `-Dapi.version=1.44` | "client version 1.32 is too old" on bleeding-edge Docker |

> On GitHub Actions' `ubuntu-latest` runners, Docker is standard and **none** of these are
> needed — `mvn verify` just works (see `.github/workflows/ci.yml`).

---

## How This Connects to the Other Learning Paths

- **`maven-plugins-learning`** — explains surefire (Phase 1/5), failsafe, BOMs (used here for
  Testcontainers), and CI concepts in depth.
- **`openapi-client-gen-learning`** — the generated-client approach your real project uses,
  complementary to RestAssured.
- **`career-plan/CAREER_PLAN.md`** — this path completes Tier-1 gaps (RestAssured, CI, Docker)
  and sets up Tier-2 (k6, Pact).

---

## The Mental Model to Hold Onto

> A good API test is just **given / when / then** against a real (or realistic) service.
> Make it run **automatically in CI**, and back it with a **real dependency** when realism
> matters. Everything in this path is a variation on that one idea.

