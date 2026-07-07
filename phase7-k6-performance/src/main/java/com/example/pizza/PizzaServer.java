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
 * The pizza API under load test. Same in-memory CRUD as Phase 2, but it binds to a
 * KNOWN, fixed port so an external tool (k6) can target a stable URL like
 * http://localhost:8080.
 *
 * It also uses a small thread pool so it can handle many concurrent virtual users.
 */
public class PizzaServer {

    private final Map<Integer, String> store = new LinkedHashMap<>();
    private final AtomicInteger idSeq = new AtomicInteger(2);
    private final HttpServer server;

    public PizzaServer(int port) throws IOException {
        store.put(1, "{\"id\":1,\"name\":\"Margherita\",\"size\":\"MEDIUM\",\"price\":9.5}");
        store.put(2, "{\"id\":2,\"name\":\"Pepperoni\",\"size\":\"LARGE\",\"price\":12.0}");

        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/pizzas", this::handle);
        // A pool so concurrent virtual users don't queue behind a single thread.
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(16));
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
                    String created = "{\"id\":" + newId + "," + body.trim().substring(1);
                    store.put(newId, created);
                    exchange.getResponseHeaders().add("Location", "/pizzas/" + newId);
                    send(exchange, 201, created);
                } else {
                    send(exchange, 405, "{\"error\":\"method not allowed\"}");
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
}

