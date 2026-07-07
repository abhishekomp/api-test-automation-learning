# Phase 3: JSON Schema Validation + Reusable Specifications

## Goal

By the end of this phase you will be able to:
- Validate an **entire response shape** in one assertion with **JSON Schema**
- Write a **JSON Schema** for an object and for an array
- Build reusable **RequestSpecification** / **ResponseSpecification** to kill copy-paste
- Combine a schema check with specific field assertions

New idea: two habits that separate a beginner suite from a professional one — **contract-level
validation** and **DRY (don't repeat yourself) setup**.

---

## The pom.xml — one new dependency, with a version warning

Open `pom.xml`. We added the schema validator:

```xml
<dependency>
    <groupId>io.rest-assured</groupId>
    <artifactId>json-schema-validator</artifactId>
    <version>5.4.0</version>     <!-- MUST match the rest-assured version -->
    <scope>test</scope>
</dependency>
```

**Real-world gotcha:** `json-schema-validator` is part of the RestAssured family. Its version
**must match** `rest-assured` (both `5.4.0` here). Mismatched versions cause subtle class
conflicts — a very common cause of "works on my machine" build failures. (This is exactly why
Phase 3 of the Maven path taught **BOMs/dependencyManagement** — they keep families in sync.)

> Note: **Specifications** (RequestSpec/ResponseSpec) need **no** dependency — they're built
> into rest-assured itself.

---

## Concept 1: JSON Schema validation

Instead of asserting every field, you validate the response against a **schema** — a
contract describing required fields, types, and allowed values. `src/test/resources/pizza-schema.json`:

```json
{
  "type": "object",
  "required": ["id", "name", "size", "price"],
  "properties": {
    "id":    { "type": "integer" },
    "size":  { "type": "string", "enum": ["SMALL", "MEDIUM", "LARGE"] },
    ...
  }
}
```

One line validates the whole thing:
```java
.body(matchesJsonSchemaInClasspath("pizza-schema.json"))
```

This catches **missing fields, wrong types, and bad enum values** automatically — including
fields you forgot to assert on. It's the closest thing to "contract testing" you get for free.

## Concept 2: Specifications (DRY setup)

Notice every previous test repeated `baseURI`, `port`, `contentType`, `statusCode(200)`…
Specifications define those **once**:

```java
RequestSpecification jsonRequest = new RequestSpecBuilder()
    .setBaseUri("http://localhost").setPort(port)
    .setContentType(JSON).setAccept(JSON).build();

ResponseSpecification okJson = new ResponseSpecBuilder()
    .expectStatusCode(200).expectContentType(JSON).build();
```
and reuse them:
```java
given().spec(jsonRequest).when().get("/pizzas/1").then().spec(okJson)...
```
Change a base URL or a common expectation in **one place** and every test follows. This is
how real suites stay maintainable across hundreds of tests.

---

## Step 1: Run the tests

```bash
cd phase3-schema-and-specs
mvn clean test
```
Expected: `Tests run: 3, Failures: 0`, `BUILD SUCCESS`.

---

## Step 2: Break the schema on purpose

In `pizza-schema.json`, change `"price": { "type": "number" }` to `"type": "string"`.
Run `mvn test`. The schema validation now **fails** because the API returns a number, not a
string:
```
error: instance type (number) does not match any allowed primitive type (string)
```
This proves the schema is genuinely validating the live response. Revert it.

Now make the API "break the contract": in `PizzaServer`, change a seeded pizza's `size` to
`"HUGE"` (not in the enum) and run the list test — the schema catches the invalid enum value
even though no field assertion mentions `size`. Revert.

---

## Step 3: When to use schema vs field assertions

| Use | For |
|---|---|
| **Schema validation** | guaranteeing overall structure/types/enums; catching regressions in shape |
| **Field assertions** | checking specific business values (`name == "Pepperoni"`) |
| **Both** | the strongest tests — structure *and* key values (see the third test) |

---

## What You Now Know

- `matchesJsonSchemaInClasspath(...)` validates the **whole response** against a contract
- A JSON Schema declares **required fields, types, and enums**
- RequestSpec/ResponseSpec **centralise** common setup and checks (DRY)
- Family libraries (`rest-assured` + `json-schema-validator`) must share a **version**
- Schema + field assertions complement each other

---

## One Question to Think About

> Your tests are solid locally. But how does a team make sure they run **automatically on
> every push/PR**, on a clean machine, so nobody merges a change that breaks the API tests?

That is **Phase 4: Continuous Integration with GitHub Actions** — the same "fail the build
in CI" idea from the Maven path, applied to your API suite.

👉 [Move to Phase 4](../phase4-github-actions-ci/README.md)

