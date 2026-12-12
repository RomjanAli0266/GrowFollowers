
package com.growfollowers.user.controller;

import com.growfollowers.user.dto.AuthResponse;
import com.growfollowers.user.dto.LoginRequest;
import com.growfollowers.user.dto.RegisterRequest;
import com.growfollowers.user.dto.UserResponse;
import com.growfollowers.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse response = userService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> loginUser(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = userService.loginUser(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getUserProfile(
            @AuthenticationPrincipal UserDetails userDetails) {

        UserResponse response =
                userService.getUserProfile(userDetails.getUsername());

        return ResponseEntity.ok(response);
    }
}
