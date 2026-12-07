package com.caching.statergies.caching_statergies.services;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.caching.statergies.caching_statergies.models.user.User;
import com.caching.statergies.caching_statergies.repository.UserRepository;

@Service
public class WriteBehindService {

    private static final Logger LOGGER = LoggerFactory.getLogger(WriteBehindService.class);

    private final UserRepository repository;
    private final UserCache cache;
    private final Executor executor;
    private final Set<Long> pending = new HashSet<>();

    public WriteBehindService(UserRepository repository, UserCache cache,
            @Qualifier("applicationTaskExecutor") Executor executor) {
        this.repository = repository;
        this.cache = cache;
        this.executor = executor;
    }

    public User create(User user) {
        long id = user.getId();
        synchronized (cache) {
            requireNoPendingWrite(id);
            if (repository.findById(id).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists");
            }

            // Write-behind: make the user visible in Redis before queuing the database insert.
            cache.put(user);
            pending.add(id);
            // shortcut: queued writes can be lost on shutdown, use a durable queue if they must survive.
            CompletableFuture.completedFuture(user)
                    .thenApplyAsync(repository::insert, executor)
                    .whenComplete((inserted, failure) -> finishWrite(id, inserted, failure));
        }
        return user;
    }

    void requireNoPendingWrite(long id) {
        // Another mutation could race the queued insert and leave Redis and PostgreSQL out of sync.
        if (pending.contains(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User creation is still pending");
        }
    }

    private void finishWrite(long id, Boolean inserted, Throwable failure) {
        synchronized (cache) {
            pending.remove(id);
            if (!Boolean.TRUE.equals(inserted)) {
                LOGGER.warn("Could not persist queued user {}", id, failure);
                cache.evict(id);
            }
        }
    }
}
