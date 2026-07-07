package com.example.pizza;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 1: the techniques you need for real APIs.
 *   - queryParam()  : add ?key=value
 *   - pathParam()   : fill in /pizzas/{id} safely
 *   - header()      : send request headers
 *   - response headers : assert on what the server returns
 *   - extract()     : pull a value OUT of a response to use later (request chaining)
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

    // ---------- Query parameters ----------

    @Test
    void queryParam_filtersTheMenuBySize() {
        given()
            .queryParam("size", "LARGE")          // builds GET /pizzas?size=LARGE
            .when()
                .get("/pizzas")
            .then()
                .statusCode(200)
                .body("size()", equalTo(1))       // only one LARGE pizza
                .body("[0].name", equalTo("Pepperoni"));
    }

    // ---------- Path parameters ----------

    @Test
    void pathParam_fillsInTheIdSafely() {
        given()
            .pathParam("id", 1)                   // replaces {id} in the path template
            .when()
                .get("/pizzas/{id}")
            .then()
                .statusCode(200)
                .body("name", equalTo("Margherita"));
    }

    // ---------- Request + response headers ----------

    @Test
    void requestHeaderIsEchoedAndServerSetsItsOwnHeader() {
        given()
            .header("X-Trace-Id", "abc-123")      // we send a header
            .when()
                .get("/pizzas/1")
            .then()
                .statusCode(200)
                .header("X-Trace-Id", "abc-123")  // server echoed our header back
                .header("X-Powered-By", "PizzaServer"); // server's own header
    }

    // ---------- Extracting a single value ----------

    @Test
    void extract_pullsAValueOutOfTheResponse() {
        // extract().path(...) returns the value so you can use it in plain Java.
        float price = given()
            .when()
                .get("/pizzas/2")
            .then()
                .statusCode(200)
            .extract().path("price");

        assertEquals(12.0f, price);
    }

    // ---------- Request chaining (extract from one call, use in the next) ----------

    @Test
    void chaining_useAnIdFromTheListToFetchOnePizza() {
        // 1) Get the menu and extract the id of the first pizza.
        int firstId = given()
            .when()
                .get("/pizzas")
            .then()
                .statusCode(200)
            .extract().path("[0].id");

        // 2) Use that id in a second request.
        given()
            .pathParam("id", firstId)
            .when()
                .get("/pizzas/{id}")
            .then()
                .statusCode(200)
                .body("id", equalTo(firstId));
    }

    // ---------- Extracting the whole Response object ----------

    @Test
    void extractWholeResponse_forRicherChecks() {
        Response response = given()
            .when()
                .get("/pizzas")
            .then()
                .statusCode(200)
            .extract().response();

        // Now you can use plain Java/JUnit on the extracted data.
        List<String> names = response.jsonPath().getList("name");
        assertTrue(names.contains("Margherita"));
        assertEquals("application/json", response.getContentType());
        // You can still use Hamcrest too:
        response.then().body("name", hasSize(2));
    }
}

