package com.example.pizza;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * A tiny "system under test" — a real HTTP REST API for pizzas.
 *
 * It uses the JDK's BUILT-IN web server (com.sun.net.httpserver.HttpServer), so this
 * learning project needs ZERO server dependencies. That keeps the pom.xml focused purely
 * on the TESTING tools (RestAssured, JUnit), which is the whole point of these phases.
 *
 * In a real job, this server is replaced by the actual microservice you are testing.
 * Your RestAssured tests would not change — they just point at a different URL.
 */
public class PizzaServer {

    private final HttpServer server;

    public PizzaServer() throws IOException {
        // Port 0 = "pick any free port". This avoids clashes when tests run in parallel/CI.
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/pizzas", PizzaServer::handlePizzas);
    }

    /** Starts the server and returns the actual port it bound to. */
    public int start() {
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }

    private static void handlePizzas(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (method.equals("GET") && path.equals("/pizzas")) {
            // The whole menu.
            send(exchange, 200, """
                [
                  {"id":1,"name":"Margherita","size":"MEDIUM","price":9.5,"toppings":["cheese","tomato"]},
                  {"id":2,"name":"Pepperoni","size":"LARGE","price":12.0,"toppings":["cheese","pepperoni"]}
                ]""");
        } else if (method.equals("GET") && path.matches("/pizzas/\\d+")) {
            String id = path.substring("/pizzas/".length());
            if (id.equals("1")) {
                send(exchange, 200, """
                    {"id":1,"name":"Margherita","size":"MEDIUM","price":9.5,"toppings":["cheese","tomato"]}""");
            } else if (id.equals("2")) {
                send(exchange, 200, """
                    {"id":2,"name":"Pepperoni","size":"LARGE","price":12.0,"toppings":["cheese","pepperoni"]}""");
            } else {
                send(exchange, 404, """
                    {"error":"pizza not found"}""");
            }
        } else {
            send(exchange, 404, """
                {"error":"unknown route"}""");
        }
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}

