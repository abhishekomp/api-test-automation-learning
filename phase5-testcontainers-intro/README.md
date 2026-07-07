# Phase 5: Testcontainers Intro (a real Postgres in a container)

## Goal

By the end of this phase you will be able to:
- Explain what **Testcontainers** is and why teams use it
- Start a **real Postgres** database in a disposable Docker container from a test
- Connect to it with JDBC and run real SQL
- Understand the container **lifecycle** annotations (`@Testcontainers`, `@Container`)

New idea: testing against **real dependencies** (a real DB), spun up automatically and torn
down after — no fakes, no manual installs. This is a top-tier skill on a Swedish QA/SDET CV.

> ⚠️ **This phase requires Docker running.** See "Docker setup" below before running.

---

## Why Testcontainers?

In Phases 0–4 our "database" was an in-memory `Map`. That's fine for fast tests, but it can
hide bugs that only appear against a real database (SQL dialects, constraints, types).
Testcontainers gives you the best of both worlds:

- **Real** Postgres/Kafka/Redis/… (so the test is realistic)
- **Disposable** (a fresh container per run, deleted after — no shared state)
- **Portable** (same behaviour on your laptop and in CI — no "install Postgres" step)

---

## The pom.xml — new dependencies explained

Open `pom.xml`. Four additions, and one technique you've seen before (a BOM):

```xml
<!-- BOM keeps all testcontainers modules on ONE version (Maven path, Phase 3) -->
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-bom</artifactId>
    <version>1.21.3</version>
    <type>pom</type><scope>import</scope>
</dependency>
```
| Dependency | Role |
|---|---|
| `org.testcontainers:testcontainers` | core engine that talks to Docker |
| `org.testcontainers:junit-jupiter` | the `@Testcontainers` / `@Container` JUnit 5 integration |
| `org.testcontainers:postgresql` | a ready-made `PostgreSQLContainer` class |
| `org.postgresql:postgresql` | the JDBC **driver** to actually connect |

The testcontainers modules have **no `<version>`** — the **BOM** supplies them. The JDBC
driver is a normal versioned dependency.

---

## The lifecycle annotations

```java
@Testcontainers                       // class-level: manage containers for this class
class PostgresContainerTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine") ...;   // started before tests
}
```
- `@Testcontainers` enables container management for the class.
- `@Container` marks a container field to be started/stopped automatically.
- **`static`** field → started **once** and shared by all tests in the class.
  A **non-static** `@Container` → a **fresh** container **per test method** (slower, fully isolated).

Testcontainers picks a **random host port** and maps it to Postgres's 5432, so parallel runs
never clash. You read the connection details with `getJdbcUrl()`, `getUsername()`, etc.

---

## Docker setup (read before running)

You need a Docker engine. This repo was verified with **Colima** on macOS.

```bash
colima start                     # start the Docker engine
docker ps                        # confirm it works
```

### This machine's Docker is very new — two extra settings were needed
On a standard Docker setup, `mvn test` just works. On this machine (Colima + Docker 29.x)
two environment tweaks were required, and they're worth knowing because you *will* hit
Docker-host quirks in real life:

```bash
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"   # where the engine listens
export TESTCONTAINERS_HOST_OVERRIDE=localhost                     # how tests reach mapped ports
```

If you see `client version 1.32 is too old. Minimum supported API version is 1.44`, your
Docker is newer than the bundled client expects — pin the API version for the test JVM:

```bash
mvn clean test -DargLine="-Dapi.version=1.44"
```

> These three knobs (`DOCKER_HOST`, `TESTCONTAINERS_HOST_OVERRIDE`, `api.version`) are pure
> environment configuration — not part of your test code. Recognising "this is a Docker-host
> problem, not a code problem" is itself a valuable skill.

---

## Step 1: Run it

```bash
cd phase5-testcontainers-intro
colima start                                   # if not already running
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"
export TESTCONTAINERS_HOST_OVERRIDE=localhost
mvn -B clean test -DargLine="-Dapi.version=1.44"
```
The **first** run downloads `postgres:16-alpine` (slow once, then cached). Expected:
`Tests run: 2, Failures: 0`, `BUILD SUCCESS`.

## Step 2: What just happened

1. Testcontainers told Docker to start a Postgres container on a random port.
2. `canConnectAndRunAQuery` connected with JDBC, created a table, inserted a row, read it back —
   against a **real** Postgres.
3. After the tests, Testcontainers stopped and deleted the container. Nothing left behind.

Run `docker ps` *during* the test (or add a `Thread.sleep`) and you'd see the live container.

## Step 3: Break it on purpose

Change the query to a non-existent column:
```java
stmt.executeQuery("SELECT nope FROM pizza WHERE id = 1");
```
Run again — you get a **real Postgres error** (`column "nope" does not exist`), something an
in-memory fake would never catch. That realism is the whole point. Revert it.

---

## What You Now Know

- **Testcontainers** runs real services in disposable Docker containers for tests
- `@Testcontainers` + `@Container` manage the container lifecycle automatically
- `static` container = shared once; non-static = fresh per test
- Connection details come from `getJdbcUrl()` / `getUsername()` / random mapped ports
- A **BOM** keeps the testcontainers modules version-aligned
- Real Docker-host config (`DOCKER_HOST`, host override, API version) is part of the job

---

## One Question to Think About

> We tested Postgres directly with JDBC. But as an **API** tester, you call HTTP endpoints,
> not the database. How do you combine **RestAssured** (Phases 0–3) with **Testcontainers**
> so you test a real **service backed by a real database** — end to end?

That is **Phase 6: the capstone** — RestAssured + Testcontainers together.

👉 [Move to Phase 6](../phase6-testcontainers-restassured/README.md)

