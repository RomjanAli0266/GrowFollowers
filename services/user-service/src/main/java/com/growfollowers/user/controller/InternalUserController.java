
package com.growfollowers.user.controller;

import com.growfollowers.user.entity.User;
import com.growfollowers.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserRepository userRepository;

    public InternalUserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/{userId}/role")
    public ResponseEntity<Map<String, Object>> getUserRole(
            @PathVariable Long userId) {

        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(
                        Map.<String, Object>of(
                                "userId", user.getId(),
                                "role", user.getRole(),
                                "active", user.isActive()
                        )
                ))
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "User not found")));
    }

    @GetMapping("/{userId}/status")
    public ResponseEntity<Map<String, Object>> getUserStatus(
            @PathVariable Long userId) {

        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(
                        Map.<String, Object>of(
                                "userId", user.getId(),
                                "active", user.isActive()
                        )
                ))
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "User not found")));
    }
}
