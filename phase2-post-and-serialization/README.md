# Phase 2: POST / PUT / DELETE + Serialization (POJO ↔ JSON)

## Goal

By the end of this phase you will be able to:
- Send **POST / PUT / DELETE** requests with a JSON **body**
- Let RestAssured **serialize a Java object → JSON** request (`.body(pojo)`)
- Let RestAssured **deserialize a JSON response → Java object** (`.extract().as(Pizza.class)`)
- Assert on **201/204** and the **Location** header
- Run a full **create → read → update → delete** flow

New idea: writing data and treating requests/responses as **Java objects**, not strings.

---

## The pom.xml — one new dependency, and why

Open `pom.xml`. We added exactly one library:

```xml
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
    <version>2.17.2</version>
    <scope>test</scope>
</dependency>
```

**Why it's needed:** RestAssured's `.body(object)` and `.extract().as(Class)` need a JSON
**object mapper** to convert between Java objects and JSON. RestAssured doesn't ship one —
it *detects* whichever is on the classpath. **Jackson** is the de-facto standard (it's also
what Spring uses). Remove this dependency and object mapping fails at runtime.

> Lesson: a library (RestAssured) can have an **optional** capability that only activates
> when a companion library (Jackson) is present. Recognising these pairings is a real skill.

---

## The POJO

`Pizza` is a Java **record** (`src/test/java`), and records are Jackson-friendly out of the box:

```java
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Pizza(Integer id, String name, String size, Double price) { ... }
```

`@JsonInclude(NON_NULL)` omits null fields when serializing — so a *new* pizza (with
`id == null`) doesn't send an `id`, letting the server assign one. Records also give us
`equals()` for free, which we use to compare created vs fetched objects.

---

## Step 1: Run the tests

```bash
cd phase2-post-and-serialization
mvn clean test
```
Expected: `Tests run: 4, Failures: 0`, `BUILD SUCCESS`.

---

## Step 2: Serialize a POJO into a request

```java
Pizza newPizza = Pizza.newPizza("Hawaiian", "LARGE", 11.0);

given()
    .contentType(ContentType.JSON)   // declare the body is JSON
    .body(newPizza)                  // POJO -> JSON (Jackson does this)
    .when().post("/pizzas")
    .then().statusCode(201)
           .header("Location", notNullValue());
```
You never wrote a JSON string. `.contentType(JSON)` + `.body(object)` is the idiomatic way
to send a request body.

## Step 3: Deserialize a response into a POJO

```java
Pizza created = given()...post("/pizzas").then().statusCode(201)
                  .extract().as(Pizza.class);   // JSON -> POJO
```
Now `created.id()`, `created.name()` are plain Java. The round-trip test creates a pizza,
fetches it by its returned id, and asserts `created.equals(fetched)`.

## Step 4: HTTP status codes that matter

| Operation | Expected status | Why |
|---|---|---|
| `POST` create | **201 Created** (+ `Location`) | a new resource was made |
| `PUT` update | **200 OK** | the resource was replaced |
| `DELETE` | **204 No Content** | success, nothing to return |
| GET missing | **404 Not Found** | resource doesn't exist |

Knowing the correct codes (and testing them) is core API-testing knowledge interviewers probe.

---

## Step 5: Break it on purpose

Comment out `.contentType(ContentType.JSON)` in the create test and run `mvn test`. Depending
on the server, the body may not be treated as JSON and the assertions fail. This shows that
**declaring the content type is part of a correct request**, not an optional nicety. Restore it.

Then try removing the **jackson-databind** dependency from the pom and rebuild — object
mapping breaks, proving the pom lesson above. Restore it.

---

## What You Now Know

- `POST`/`PUT`/`DELETE` with `.contentType(JSON).body(object)`
- RestAssured **serializes** POJOs and **deserializes** responses via **Jackson**
- `@JsonInclude(NON_NULL)` controls what gets sent
- Correct status codes: 201 (+Location), 200, 204, 404
- A full **CRUD flow** using request chaining (from Phase 1)

---

## One Question to Think About

> Asserting field-by-field is fine, but what if you want to guarantee the **whole response
> shape** is correct (all required fields, right types) without listing every field? And how
> do you avoid repeating `baseURI`, `contentType`, and common checks in every single test?

That is **Phase 3: JSON Schema validation + reusable request/response specifications**.

👉 [Move to Phase 3](../phase3-schema-and-specs/README.md)

