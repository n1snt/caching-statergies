package com.caching.statergies.caching_statergies.controllers;

import java.sql.Timestamp;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.caching.statergies.caching_statergies.models.user.User;
import com.caching.statergies.caching_statergies.models.user.UserRequest;
import com.caching.statergies.caching_statergies.repository.UserRepository;
import com.caching.statergies.caching_statergies.services.CacheAsideService;
import com.caching.statergies.caching_statergies.services.ReadThroughService;
import com.caching.statergies.caching_statergies.services.WriteBehindService;
import com.caching.statergies.caching_statergies.services.WriteThroughService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository repository;
    private final CacheAsideService cacheAside;
    private final ReadThroughService readThrough;
    private final WriteBehindService writeBehind;
    private final WriteThroughService writeThrough;

    public UserController(UserRepository repository, CacheAsideService cacheAside, ReadThroughService readThrough,
            WriteBehindService writeBehind, WriteThroughService writeThrough) {
        this.repository = repository;
        this.cacheAside = cacheAside;
        this.readThrough = readThrough;
        this.writeBehind = writeBehind;
        this.writeThrough = writeThrough;
    }

    @GetMapping("cache_aside/{id}")
    public ResponseEntity<User> cacheAsideGetUser(@PathVariable long id) {
        return ResponseEntity.of(cacheAside.getUser(id));
    }

    @GetMapping("read_through/{id}")
    public ResponseEntity<User> readThroughUser(@PathVariable long id) {
        return ResponseEntity.of(readThrough.getUser(id));
    }

    @GetMapping("no_cache/{id}")
    public ResponseEntity<User> getUserWithoutCache(@PathVariable long id) {
        return ResponseEntity.of(repository.findById(id));
    }

    @PostMapping("write_through")
    @ResponseStatus(HttpStatus.CREATED)
    public User writeThroughUser(@RequestBody UserRequest user) {
        return writeThrough.create(newUser(user));
    }

    @PostMapping("write_behind")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public User writeBehindUser(@RequestBody UserRequest user) {
        return writeBehind.create(newUser(user));
    }

    @PutMapping("{id}")
    public ResponseEntity<User> updateUser(@PathVariable long id, @RequestBody UserRequest user) {
        return ResponseEntity.of(writeThrough.update(id, user.name()));
    }

    @DeleteMapping("{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable long id) {
        if (!writeThrough.delete(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    private static User newUser(UserRequest request) {
        if (request.id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User ID is required");
        }
        Timestamp now = new Timestamp(System.currentTimeMillis());
        return new User(request.id(), request.name(), now, now);
    }
}
