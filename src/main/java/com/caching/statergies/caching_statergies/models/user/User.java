package com.caching.statergies.caching_statergies.models.user;

import java.sql.Timestamp;

public class User {
    String id;
    String name;
    Timestamp createdAt;
    Timestamp updatedAt;

    public User() {};

    public String getId() {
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
