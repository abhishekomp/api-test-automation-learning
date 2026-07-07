package com.example.pizza;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

/**
 * Phase 3: two professional habits.
 *
 *  1. JSON SCHEMA VALIDATION - assert the WHOLE response shape in one line:
 *       .body(matchesJsonSchemaInClasspath("pizza-schema.json"))
 *
 *  2. SPECIFICATIONS - define common request setup and common response checks ONCE,
 *     then reuse them. This removes copy-paste and makes intent obvious.
 */
class PizzaSchemaTest {

    private static PizzaServer server;

    // Reusable building blocks, created once.
    private static RequestSpecification jsonRequest;
    private static ResponseSpecification okJson;

    @BeforeAll
    static void setUp() throws Exception {
        server = new PizzaServer();
        int port = server.start();

        // A REQUEST spec: base URL, port, and "I send & accept JSON" - shared by every test.
        jsonRequest = new RequestSpecBuilder()
            .setBaseUri("http://localhost")
            .setPort(port)
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .build();

        // A RESPONSE spec: "expect 200 and JSON" - a common success contract.
        okJson = new ResponseSpecBuilder()
            .expectStatusCode(200)
            .expectContentType(ContentType.JSON)
            .build();
    }

    @AfterAll
    static void tearDown() {
        server.stop();
    }

    @Test
    void singlePizza_matchesItsJsonSchema() {
        given()
            .spec(jsonRequest)                  // reuse the request spec
            .when()
                .get("/pizzas/1")
            .then()
                .spec(okJson)                   // reuse the response spec (200 + JSON)
                .body(matchesJsonSchemaInClasspath("pizza-schema.json")); // whole-shape check
    }

    @Test
    void pizzaList_matchesItsJsonSchema() {
        given()
            .spec(jsonRequest)
            .when()
                .get("/pizzas")
            .then()
                .spec(okJson)
                .body(matchesJsonSchemaInClasspath("pizza-list-schema.json"));
    }

    @Test
    void schemaPlusFieldChecks_combineFreely() {
        // You can mix a schema check with specific field assertions.
        given()
            .spec(jsonRequest)
            .when()
                .get("/pizzas/2")
            .then()
                .spec(okJson)
                .body(matchesJsonSchemaInClasspath("pizza-schema.json"))
                .body("name", equalTo("Pepperoni"))
                .body("size", equalTo("LARGE"));
    }
}

