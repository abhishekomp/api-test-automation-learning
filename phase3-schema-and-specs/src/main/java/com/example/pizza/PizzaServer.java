package com.example.pizza;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Phase 2 server: now STATEFUL, supporting the full CRUD set so we can practise
 * POST / PUT / DELETE with JSON request bodies.
 *
 *   GET    /pizzas          -> list
 *   GET    /pizzas/{id}     -> one (404 if missing)
 *   POST   /pizzas          -> create (201 + Location header)
 *   PUT    /pizzas/{id}     -> replace (200, or 404 if missing)
 *   DELETE /pizzas/{id}     -> delete (204, or 404 if missing)
 *
 * It stores each pizza as a JSON string keyed by id. We keep parsing trivial on purpose -
 * the focus is the TEST side, not the server.
 */
public class PizzaServer {

    private final Map<Integer, String> store = new LinkedHashMap<>();
    private final AtomicInteger idSeq = new AtomicInteger(2);
    private final HttpServer server;

    public PizzaServer() throws IOException {
        // Seed two pizzas.
        store.put(1, "{\"id\":1,\"name\":\"Margherita\",\"size\":\"MEDIUM\",\"price\":9.5}");
        store.put(2, "{\"id\":2,\"name\":\"Pepperoni\",\"size\":\"LARGE\",\"price\":12.0}");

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
        Integer id = isItem ? Integer.parseInt(path.substring("/pizzas/".length())) : null;

        switch (method) {
            case "GET" -> {
                if (isCollection) {
                    send(exchange, 200, "[" + String.join(",", store.values()) + "]");
                } else if (isItem && store.containsKey(id)) {
                    send(exchange, 200, store.get(id));
                } else {
                    send(exchange, 404, "{\"error\":\"pizza not found\"}");
                }
            }
            case "POST" -> {
                if (isCollection) {
                    int newId = idSeq.incrementAndGet();
                    String body = readBody(exchange);
                    // Inject the assigned id at the start of the JSON object.
                    String created = "{\"id\":" + newId + "," + body.trim().substring(1);
                    store.put(newId, created);
                    exchange.getResponseHeaders().add("Location", "/pizzas/" + newId);
                    send(exchange, 201, created);
                } else {
                    send(exchange, 405, "{\"error\":\"method not allowed\"}");
                }
            }
            case "PUT" -> {
                if (isItem && store.containsKey(id)) {
                    String body = readBody(exchange);
                    String updated = "{\"id\":" + id + "," + body.trim().substring(1);
                    store.put(id, updated);
                    send(exchange, 200, updated);
                } else {
                    send(exchange, 404, "{\"error\":\"pizza not found\"}");
                }
            }
            case "DELETE" -> {
                if (isItem && store.remove(id) != null) {
                    sendNoBody(exchange, 204);
                } else {
                    send(exchange, 404, "{\"error\":\"pizza not found\"}");
                }
            }
            default -> send(exchange, 405, "{\"error\":\"method not allowed\"}");
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendNoBody(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1); // -1 = no response body
        exchange.close();
    }
}

