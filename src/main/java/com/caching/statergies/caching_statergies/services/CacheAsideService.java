package com.caching.statergies.caching_statergies.services;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.caching.statergies.caching_statergies.models.user.User;
import com.caching.statergies.caching_statergies.repository.UserRepository;

@Service
public class CacheAsideService {

    private final UserRepository repository;
    private final UserCache cache;

    public CacheAsideService(UserRepository repository, UserCache cache) {
        this.repository = repository;
        this.cache = cache;
    }

    public Optional<User> getUser(long id) {
        synchronized (cache) {
            Optional<User> cached = cache.get(id);
            if (cached.isPresent()) {
                return cached;
            }

            // Cache-aside: the service loads and caches the user itself.
            Optional<User> user = repository.findById(id);
            user.ifPresent(cache::put);
            return user;
        }
    }
}
