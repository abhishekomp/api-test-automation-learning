package com.example.pizza;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The DATA layer: reads/writes pizzas in a REAL Postgres database via JDBC.
 *
 * In Phase 6 the database is a Postgres container started by Testcontainers. This class
 * doesn't know or care that it's a container - it just gets a JDBC URL.
 */
public class PizzaRepository {

    private final String url;
    private final String user;
    private final String password;

    public PizzaRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Creates the table if it doesn't exist. Called once at startup. */
    public void initSchema() {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS pizza (
                    id    SERIAL PRIMARY KEY,
                    name  TEXT NOT NULL,
                    size  TEXT NOT NULL,
                    price NUMERIC(6,2) NOT NULL
                )""");
        } catch (SQLException e) {
            throw new RuntimeException("schema init failed", e);
        }
    }

    public List<Pizza> findAll() {
        List<Pizza> result = new ArrayList<>();
        try (Connection c = connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id, name, size, price FROM pizza ORDER BY id")) {
            while (rs.next()) {
                result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return result;
    }

    public Optional<Pizza> findById(int id) {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("SELECT id, name, size, price FROM pizza WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Pizza insert(Pizza p) {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO pizza (name, size, price) VALUES (?, ?, ?) RETURNING id")) {
            ps.setString(1, p.name());
            ps.setString(2, p.size());
            ps.setDouble(3, p.price());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                int newId = rs.getInt("id");
                return new Pizza(newId, p.name(), p.size(), p.price());
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static Pizza map(ResultSet rs) throws SQLException {
        return new Pizza(rs.getInt("id"), rs.getString("name"), rs.getString("size"), rs.getDouble("price"));
    }
}

