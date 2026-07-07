package com.example.pizza;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Phase 1 server: adds QUERY PARAMETERS and HEADER handling so we can practise them.
 *
 *   GET /pizzas?size=LARGE   -> filter the menu by size (query parameter)
 *   GET /pizzas/{id}         -> one pizza; echoes the request header "X-Trace-Id" back,
 *                               and always sets a response header "X-Powered-By".
 */
public class PizzaServer {

    private static final String MARGHERITA =
        "{\"id\":1,\"name\":\"Margherita\",\"size\":\"MEDIUM\",\"price\":9.5}";
    private static final String PEPPERONI =
        "{\"id\":2,\"name\":\"Pepperoni\",\"size\":\"LARGE\",\"price\":12.0}";

    private final HttpServer server;

    public PizzaServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/pizzas", PizzaServer::handlePizzas);
    }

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
        String query = exchange.getRequestURI().getQuery(); // e.g. "size=LARGE"

        // Always advertise who served the response (a response header to assert on).
        exchange.getResponseHeaders().add("X-Powered-By", "PizzaServer");

        if (method.equals("GET") && path.equals("/pizzas")) {
            String size = parseQueryParam(query, "size");
            String body;
            if (size == null) {
                body = "[" + MARGHERITA + "," + PEPPERONI + "]";
            } else if (size.equals("LARGE")) {
                body = "[" + PEPPERONI + "]";
            } else if (size.equals("MEDIUM")) {
                body = "[" + MARGHERITA + "]";
            } else {
                body = "[]";
            }
            send(exchange, 200, body);

        } else if (method.equals("GET") && path.matches("/pizzas/\\d+")) {
            // Echo a request header back into a response header (common in tracing).
            String traceId = exchange.getRequestHeaders().getFirst("X-Trace-Id");
            if (traceId != null) {
                exchange.getResponseHeaders().add("X-Trace-Id", traceId);
            }
            String id = path.substring("/pizzas/".length());
            if (id.equals("1")) {
                send(exchange, 200, MARGHERITA);
            } else if (id.equals("2")) {
                send(exchange, 200, PEPPERONI);
            } else {
                send(exchange, 404, "{\"error\":\"pizza not found\"}");
            }
        } else {
            send(exchange, 404, "{\"error\":\"unknown route\"}");
        }
    }

    private static String parseQueryParam(String query, String name) {
        if (query == null) {
            return null;
        }
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) {
                return kv[1];
            }
        }
        return null;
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

