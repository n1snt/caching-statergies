package com.caching.statergies.caching_statergies.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.caching.statergies.caching_statergies.models.user.User;

@Repository
public class UserRepository {

    private static final RowMapper<User> USER_MAPPER = (row, index) -> new User(
            row.getLong("id"), row.getString("name"),
            row.getTimestamp("created_at"), row.getTimestamp("updated_at"));

    private final JdbcClient client;

    public UserRepository(JdbcClient client) {
        this.client = client;
    }

    public List<User> getAllUsers() {
        return client.sql("""
            SELECT * FROM users;
            """)
        .query(USER_MAPPER)
        .list();
    }

    public Optional<User> findById(long id) {
        return client.sql("""
            SELECT * FROM users WHERE id = :id;
        """)
        .param("id", id)
        .query(USER_MAPPER)
        .optional();
    }

    public boolean insert(User user) {
        return client.sql("""
            INSERT INTO users (id, name, created_at, updated_at)
            VALUES (:id, :name, :createdAt, :updatedAt)
            ON CONFLICT (id) DO NOTHING
        """)
        .param("id", user.getId())
        .param("name", user.getName())
        .param("createdAt", user.getCreatedAt())
        .param("updatedAt", user.getUpdatedAt())
        .update() > 0;
    }

    public Optional<User> update(long id, String name) {
        return client.sql("""
            UPDATE users SET name = :name, updated_at = now()
            WHERE id = :id
            RETURNING *
        """)
        .param("id", id)
        .param("name", name)
        .query(USER_MAPPER)
        .optional();
    }

    public boolean deleteById(long id) {
        return client.sql("""
            DELETE FROM users WHERE id = :id
        """)
        .param("id", id)
        .update() > 0;
    }
}
