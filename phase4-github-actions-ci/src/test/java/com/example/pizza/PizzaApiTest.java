package com.example.pizza;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

/**
 * A representative API test suite that the CI pipeline (.github/workflows/ci.yml) runs
 * automatically. Nothing new in the test techniques - the lesson is in the YAML and README.
 */
class PizzaApiTest {

    private static PizzaServer server;

    @BeforeAll
    static void startServer() throws Exception {
        server = new PizzaServer();
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = server.start();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @Test
    void getPizza_returns200() {
        given().when().get("/pizzas/1")
            .then().statusCode(200).body("name", equalTo("Margherita"));
    }

    @Test
    void createPizza_returns201() {
        given()
            .contentType(ContentType.JSON)
            .body(Pizza.newPizza("Hawaiian", "LARGE", 11.0))
            .when().post("/pizzas")
            .then().statusCode(201).body("id", notNullValue());
    }

    @Test
    void missingPizza_returns404() {
        given().when().get("/pizzas/999").then().statusCode(404);
    }
}

