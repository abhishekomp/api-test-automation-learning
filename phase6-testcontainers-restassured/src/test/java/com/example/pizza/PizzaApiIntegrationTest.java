package com.example.pizza;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;

/**
 * THE CAPSTONE: a full end-to-end API test.
 *
 *   RestAssured  ->  HTTP  ->  PizzaServer  ->  JDBC  ->  REAL Postgres (in a container)
 *
 * Everything you learned comes together:
 *   - Testcontainers (Phase 5) starts a real Postgres
 *   - we wire our PizzaServer to that database
 *   - RestAssured (Phases 0-3) tests the HTTP API end to end
 *
 * This is exactly how a real microservice integration test is structured - and very close
 * to what boost-system-test does (tests hit a real running service, not a mock).
 *
 * REQUIRES DOCKER. See Phase 5's README for the Colima environment setup.
 */
@Testcontainers
class PizzaApiIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("pizzashop")
            .withUsername("test")
            .withPassword("test");

    private static PizzaServer server;

    @BeforeAll
    static void startEverything() throws Exception {
        // 1) The Postgres container is already running (Testcontainers started it).
        //    Point our repository at it, create the schema, and seed one pizza.
        PizzaRepository repo = new PizzaRepository(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        repo.initSchema();
        repo.insert(Pizza.newPizza("Margherita", "MEDIUM", 9.5));

        // 2) Start the HTTP server on top of that database.
        server = new PizzaServer(repo);

        // 3) Aim RestAssured at the server.
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = server.start();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @Test
    void getSeededPizza_readsFromTheRealDatabase() {
        given()
            .when().get("/pizzas/1")
            .then()
                .statusCode(200)
                .body("name", equalTo("Margherita"))
                .body("size", equalTo("MEDIUM"));
    }

    @Test
    void postPizza_persistsToDb_thenReadBack() {
        // CREATE via the API (this INSERTs into real Postgres).
        int newId = given()
            .contentType(ContentType.JSON)
            .body(Pizza.newPizza("Pepperoni", "LARGE", 12.0))
            .when().post("/pizzas")
            .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .body("id", notNullValue())
            .extract().path("id");

        // READ it back via the API (this SELECTs from real Postgres).
        given()
            .pathParam("id", newId)
            .when().get("/pizzas/{id}")
            .then()
                .statusCode(200)
                .body("name", equalTo("Pepperoni"))
                .body("price", equalTo(12.0f));
    }

    @Test
    void listPizzas_returnsAllRows() {
        given()
            .when().get("/pizzas")
            .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(1))
                .body("name", org.hamcrest.Matchers.hasItem("Margherita"));
    }

    @Test
    void missingPizza_returns404() {
        given().when().get("/pizzas/9999").then().statusCode(404);
    }
}

