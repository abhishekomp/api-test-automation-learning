# Phase 1: Parameters, Headers & Extracting Responses

## Goal

By the end of this phase you will be able to:
- Add **query parameters** (`?size=LARGE`) and **path parameters** (`/pizzas/{id}`)
- Send **request headers** and assert on **response headers**
- **Extract** a value from a response and reuse it (request **chaining**)
- Extract the whole **Response** object for richer, plain-Java checks

New idea: everything a *real* API call needs beyond a bare GET — and how to pass data
between calls (the foundation of end-to-end test flows).

---

## The pom.xml — unchanged on purpose

Open `pom.xml`: **identical dependencies to Phase 0** (rest-assured + junit). This phase
adds **no new libraries** — only new RestAssured *techniques*. An important lesson:
you can build a large, capable API test suite with just these two dependencies.

---

## The Techniques

| Technique | Code | Builds |
|---|---|---|
| Query param | `.queryParam("size", "LARGE")` | `GET /pizzas?size=LARGE` |
| Path param | `.pathParam("id", 1)` + `.get("/pizzas/{id}")` | `GET /pizzas/1` |
| Request header | `.header("X-Trace-Id", "abc-123")` | sends the header |
| Response header assert | `.then().header("X-Powered-By", "PizzaServer")` | checks the returned header |
| Extract a value | `.extract().path("price")` | returns the Java value |
| Extract Response | `.extract().response()` | returns the whole response object |

### Why `pathParam` instead of string concatenation?
You *could* write `.get("/pizzas/" + id)`, but `pathParam` handles URL-encoding and keeps
the path template readable — the professional habit.

---

## Step 1: Run the tests

```bash
cd phase1-params-and-extracting
mvn clean test
```
Expected: `Tests run: 6, Failures: 0`, `BUILD SUCCESS`.

---

## Step 2: The most important idea — request chaining

Real test flows rarely use a single call. You **create** something, get back its id, then
**read/update/delete** it. `extract()` is how you carry a value from one call to the next:

```java
int firstId = given().when().get("/pizzas")
                 .then().statusCode(200)
                 .extract().path("[0].id");          // pull the id OUT

given().pathParam("id", firstId)
       .when().get("/pizzas/{id}")
       .then().statusCode(200).body("id", equalTo(firstId));   // use it
```

You'll lean on this constantly in Phase 2, where you POST a new pizza and then fetch it by
its returned id.

---

## Step 3: extract() vs then().body()

Two valid styles — know when to use each:

| Style | Use when |
|---|---|
| `.then().body("name", equalTo("X"))` | a straightforward assertion on the response |
| `var x = ...extract().path("name")` | you need the **value** for logic or a later call |
| `Response r = ...extract().response()` | you need many fields, or plain JUnit/Java checks |

The last test shows the `Response` style: `response.jsonPath().getList("name")`,
`response.getContentType()`, and you can even re-enter the RestAssured world with
`response.then().body(...)`.

---

## Step 4: Break it on purpose

In `queryParam_filtersTheMenuBySize`, change `"LARGE"` to `"MEDIUM"`. The server now returns
the Margherita, so `[0].name` is `"Margherita"` and the `equalTo("Pepperoni")` assertion
fails. This proves your query parameter actually reached the server and changed the result.
Revert it.

---

## What You Now Know

- `queryParam` / `pathParam` build correct, encoded URLs
- `header(...)` sends request headers; `then().header(...)` asserts response headers
- `extract().path(...)` returns a value; `extract().response()` returns the full response
- **Request chaining** carries data between calls — the basis of e2e flows
- Still only **two dependencies** — technique, not tooling

---

## One Question to Think About

> So far we only **read** data (GET). Real APIs let you **create** and **change** data with
> POST/PUT/DELETE, sending a JSON **body**. Writing JSON by hand is error-prone — can we send
> a **Java object** and get one back automatically?

That is **Phase 2: POST/PUT/DELETE + serialization (POJO ↔ JSON)**.

👉 [Move to Phase 2](../phase2-post-and-serialization/README.md)

