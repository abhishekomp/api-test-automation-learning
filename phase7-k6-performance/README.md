# Phase 7: Performance Testing with k6

## Goal

By the end of this phase you will be able to:
- Explain what **performance testing** is and the common test types (smoke, load, stress, soak)
- Write a **k6** test in JavaScript with **checks** and **thresholds**
- Turn performance into a **pass/fail quality gate** (k6 exits non-zero on breach → CI fails)
- Read the key metrics: **p95/p99 latency**, **error rate**, **throughput (req/s)**

New idea: until now you tested *correctness* (does it return the right answer?). Performance
testing asks *is it fast and stable enough under load?* — a skill many Swedish QA/SDET ads list.

> This phase uses **k6**, a separate command-line tool. Java/Maven here only **runs the API**
> under test; the performance tests live in the `k6/` folder as `.js` files.

---

## What is performance testing? (the vocabulary)

| Type | Question it answers | This phase |
|---|---|---|
| **Smoke** | does it work under *tiny* load? (1 user) | `k6/smoke.js` |
| **Load** | does it meet targets under *expected* load? | `k6/load.js` |
| **Stress** | where does it break (beyond expected)? | (extend load.js) |
| **Soak** | does it stay healthy over a *long* time? (memory leaks) | (long hold stage) |

Run a **smoke** test first (cheap, catches obvious breakage), then a **load** test with
thresholds.

---

## The pom.xml — why it's so small

Open `pom.xml`. There are **no test dependencies** — because the performance test isn't Java.
The only plugin is **exec-maven-plugin**, which lets you start the API server with one command:

```xml
<plugin>
    <groupId>org.codehaus.mojo</groupId>
    <artifactId>exec-maven-plugin</artifactId>
    <version>3.5.0</version>
    <configuration>
        <mainClass>com.example.pizza.Main</mainClass>
    </configuration>
</plugin>
```

> Lesson: not every testing tool is a Java library. k6 is an external binary; Maven's job
> here is just to **run the thing being tested**.

---

## Step 0: Install k6

```bash
# macOS
brew install k6
# Linux (Debian/Ubuntu): see https://k6.io/docs/get-started/installation/
k6 version
```

## Step 1: Start the API (terminal 1)

```bash
cd phase7-k6-performance
mvn -q compile exec:java
# -> "Pizza API listening on http://localhost:8080"
```
Leave this running. (Custom port: `mvn -q compile exec:java -Dexec.args="9090"`.)

## Step 2: Run the smoke test (terminal 2)

```bash
cd phase7-k6-performance
k6 run k6/smoke.js
```
You'll see `checks_succeeded...: 100.00%`. The smoke test just confirms the API behaves
correctly under 1 user before you pile on load.

## Step 3: Run the load test

```bash
k6 run k6/load.js
```
This ramps to **20 virtual users**, holds, then ramps down, while enforcing **thresholds**.
At the end you get a summary like:
```
✓ 'p(95)<500'    p(95)=0.9ms
✓ 'rate<0.01'    http_req_failed rate=0.00%
✓ 'rate>0.99'    checks rate=100.00%
http_reqs ...... 3330  ~95/s
```
If every threshold passes, **k6 exits 0** (green). If any breaches, **k6 exits non-zero** —
which is how you wire it into CI as a quality gate.

---

## The two key concepts in the scripts

### 1. `checks` — measured assertions
```js
check(res, { 'status is 200': (r) => r.status === 200 });
```
Unlike a unit-test assertion, a failed `check` **does not stop** the test — it's *recorded* as
a rate you can threshold on. (You want the load test to keep running and *measure* failures.)

### 2. `thresholds` — the pass/fail gate
```js
thresholds: {
  http_req_failed:   ['rate<0.01'],               // < 1% errors
  http_req_duration: ['p(95)<500', 'p(99)<1000'], // tail latency in ms
  checks:            ['rate>0.99'],               // > 99% checks pass
}
```
**This is the heart of performance testing as a gate.** "p(95)<500" means *95% of requests
must complete under 500 ms*. Percentiles (p95/p99) matter more than averages because a good
average can still hide a slow, painful tail.

### Reading the metrics
| Metric | Meaning |
|---|---|
| `http_req_duration` | response time; look at **p(95)/p(99)**, not just avg |
| `http_req_failed` | error rate (non-2xx/3xx, timeouts) |
| `http_reqs` | total requests and **throughput** (req/s) |
| `vus` | concurrent virtual users at a moment |
| `checks` | % of your `check()` assertions that passed |

---

## Step 4: Break it on purpose

Make the threshold impossible and watch the gate fail:
```js
http_req_duration: ['p(95)<0.0001'],   // 0.1 microseconds - nothing is this fast
```
Run `k6 run k6/load.js`; the run ends with a red threshold and **non-zero exit code**:
```
✗ 'p(95)<0.0001' p(95)=0.9ms
```
That non-zero exit is exactly what fails a CI job. Revert it.

To feel a *real* regression, add an artificial delay in `PizzaServer.handle` (e.g.
`Thread.sleep(50)`) and re-run — watch p95 climb and the threshold start to fail.

---

## Step 5: Performance in CI (concept)

Because k6 exits non-zero on a breached threshold, a CI job can gate merges on performance:
```yaml
# sketch of a CI step
- name: Start API
  run: mvn -q -pl phase7-k6-performance compile exec:java &
- name: Performance gate
  run: k6 run phase7-k6-performance/k6/load.js   # fails the job if thresholds breach
```
(There's an official `grafana/setup-k6-action` for GitHub Actions.) This is the same
"fail-the-build-on-a-rule" idea as enforcer/jacoco in the Maven path — applied to speed.

---

## What You Now Know

- Performance test types: **smoke, load, stress, soak**
- k6 basics: `options` (vus/stages), `check()`, `thresholds`
- **Thresholds** turn performance into a **pass/fail gate** (non-zero exit → CI fails)
- Read **p95/p99 latency**, **error rate**, **throughput** — not just averages
- k6 is an external tool; Maven just runs the service under test

---

## Where to go next

You've now covered correctness (RestAssured), automation (CI), realism (Testcontainers), and
speed (k6). The natural next step on your `CAREER_PLAN.md` is **contract testing (Pact)** —
verifying that a consumer and provider agree on the API contract. 

See the top-level [LEARNING_PATH.md](../LEARNING_PATH.md) for the full recap, and
[TROUBLESHOOTING.md](../TROUBLESHOOTING.md) for common Docker/Testcontainers fixes.

