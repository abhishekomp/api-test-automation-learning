package com.example.pizza;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * The HTTP layer: a REST API for pizzas, backed by a real database (PizzaRepository).
 *
 * This is the realistic shape of a microservice: HTTP in front, a database behind.
 * Jackson (ObjectMapper) converts between JSON and Pizza objects on the server side.
 */
public class PizzaServer {

    private final HttpServer server;
    private final PizzaRepository repo;
    private final ObjectMapper json = new ObjectMapper();

    public PizzaServer(PizzaRepository repo) throws IOException {
        this.repo = repo;
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/pizzas", this::handle);
    }

    public int start() {
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        boolean isCollection = path.equals("/pizzas");
        boolean isItem = path.matches("/pizzas/\\d+");

        try {
            if (method.equals("GET") && isCollection) {
                send(exchange, 200, json.writeValueAsString(repo.findAll()));
            } else if (method.equals("GET") && isItem) {
                int id = id(path);
                Optional<Pizza> found = repo.findById(id);
                if (found.isPresent()) {
                    send(exchange, 200, json.writeValueAsString(found.get()));
                } else {
                    send(exchange, 404, "{\"error\":\"pizza not found\"}");
                }
            } else if (method.equals("POST") && isCollection) {
                Pizza incoming = json.readValue(exchange.getRequestBody(), Pizza.class);
                Pizza created = repo.insert(incoming);
                exchange.getResponseHeaders().add("Location", "/pizzas/" + created.id());
                send(exchange, 201, json.writeValueAsString(created));
            } else {
                send(exchange, 404, "{\"error\":\"unknown route\"}");
            }
        } catch (Exception e) {
            send(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private static int id(String path) {
        return Integer.parseInt(path.substring("/pizzas/".length()));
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

