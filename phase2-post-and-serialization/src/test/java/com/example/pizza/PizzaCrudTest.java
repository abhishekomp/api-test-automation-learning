package com.example.pizza;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Phase 2: writing data (POST/PUT/DELETE) and letting Jackson do the JSON work.
 *
 * Key new calls:
 *   .contentType(ContentType.JSON)  : declare we're sending JSON
 *   .body(pizzaObject)              : RestAssured serializes the POJO to JSON (via Jackson)
 *   .extract().as(Pizza.class)      : RestAssured deserializes the response into a POJO
 */
class PizzaCrudTest {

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
    void post_createsAPizza_returns201AndLocation() {
        Pizza newPizza = Pizza.newPizza("Hawaiian", "LARGE", 11.0);

        given()
            .contentType(ContentType.JSON)   // we are sending JSON
            .body(newPizza)                  // POJO -> JSON automatically (Jackson)
            .when()
                .post("/pizzas")
            .then()
                .statusCode(201)
                .header("Location", notNullValue())   // server told us where it lives
                .body("id", notNullValue())            // server assigned an id
                .body("name", equalTo("Hawaiian"))
                .body("price", equalTo(11.0f));
    }

    @Test
    void post_thenGet_roundTripsThroughPojos() {
        // 1) Create, and DESERIALIZE the response straight into a Pizza object.
        Pizza created = given()
            .contentType(ContentType.JSON)
            .body(Pizza.newPizza("Veggie", "MEDIUM", 10.0))
            .when()
                .post("/pizzas")
            .then()
                .statusCode(201)
            .extract().as(Pizza.class);     // JSON -> POJO automatically

        assertNotNull(created.id());
        assertEquals("Veggie", created.name());

        // 2) Fetch it back by its new id and deserialize again.
        Pizza fetched = given()
            .pathParam("id", created.id())
            .when()
                .get("/pizzas/{id}")
            .then()
                .statusCode(200)
            .extract().as(Pizza.class);

        // The created and fetched objects should be identical (records give us equals()).
        assertEquals(created, fetched);
    }

    @Test
    void put_updatesAnExistingPizza() {
        given()
            .contentType(ContentType.JSON)
            .pathParam("id", 1)
            .body(new Pizza(1, "Margherita Deluxe", "LARGE", 13.5))
            .when()
                .put("/pizzas/{id}")
            .then()
                .statusCode(200)
                .body("name", equalTo("Margherita Deluxe"))
                .body("price", equalTo(13.5f));
    }

    @Test
    void delete_removesPizza_thenGetReturns404() {
        // Create one to delete (so we don't disturb the seeded data).
        int id = given()
            .contentType(ContentType.JSON)
            .body(Pizza.newPizza("Temp", "SMALL", 5.0))
            .when().post("/pizzas")
            .then().statusCode(201)
            .extract().path("id");

        // Delete it -> 204 No Content.
        given()
            .pathParam("id", id)
            .when().delete("/pizzas/{id}")
            .then().statusCode(204);

        // It's gone -> 404.
        given()
            .pathParam("id", id)
            .when().get("/pizzas/{id}")
            .then().statusCode(404);
    }
}

