package com.example.pizza;

/**
 * Starts the pizza API so an external load-testing tool (k6) can hit it.
 *
 * Run it with:   mvn -q compile exec:java
 * or (port):     mvn -q compile exec:java -Dexec.args="9090"
 *
 * Then, in ANOTHER terminal, run the k6 scripts in the k6/ folder.
 */
public class Main {

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        PizzaServer server = new PizzaServer(port);
        server.start();
        System.out.println("Pizza API listening on http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.");
        // Keep the JVM alive until killed.
        Thread.currentThread().join();
    }
}

