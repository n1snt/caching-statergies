package com.caching.statergies.caching_statergies.services;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.caching.statergies.caching_statergies.models.user.User;
import com.caching.statergies.caching_statergies.repository.UserRepository;

@Service
public class ReadThroughService {

    private final UserRepository repository;
    private final UserCache cache;

    public ReadThroughService(UserRepository repository, UserCache cache) {
        this.repository = repository;
        this.cache = cache;
    }

    public Optional<User> getUser(long id) {
        // Read-through: hand the cache a loader so it can fetch and store the user on a miss.
        return cache.getOrLoad(id, () -> repository.findById(id));
    }
}
