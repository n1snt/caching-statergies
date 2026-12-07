package com.caching.statergies.caching_statergies.services;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.caching.statergies.caching_statergies.models.user.User;
import com.caching.statergies.caching_statergies.repository.UserRepository;

@Service
public class WriteThroughService {

    private final UserRepository repository;
    private final UserCache cache;
    private final WriteBehindService writeBehind;

    public WriteThroughService(UserRepository repository, UserCache cache, WriteBehindService writeBehind) {
        this.repository = repository;
        this.cache = cache;
        this.writeBehind = writeBehind;
    }

    public User create(User user) {
        synchronized (cache) {
            writeBehind.requireNoPendingWrite(user.getId());
            // Write-through: save to PostgreSQL, then populate Redis before returning.
            if (!repository.insert(user)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists");
            }
            cache.put(user);
        }
        return user;
    }

    public Optional<User> update(long id, String name) {
        synchronized (cache) {
            writeBehind.requireNoPendingWrite(id);
            // Evict under the same lock the read paths use so they can't refill stale data.
            cache.evict(id);
            return repository.update(id, name);
        }
    }

    public boolean delete(long id) {
        synchronized (cache) {
            writeBehind.requireNoPendingWrite(id);
            cache.evict(id);
            return repository.deleteById(id);
        }
    }
}
