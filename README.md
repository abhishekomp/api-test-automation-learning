# API Test Automation — Learning Path

A hands-on, fully runnable path that teaches **RestAssured + GitHub Actions + Testcontainers**
one concept at a time, using a Pizza API. Built to fill the most-requested gaps on a Swedish
backend test-automation / SDET CV.

## Start Here

👉 **[LEARNING_PATH.md](LEARNING_PATH.md)**

## Phases

| Phase | Concept | Run |
|---|---|---|
| 0 | RestAssured basics (given/when/then) | `mvn test` |
| 1 | params, headers, extract & chaining | `mvn test` |
| 2 | POST/PUT/DELETE + POJO↔JSON | `mvn test` |
| 3 | JSON Schema validation + specs | `mvn test` |
| 4 | CI with GitHub Actions | `mvn verify` |
| 5 | Testcontainers (real Postgres) | `mvn test` *(Docker)* |
| 6 | Capstone: API over a real DB | `mvn test` *(Docker)* |
| 7 | Performance testing with k6 | `k6 run` *(needs k6)* |

## Prerequisites

- Java 21+ and Maven 3.9+ (all phases)
- Docker (Phases 5–6 only) — see LEARNING_PATH.md for the Colima setup
- k6 (Phase 7 only) — `brew install k6`

## Troubleshooting

Hitting a Docker/Testcontainers/RestAssured error? See **[TROUBLESHOOTING.md](TROUBLESHOOTING.md)**.

## Verify the no-Docker phases

```bash
( cd phase0-restassured-basics     && mvn -q clean test )
( cd phase1-params-and-extracting  && mvn -q clean test )
( cd phase2-post-and-serialization && mvn -q clean test )
( cd phase3-schema-and-specs       && mvn -q clean test )
( cd phase4-github-actions-ci      && mvn -q clean verify )
```

## Verify the Docker phases (Colima example)

```bash
colima start
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"
export TESTCONTAINERS_HOST_OVERRIDE=localhost
( cd phase5-testcontainers-intro        && mvn -q clean test -DargLine="-Dapi.version=1.44" )
( cd phase6-testcontainers-restassured  && mvn -q clean test -DargLine="-Dapi.version=1.44" )
```

## Note for the Learner

Every phase ends with a **"break it on purpose"** step — do them. And push this to a public
GitHub repo: the included GitHub Actions workflow gives you a green CI badge, which is strong
portfolio material for your job search.

