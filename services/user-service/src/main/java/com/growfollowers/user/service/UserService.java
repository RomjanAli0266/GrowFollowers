
package com.growfollowers.user.service;

import com.growfollowers.user.dto.*;
import com.growfollowers.user.entity.User;
import com.growfollowers.user.repository.UserRepository;
import com.growfollowers.user.repository.AdminRoleLockRepository;
import com.growfollowers.user.security.JwtService;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AdminRoleLockRepository adminRoleLockRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            AdminRoleLockRepository adminRoleLockRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.adminRoleLockRepository = adminRoleLockRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserResponse registerUser(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");

        User savedUser = userRepository.save(user);

        return toUserResponse(savedUser);
    }

    public AuthResponse loginUser(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(), user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password");
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }

    public UserResponse getUserProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        return toUserResponse(user);
    }

    // Update the authenticated user's profile
    @Transactional
    public UserResponse updateProfile(
            String currentEmail,
            UpdateProfileRequest request) {

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        String newEmail =
                request.getEmail().trim().toLowerCase();

        if (!user.getEmail().equalsIgnoreCase(newEmail)
                && userRepository.existsByEmail(newEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered");
        }

        user.setFullName(request.getFullName().trim());
        user.setEmail(newEmail);

        return toUserResponse(userRepository.save(user));
    }

    // Change the authenticated user's password
    @Transactional
    public void changePassword(
            String currentEmail,
            ChangePasswordRequest request) {

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect");
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from current password");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        userRepository.save(user);
    }

    // Convert User entity to safe response DTO
    private UserResponse toUserResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }

    // Admin: Get all registered users
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::toUserResponse)
                .toList();
    }

    // Admin dashboard statistics
    public DashboardStatsResponse getDashboardStats() {

        long totalUsers = userRepository.count();
        long totalNormalUsers = userRepository.countByRole("USER");
        long totalAdmins = userRepository.countByRole("ADMIN");

        return new DashboardStatsResponse(
                totalUsers,
                totalNormalUsers,
                totalAdmins
        );
    }

    // Admin: Update role with multiple-admin support
    @Transactional
    public UserResponse updateUserRole(
            Long userId,
            String newRole,
            String adminEmail) {

        if (!"ADMIN".equals(newRole) && !"USER".equals(newRole)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role. Allowed roles: USER, ADMIN");
        }

        adminRoleLockRepository.findByIdForUpdate(1L)
                .orElseThrow(() -> new IllegalStateException(
                        "Admin role lock record is missing"));

        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (targetUser.getEmail().equals(adminEmail)
                && "USER".equals(newRole)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot remove your own admin role");
        }

        // Preserve multiple-admin support.
        targetUser.setRole(newRole);

        User updatedUser = userRepository.save(targetUser);

        return toUserResponse(updatedUser);
    }
}
