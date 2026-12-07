package com.caching.statergies.caching_statergies.services;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.caching.statergies.caching_statergies.models.user.User;

import tools.jackson.databind.json.JsonMapper;

// shortcut: the cache monitor coordinates one app instance, use distributed coordination for replicas.
@Component
class UserCache {

    private final StringRedisTemplate redis;
    private final JsonMapper mapper;

    UserCache(StringRedisTemplate redis, JsonMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    Optional<User> get(long id) {
        return Optional.ofNullable(redis.opsForValue().get("user:" + id))
                .map(json -> mapper.readValue(json, User.class));
    }

    synchronized Optional<User> getOrLoad(long id, Supplier<Optional<User>> loader) {
        return get(id).or(() -> {
            Optional<User> user = loader.get();
            user.ifPresent(this::put);
            return user;
        });
    }

    void put(User user) {
        redis.opsForValue().set("user:" + user.getId(), mapper.writeValueAsString(user), Duration.ofMinutes(10));
    }

    void evict(long id) {
        redis.delete("user:" + id);
    }
}
