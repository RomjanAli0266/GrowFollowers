
package com.growfollowers.user.service;

import com.growfollowers.user.dto.*;
import com.growfollowers.user.entity.AdminActivityLog;
import com.growfollowers.user.entity.User;
import com.growfollowers.user.repository.AdminActivityLogRepository;
import com.growfollowers.user.repository.AdminRoleLockRepository;
import com.growfollowers.user.repository.UserRepository;
import com.growfollowers.user.security.JwtService;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class UserService {

    private static final String REFERRAL_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final int REFERRAL_CODE_LENGTH = 8;
    private static final int REFERRAL_CODE_MAX_ATTEMPTS = 10;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final AdminRoleLockRepository adminRoleLockRepository;
    private final AdminActivityLogRepository adminActivityLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            AdminRoleLockRepository adminRoleLockRepository,
            AdminActivityLogRepository adminActivityLogRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.adminRoleLockRepository = adminRoleLockRepository;
        this.adminActivityLogRepository = adminActivityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse registerUser(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered");
        }

        String acquisitionSource = request.getAcquisitionSource();

        if (acquisitionSource == null || acquisitionSource.isBlank()) {
            acquisitionSource = "WEBSITE";
        } else {
            acquisitionSource = acquisitionSource.trim()
                    .toUpperCase(Locale.ROOT);
        }

        if (!acquisitionSource.equals("WEBSITE")
                && !acquisitionSource.equals("REFERRAL")
                && !acquisitionSource.equals("CAMPAIGN")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid acquisition source");
        }

        String referralCode = request.getReferralCode();

        User referrer = null;

        if (referralCode != null && !referralCode.isBlank()) {

            referralCode = referralCode.trim()
                    .toUpperCase(Locale.ROOT);

            referrer = userRepository.findByReferralCode(referralCode)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid referral code"));

            if (!referrer.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "This referral code is no longer active");
            }

            if (referrer.getEmail().equalsIgnoreCase(email)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "You cannot refer yourself");
            }

            acquisitionSource = "REFERRAL";

        } else if ("REFERRAL".equals(acquisitionSource)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid referral code is required");
        }

        User user = new User();

        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));

        user.setRole("USER");
        user.setActive(true);
        user.setAcquisitionSource(acquisitionSource);

        user.setReferralCode(generateUniqueReferralCode());
        user.setReferredBy(referrer);

        User savedUser = userRepository.save(user);

        return toUserResponse(savedUser);
    }

    private String generateUniqueReferralCode() {

        for (int attempt = 0;
             attempt < REFERRAL_CODE_MAX_ATTEMPTS;
             attempt++) {

            StringBuilder code = new StringBuilder(REFERRAL_CODE_LENGTH);

            for (int i = 0; i < REFERRAL_CODE_LENGTH; i++) {

                int index = SECURE_RANDOM.nextInt(
                        REFERRAL_CHARACTERS.length());

                code.append(REFERRAL_CHARACTERS.charAt(index));
            }

            String referralCode = code.toString();

            if (!userRepository.existsByReferralCode(referralCode)) {
                return referralCode;
            }
        }

        throw new IllegalStateException(
                "Unable to generate a unique referral code. Please try again.");
    }

    @Transactional
    public String getOrCreateReferralCode(String email) {

        User user = userRepository.findByEmail(
                        email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (user.getReferralCode() == null
                || user.getReferralCode().isBlank()) {

            user.setReferralCode(generateUniqueReferralCode());
            userRepository.save(user);
        }

        return user.getReferralCode();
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

        if (!user.isActive()) {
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

    private UserResponse toUserResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt(),
                user.isActive(),
                user.getAcquisitionSource()
        );
    }

    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::toUserResponse)
                .toList();
    }

    public DashboardStatsResponse getDashboardStats() {

        long totalUsers = userRepository.count();
        long totalNormalUsers = userRepository.countByRole("USER");
        long totalAdmins = userRepository.countByRole("ADMIN");

        long activeUsers = userRepository.countByActiveTrue();
        long inactiveUsers = userRepository.countByActiveFalse();

        return new DashboardStatsResponse(
                totalUsers,
                totalNormalUsers,
                totalAdmins,
                activeUsers,
                inactiveUsers
        );
    }

    // Acquisition source distribution for Admin Dashboard
    public List<AcquisitionSourceStatsResponse> getAcquisitionSourceStats() {

        List<Object[]> results =
                userRepository.findAcquisitionSourceCounts();

        long totalRegistrations = results.stream()
                .mapToLong(row -> ((Number) row[1]).longValue())
                .sum();

        List<AcquisitionSourceStatsResponse> response =
                new ArrayList<>();

        for (Object[] row : results) {

            String source = (String) row[0];
            long registrations = ((Number) row[1]).longValue();

            double percentage = totalRegistrations == 0
                    ? 0.0
                    : Math.round(
                    (registrations * 10000.0) / totalRegistrations
            ) / 100.0;

            response.add(new AcquisitionSourceStatsResponse(
                    source,
                    registrations,
                    percentage
            ));
        }

        return response;
    }

    // Monthly acquisition statistics grouped by source
    public List<MonthlyAcquisitionResponse> getMonthlyAcquisitionStats() {

        List<Object[]> results =
                userRepository.findMonthlyAcquisitionCounts();

        List<MonthlyAcquisitionResponse> response =
                new ArrayList<>();

        for (Object[] row : results) {

            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            String source = (String) row[2];
            long registrations = ((Number) row[3]).longValue();

            response.add(new MonthlyAcquisitionResponse(
                    year,
                    month,
                    source,
                    registrations
            ));
        }

        return response;
    }

    // ==========================================
    // ADMIN REFERRAL ANALYTICS
    // ==========================================

    // Summary of successful referral registrations
    public Map<String, Object> getReferralAnalyticsSummary() {

        long totalRegistrations = userRepository.count();

        long successfulReferrals =
                userRepository.countByReferredByIsNotNull();

        double referralRegistrationPercentage =
                totalRegistrations == 0
                        ? 0.0
                        : Math.round(
                        (successfulReferrals * 10000.0)
                                / totalRegistrations
                ) / 100.0;

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("totalRegistrations", totalRegistrations);
        response.put("successfulReferrals", successfulReferrals);
        response.put(
                "referralRegistrationPercentage",
                referralRegistrationPercentage
        );

        return response;
    }

    // Top users ranked by successful referral registrations
    public List<TopReferrerResponse> getTopReferrers() {

        List<Object[]> results = userRepository.findTopReferrers();

        List<TopReferrerResponse> response = new ArrayList<>();

        for (Object[] row : results) {

            response.add(new TopReferrerResponse(
                    ((Number) row[0]).longValue(),
                    (String) row[1],
                    (String) row[2],
                    (String) row[3],
                    ((Number) row[4]).longValue()
            ));
        }

        return response;
    }

    // Daily referral registration history
    public List<RegistrationTrendResponse> getReferralRegistrationTrends(
            LocalDate startDate,
            LocalDate endDate) {

        validateAnalyticsDateRange(startDate, endDate);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        List<Object[]> results =
                userRepository.findReferralRegistrationCountsByDate(
                        startDateTime,
                        endDateTime
                );

        Map<LocalDate, Long> registrationCounts = new HashMap<>();

        for (Object[] row : results) {

            LocalDate date = convertToLocalDate(row[0]);
            long count = ((Number) row[1]).longValue();

            registrationCounts.put(date, count);
        }

        List<RegistrationTrendResponse> trends = new ArrayList<>();

        for (LocalDate date = startDate;
             !date.isAfter(endDate);
             date = date.plusDays(1)) {

            trends.add(new RegistrationTrendResponse(
                    date,
                    registrationCounts.getOrDefault(date, 0L)
            ));
        }

        return trends;
    }

    // Registration trends for all users
    public List<RegistrationTrendResponse> getRegistrationTrends(
            LocalDate startDate,
            LocalDate endDate) {

        validateAnalyticsDateRange(startDate, endDate);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        List<Object[]> results =
                userRepository.findRegistrationCountsByDate(
                        startDateTime,
                        endDateTime
                );

        Map<LocalDate, Long> registrationCounts = new HashMap<>();

        for (Object[] row : results) {

            LocalDate date = convertToLocalDate(row[0]);
            long count = ((Number) row[1]).longValue();

            registrationCounts.put(date, count);
        }

        List<RegistrationTrendResponse> trends = new ArrayList<>();

        for (LocalDate date = startDate;
             !date.isAfter(endDate);
             date = date.plusDays(1)) {

            trends.add(new RegistrationTrendResponse(
                    date,
                    registrationCounts.getOrDefault(date, 0L)
            ));
        }

        return trends;
    }

    private void validateAnalyticsDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date and end date are required");
        }

        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date");
        }

        if (startDate.plusDays(365).isBefore(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date range cannot exceed 366 days");
        }
    }

    private LocalDate convertToLocalDate(Object dateValue) {

        if (dateValue instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }

        if (dateValue instanceof LocalDate localDate) {
            return localDate;
        }

        return LocalDate.parse(dateValue.toString());
    }

    // ==========================================
    // ADMIN USER MANAGEMENT
    // ==========================================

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

        if (targetUser.getEmail().equalsIgnoreCase(adminEmail)
                && "USER".equals(newRole)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot remove your own admin role");
        }

        if (targetUser.isActive()
                && "ADMIN".equals(targetUser.getRole())
                && "USER".equals(newRole)
                && userRepository.countByRoleAndActiveTrue("ADMIN") <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot remove the last active administrator");
        }

        String oldRole = targetUser.getRole();

        if (oldRole.equals(newRole)) {
            return toUserResponse(targetUser);
        }

        targetUser.setRole(newRole);

        User updatedUser = userRepository.save(targetUser);

        saveActivityLog(
                adminEmail,
                updatedUser,
                "ROLE_CHANGED",
                oldRole,
                newRole
        );

        return toUserResponse(updatedUser);
    }

    @Transactional
    public UserResponse updateUserStatus(
            Long userId,
            boolean active,
            String adminEmail) {

        adminRoleLockRepository.findByIdForUpdate(1L)
                .orElseThrow(() -> new IllegalStateException(
                        "Admin role lock record is missing"));

        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (!active
                && targetUser.getEmail().equalsIgnoreCase(adminEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot deactivate your own account");
        }

        if (targetUser.isActive() == active) {
            return toUserResponse(targetUser);
        }

        if (!active
                && "ADMIN".equals(targetUser.getRole())
                && userRepository.countByRoleAndActiveTrue("ADMIN") <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot deactivate the last active administrator");
        }

        boolean oldActive = targetUser.isActive();

        targetUser.setActive(active);

        User updatedUser = userRepository.save(targetUser);

        saveActivityLog(
                adminEmail,
                updatedUser,
                "ACCOUNT_STATUS_CHANGED",
                oldActive ? "ACTIVE" : "INACTIVE",
                active ? "ACTIVE" : "INACTIVE"
        );

        return toUserResponse(updatedUser);
    }

    private void saveActivityLog(
            String actorEmail,
            User targetUser,
            String actionType,
            String oldValue,
            String newValue) {

        AdminActivityLog log = new AdminActivityLog();

        log.setActorEmail(actorEmail);
        log.setTargetUserId(targetUser.getId());
        log.setTargetUserEmail(targetUser.getEmail());
        log.setActionType(actionType);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);

        adminActivityLogRepository.save(log);
    }
}
