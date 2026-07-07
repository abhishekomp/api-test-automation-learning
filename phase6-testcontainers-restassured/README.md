# Phase 6: Capstone — RestAssured + Testcontainers (API over a real DB)

## Goal

Bring **everything** together into the test that mirrors a real job:

```
RestAssured  ──HTTP──►  PizzaServer  ──JDBC──►  REAL Postgres (in a container)
 (Phases 0–3)            (the service)           (Phase 5)
```

By the end you will be able to:
- Wire a **service to a real database** that Testcontainers provides
- Test the **HTTP API end-to-end** with RestAssured, with data really persisting to Postgres
- Explain how this maps to professional integration testing (and to `boost-system-test`)

> ⚠️ Requires Docker running. See **Phase 5's README** for the Colima setup (`DOCKER_HOST`,
> `TESTCONTAINERS_HOST_OVERRIDE`, `-Dapi.version=1.44`).

---

## The architecture

This is the realistic shape of a microservice integration test:

| Layer | Class | Phase it came from |
|---|---|---|
| Test / client | `PizzaApiIntegrationTest` (RestAssured) | 0–3 |
| HTTP API | `PizzaServer` (serves JSON) | new, realistic |
| Data access | `PizzaRepository` (JDBC) | new |
| Database | real **Postgres** in a container | 5 |

Nothing is mocked. A `POST /pizzas` really runs an `INSERT`; a `GET /pizzas/1` really runs a
`SELECT`. If the SQL, types, or wiring are wrong, the test fails — exactly what you want.

---

## The pom.xml — note the scope split

Open `pom.xml`. The interesting detail is **scopes**:

```xml
<!-- COMPILE: the SERVER (src/main) needs Jackson to (de)serialize JSON -->
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
    <version>2.17.2</version>          <!-- no <scope> = compile -->
</dependency>

<!-- TEST: tools only used by tests -->
<dependency>...rest-assured...     <scope>test</scope></dependency>
<dependency>...testcontainers...   <scope>test</scope></dependency>
<dependency>...postgresql driver... <scope>test</scope></dependency>
```

Why? `PizzaServer`/`PizzaRepository` live in **`src/main`** and use Jackson at runtime, so
Jackson is **compile** scope (part of the product). The testing libraries are **test** scope.
Getting scopes right is a real-world skill — wrong scopes bloat your artifact or break the build.

The Testcontainers **BOM** (Phase 3/5 technique) keeps the testcontainers modules aligned.

---

## How the wiring happens (read the test)

`PizzaApiIntegrationTest`:

```java
@Container
static PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")...;

@BeforeAll
static void startEverything() throws Exception {
    // Postgres container is already running (Testcontainers started it before @BeforeAll).
    PizzaRepository repo = new PizzaRepository(
        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    repo.initSchema();
    repo.insert(Pizza.newPizza("Margherita", "MEDIUM", 9.5));

    server = new PizzaServer(repo);            // service on top of the real DB
    RestAssured.baseURI = "http://localhost";
    RestAssured.port = server.start();         // aim RestAssured at the service
}
```

Order matters: the Testcontainers JUnit extension starts the `@Container` **before** your
`@BeforeAll`, so Postgres is ready when you build the repository.

---

## Step 1: Run it

```bash
cd phase6-testcontainers-restassured
colima start                                   # if not running
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"
export TESTCONTAINERS_HOST_OVERRIDE=localhost
mvn -B clean test -DargLine="-Dapi.version=1.44"
```
Expected: `Tests run: 4, Failures: 0`, `BUILD SUCCESS`.

The `postPizza_persistsToDb_thenReadBack` test is the highlight: it **creates** a pizza via
the API (INSERT), then **reads it back** via the API (SELECT) — proving the data really went
to Postgres and came back through the full stack.

---

## Step 2: Prove it's a real database

In `postPizza...`, after creating the pizza, the read-back returns the same data because it's
genuinely persisted. To feel the realism: change the `price` column in `PizzaRepository.initSchema`
to `NUMERIC(3,2)` (max 9.99) and run again — inserting a 12.0 pizza now fails with a **real
Postgres numeric-overflow error**, surfaced as a 500. No in-memory fake would catch that. Revert.

---

## Step 3: Connect it to your career

This is the pattern Swedish SDET/QA-automation roles describe as **"integration / component
testing"**:
- a real service,
- a real datastore (often via Testcontainers in CI),
- black-box HTTP assertions.

`boost-system-test` is the same idea at scale: its Cucumber tests hit **real deployed
services** (selected by `-Dprofile=`) rather than mocks. You've now built a miniature of that
whole approach — and you can put it on GitHub as proof.

---

## What You Now Know

- How to wire **service → real database (Testcontainers)** and test the **API end-to-end**
- Data really **persists** and is **read back** through the full HTTP→JDBC→DB stack
- **Scope** discipline: product deps are `compile`, test tools are `test`
- This is the professional shape of integration/component testing

---

## One Question to Think About

> Your API now returns the *right* answers under a single user. But will it stay fast and
> stable when **hundreds of users hit it at once**? Correctness ≠ performance.

That is **Phase 7: performance testing with k6** — load, thresholds, and latency percentiles.

👉 [Move to Phase 7](../phase7-k6-performance/README.md)

---

## Portfolio tips

- Push this repo to GitHub with the Phase 4 workflow at the root so CI runs it.
- In your CV/interviews, describe Phase 6 as your "integration test" story.

See the top-level [LEARNING_PATH.md](../LEARNING_PATH.md) and
[TROUBLESHOOTING.md](../TROUBLESHOOTING.md) for the recap and common fixes.

