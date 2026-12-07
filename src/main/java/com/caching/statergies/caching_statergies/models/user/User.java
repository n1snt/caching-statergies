package com.caching.statergies.caching_statergies.models.user;

import java.sql.Timestamp;

public class User {
    long id;
    String name;
    Timestamp createdAt;
    Timestamp updatedAt;

    public User() {}

    public User(long id, String name, Timestamp createdAt, Timestamp updatedAt) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }
}
