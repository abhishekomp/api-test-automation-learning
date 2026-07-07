package com.example.pizza;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Shared pizza model (now in src/main, used by the server, the repository AND the tests).
 * @JsonInclude(NON_NULL) omits null fields - a new pizza is sent with id = null.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Pizza(Integer id, String name, String size, Double price) {

    public static Pizza newPizza(String name, String size, double price) {
        return new Pizza(null, name, size, price);
    }
}

