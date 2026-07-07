package com.example.pizza;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * A POJO that mirrors the JSON shape of a pizza. A Java 'record' is perfect here:
 * Jackson can serialize/deserialize records out of the box.
 *
 * @JsonInclude(NON_NULL) means: when serializing, OMIT null fields. So when we create a
 * pizza we leave id = null and it won't be sent — the server assigns the id.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Pizza(Integer id, String name, String size, Double price) {

    /** Convenience factory for a brand-new pizza (no id yet). */
    public static Pizza newPizza(String name, String size, double price) {
        return new Pizza(null, name, size, price);
    }
}

