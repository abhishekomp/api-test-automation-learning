package com.example.pizza;

import io.restassured.RestAssured;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * Your FIRST RestAssured tests.
 *
 * The pattern is always GIVEN / WHEN / THEN:
 *   given()  - set up the request (headers, params, body) - empty here, we need nothing
 *   when()   - perform the HTTP call (get/post/put/delete)
 *   then()   - assert on the response (status code, body, headers)
 *
 * Before any test runs we start the PizzaServer on a random port and tell RestAssured
 * where to find it. After all tests, we stop it.
 */
class PizzaApiTest {

    private static PizzaServer server;

    @BeforeAll
    static void startServer() throws Exception {
        server = new PizzaServer();
        int port = server.start();

        // Tell RestAssured the base address of the API under test.
        // In a real job these come from config/environment, not hard-coded.
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @Test
    void getPizzaById_returns200AndCorrectName() {
        given()                                   // no setup needed for a simple GET
            .when()
                .get("/pizzas/1")                 // perform GET http://localhost:<port>/pizzas/1
            .then()
                .statusCode(200)                  // assert HTTP 200 OK
                .body("name", equalTo("Margherita"))   // assert the JSON field "name"
                .body("size", equalTo("MEDIUM"))
                .body("price", equalTo(9.5f));    // numbers parse as float by default
    }

    @Test
    void getMissingPizza_returns404() {
        given()
            .when()
                .get("/pizzas/999")
            .then()
                .statusCode(404)
                .body("error", equalTo("pizza not found"));
    }

    @Test
    void getAllPizzas_returnsTwoItems() {
        given()
            .when()
                .get("/pizzas")
            .then()
                .statusCode(200)
                // "size()" is a JsonPath/Groovy expression: the length of the JSON array.
                .body("size()", equalTo(2))
                // index into the array and read a field.
                .body("[0].name", equalTo("Margherita"));
    }
}

