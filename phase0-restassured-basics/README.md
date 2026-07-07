# Phase 0: REST Assured Basics

## Goal

By the end of this phase you will be able to:
- Explain what **REST Assured** is and when to use it
- Write a test using the **given() / when() / then()** pattern
- Assert on **status code** and **JSON body fields**
- Understand the minimal **pom.xml** that makes it work

New idea: call a real HTTP API from a test and assert on its response — the core daily job
of a backend test automation engineer.

---

## The pom.xml — read this first

> In these phases the pom is the most important thing to understand: it is what turns a
> folder of Java files into a runnable test project. Open `pom.xml` and read its comments.

Only **two** dependencies are needed:

```xml
<dependency>
    <groupId>io.rest-assured</groupId>
    <artifactId>rest-assured</artifactId>
    <version>5.4.0</version>
    <scope>test</scope>          <!-- only used by test code, not shipped -->
</dependency>
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>5.10.3</version>
    <scope>test</scope>
</dependency>
```

Key points:
- **rest-assured** is the whole API-testing toolkit. It *transitively* pulls in **Hamcrest**
  (the matcher library — `equalTo()`, `hasItem()`, …) and a **JSON path** engine, so you
  don't declare those yourself. Run `mvn dependency:tree` to see them.
- **junit-jupiter** is the engine that finds and runs your `@Test` methods.
- There is **no web-server dependency** — our system-under-test (`PizzaServer`) uses the
  JDK's built-in `HttpServer`. The pom stays 100% about *testing*.
- **surefire** (the test-runner plugin) runs everything in the `test` phase.

---

## What is REST Assured?

A Java library for testing HTTP/REST APIs with a readable DSL. Instead of manually opening
connections and parsing JSON, you write:

```java
given().when().get("/pizzas/1").then().statusCode(200).body("name", equalTo("Margherita"));
```

| Step | Means |
|---|---|
| `given()` | set up the request (headers, query params, body, auth) |
| `when()` | perform the HTTP call (`get`, `post`, `put`, `delete`, …) |
| `then()` | assert on the response (status, body, headers, time) |

This **Given/When/Then** shape will feel familiar from Cucumber — same idea, at the HTTP level.

---

## The System Under Test

`PizzaServer` (in `src/main/java`) is a tiny real REST API:
- `GET /pizzas` → the menu (a JSON array)
- `GET /pizzas/{id}` → one pizza, or `404` if it doesn't exist

It starts on a **random free port** so parallel/CI runs never clash. In a real job you'd
delete this and point RestAssured at the actual service URL — *the tests wouldn't change*.

---

## Step 1: Run the tests

```bash
cd phase0-restassured-basics
mvn clean test
```
Expected: `Tests run: 3, Failures: 0`, `BUILD SUCCESS`.

---

## Step 2: Read `PizzaApiTest.java`

Three things are happening:

1. **`@BeforeAll`** starts the server and tells RestAssured where it is:
   ```java
   RestAssured.baseURI = "http://localhost";
   RestAssured.port = port;          // the random port the server picked
   ```
2. Each **`@Test`** is one given/when/then scenario.
3. The body assertions use **JSON path** expressions:
   ```java
   .body("name", equalTo("Margherita"))   // field "name"
   .body("size()", equalTo(2))            // array length
   .body("[0].name", equalTo("Margherita"))  // first element's name
   ```

`equalTo(...)` is a **Hamcrest matcher**. RestAssured pairs a path with a matcher: *"the
value at this path should match this matcher."*

---

## Step 3: Break it on purpose

Change an assertion to something wrong:
```java
.body("name", equalTo("Hawaiian"))
```
Run `mvn test`. It fails with a precise message:
```
JSON path name doesn't match.
Expected: Hawaiian
  Actual: Margherita
```
That clear diff is a big reason teams like RestAssured. Revert it.

## Step 4: Experiment with the float gotcha

The price assertion is `equalTo(9.5f)` (a **float**), not `9.5` (a double). Change it to
`equalTo(9.5)` and watch it fail — JSON numbers deserialize to `Float` by default in
RestAssured. This is a classic beginner trap worth feeling once. Put the `f` back.

---

## What You Now Know

- REST Assured tests HTTP APIs with the **given/when/then** DSL
- You assert on **status code** with `statusCode(...)` and on the body with `body(path, matcher)`
- **JSON path** expressions read fields, array lengths (`size()`), and indices (`[0]`)
- `equalTo()` is a **Hamcrest** matcher (pulled in transitively by rest-assured)
- The pom needs only **rest-assured + junit** — no server dependency

---

## One Question to Think About

> Our calls were simple `GET /pizzas/1`. Real APIs need **query parameters**, **headers**,
> and you often need to **pull a value out** of one response to use in the next call. How do
> you do those in RestAssured?

That is **Phase 1: parameters, headers, and extracting responses**.

👉 [Move to Phase 1](../phase1-params-and-extracting/README.md)

