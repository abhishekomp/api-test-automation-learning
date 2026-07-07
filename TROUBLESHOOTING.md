# Troubleshooting — Docker, Testcontainers & RestAssured

A field guide to the errors you'll actually hit in this path (and in real jobs). Each entry
has the **symptom**, the **cause**, and the **fix**. Knowing how to read these is itself an
interview-worthy skill — "this is an environment problem, not a code problem."

---

## A. Docker engine / connectivity

### A1. `Could not find a valid Docker environment`
**Symptom (Testcontainers):**
```
java.lang.IllegalStateException: Could not find a valid Docker environment.
Please see logs and check configuration
```
**Cause:** the test JVM can't reach a Docker daemon (not running, or wrong socket path).

**Fix:**
```bash
# 1) Make sure an engine is running:
colima start            # (Colima)   OR open Docker Desktop
docker ps               # should list containers with no error

# 2) Tell tools where the socket is (Colima puts it in a non-default place):
export DOCKER_HOST="unix://${HOME}/.colima/default/docker.sock"
```
> Tip: add the `export` line to `~/.zshrc` so every shell has it.

---

### A2. `client version 1.32 is too old. Minimum supported API version is 1.44`
**Symptom:**
```
EnvironmentAndSystemPropertyClientProviderStrategy: failed with exception
BadRequestException (Status 400: client version 1.32 is too old...)
```
**Cause:** your Docker engine is **newer** than the Docker API version the bundled
`docker-java` client defaults to (a very recent Docker, e.g. 29.x). This bit us on this machine.

**Fix:** pin the API version for the **test JVM** (surefire forks a JVM, so use `argLine`):
```bash
mvn -B clean test -DargLine="-Dapi.version=1.44"
```
Alternatives: upgrade Testcontainers, or run an older Docker. The `-Dapi.version` approach is
the least invasive and keeps your pom clean.

---

### A3. `Connection attempt failed` / `UnknownHostException: null` connecting to a container
**Symptom:**
```
org.postgresql.util.PSQLException: The connection attempt failed.
Caused by: java.net.UnknownHostException: null
```
**Cause:** Testcontainers couldn't resolve the **host** for the container's mapped port
(common with Colima / non-standard Docker hosts) — `getHost()` came back null/empty.

**Fix:**
```bash
export TESTCONTAINERS_HOST_OVERRIDE=localhost
```
This tells Testcontainers that mapped ports are reachable on `localhost`.

---

### A4. `permission denied` on the Docker socket
**Symptom:** `dial unix /var/run/docker.sock: connect: permission denied`
**Cause:** your user isn't allowed to talk to the socket (Linux), or the socket path is wrong.
**Fix (Linux):**
```bash
sudo usermod -aG docker "$USER"   # then log out/in
```
**Fix (Colima/macOS):** ensure `DOCKER_HOST` points to the Colima socket (see A1).

---

### A5. Cannot pull the image / network or rate-limit errors
**Symptom:** `toomanyrequests: You have reached your pull rate limit` or a timeout while
pulling `postgres:16-alpine`.
**Cause:** Docker Hub rate limits, or no network on the runner.
**Fix:**
- `docker login` (authenticated pulls have higher limits).
- Pre-pull once: `docker pull postgres:16-alpine` (then it's cached locally).
- In CI, consider a registry mirror or caching the image.

---

## B. Testcontainers behaviour

### B1. Ryuk container fails / `Can not connect to Ryuk`
**Symptom:** errors mentioning **Ryuk** (the resource-reaper that cleans up containers).
**Cause:** restricted/rootless Docker environments sometimes can't run Ryuk.
**Fix (last resort):**
```bash
export TESTCONTAINERS_RYUK_DISABLED=true
```
> Trade-off: you lose automatic orphan cleanup, so stop leftover containers yourself with
> `docker ps` + `docker rm -f`. Prefer leaving Ryuk on when possible.

### B2. Tests are very slow the first time
**Symptom:** the first run takes 20–40s; later runs are fast.
**Cause:** the container **image is being downloaded** on the first run.
**Fix:** nothing to fix — the image is cached afterward. Pre-pull to make the first CI run faster.

### B3. A `static` vs non-`static` `@Container` surprise
**Symptom:** tests are slow (a container per test) or share unexpected state.
**Cause:**
- `static @Container` → started **once**, **shared** by all tests in the class (fast, shared state).
- non-`static @Container` → a **fresh** container **per test** (slow, fully isolated).
**Fix:** choose deliberately. Use `static` for read-mostly tests; non-static when each test
needs a pristine database.

### B4. Configure Testcontainers without env vars
You can set the same options in `~/.testcontainers.properties`:
```properties
docker.host=unix:///Users/<you>/.colima/default/docker.sock
ryuk.disabled=false
```
Useful when you can't easily export environment variables (e.g., from an IDE run config).

---

## C. Maven / surefire

### C1. `-Dapi.version=1.44` "doesn't work"
**Cause:** surefire runs tests in a **forked JVM**, which does **not** inherit arbitrary `-D`
flags from the outer Maven process.
**Fix:** pass them through surefire's `argLine`:
```bash
mvn test -DargLine="-Dapi.version=1.44"
```
(or set `<argLine>` in the surefire `<configuration>` in the pom).

### C2. `No tests were executed`
**Cause:** the test class name doesn't match surefire's pattern (`*Test`, `*Tests`, `Test*`).
**Fix:** rename to end in `Test`, or configure `<includes>` in surefire. (Integration tests
named `*IT` are picked up by **failsafe**, not surefire — see the Maven path, Phase 5.)

### C3. `NoClassDefFoundError` / version clashes at runtime
**Cause:** mismatched versions within a library family (e.g. `rest-assured` vs
`json-schema-validator`, or different Jackson modules).
**Fix:** keep family versions identical (Phase 3) and use **BOMs** where available (Phase 5).
Inspect with `mvn dependency:tree`.

---

## D. RestAssured specifics

### D1. Number assertion fails: expected `9.5` but was `9.5`
**Cause:** JSON numbers deserialize to **`Float`** by default, so `equalTo(9.5)` (a double)
fails against a float.
**Fix:** use `equalTo(9.5f)`, or `.body("price", is(closeTo(9.5, 0.001)))`, or extract and
compare as a primitive.

### D2. `body(...)` not sending JSON / server returns 415
**Cause:** missing content type.
**Fix:** add `.contentType(ContentType.JSON)` before `.body(object)`.

### D3. Object mapping fails: `Cannot construct instance` / `No suitable mapper`
**Cause:** no JSON mapper on the classpath, or a non-Jackson-friendly type.
**Fix:** add `jackson-databind` (Phase 2). Use records or classes with standard accessors.

### D4. Connection refused to `localhost:<port>`
**Cause:** the server under test isn't started, or RestAssured points at the wrong port.
**Fix:** ensure `@BeforeAll` starts the server and sets `RestAssured.port` to the **actual**
bound port (these phases use a random port — read it back from the server).

---

## E. Quick diagnostic commands

```bash
docker ps                      # is the engine reachable? what's running?
docker version                 # client/server versions (spot the API mismatch in A2)
echo "$DOCKER_HOST"            # where tools think Docker is
docker pull postgres:16-alpine # warm the image cache
mvn dependency:tree            # find version clashes (C3)
mvn -X test                    # full debug output when stuck
```

---

## F. The mindset

When a containerized test fails, ask **in this order**:
1. Is the **engine** running and reachable? (A1)
2. Is there a **version/host** mismatch? (A2, A3)
3. Is it a **Maven fork** issue? (C1)
4. Only then suspect your **test code**.

90% of "Testcontainers is broken" turns out to be items 1–3 — environment, not code.

