
package com.growfollowers.user;

import com.growfollowers.user.entity.AdminActivityLog;
import com.growfollowers.user.entity.User;
import com.growfollowers.user.repository.AdminActivityLogRepository;
import com.growfollowers.user.repository.AdminRoleLockRepository;
import com.growfollowers.user.repository.UserRepository;
import com.growfollowers.user.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AdminUserManagementIntegrationTests {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminRoleLockRepository adminRoleLockRepository;

    @Autowired
    private AdminActivityLogRepository adminActivityLogRepository;

    @BeforeEach
    void cleanTestData() {
        adminActivityLogRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void adminRoleLockShouldBeInitialized() {

        assertTrue(
                adminRoleLockRepository.findById(1L).isPresent(),
                "Admin role lock record with ID 1 should exist"
        );
    }

    @Test
    void rolePromotionShouldPersistUserAndActivityLog() {

        User user = createUser(
                "integration-user@example.com",
                "USER"
        );

        User savedUser = userRepository.saveAndFlush(user);

        userService.updateUserRole(
                savedUser.getId(),
                "ADMIN",
                "operator@example.com"
        );

        User updatedUser = userRepository.findById(savedUser.getId())
                .orElseThrow();

        assertEquals("ADMIN", updatedUser.getRole());

        List<AdminActivityLog> logs =
                adminActivityLogRepository.findAll();

        assertEquals(1, logs.size());

        AdminActivityLog log = logs.get(0);

        assertEquals("operator@example.com", log.getActorEmail());
        assertEquals(savedUser.getId(), log.getTargetUserId());
        assertEquals("integration-user@example.com", log.getTargetUserEmail());
        assertEquals("ROLE_CHANGED", log.getActionType());
        assertEquals("USER", log.getOldValue());
        assertEquals("ADMIN", log.getNewValue());
        assertNotNull(log.getCreatedAt());
    }

    @Test
    void lastActiveAdministratorShouldNotBeDemoted() {

        User admin = createUser(
                "last-admin-demotion@example.com",
                "ADMIN"
        );

        User savedAdmin = userRepository.saveAndFlush(admin);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.updateUserRole(
                        savedAdmin.getId(),
                        "USER",
                        "operator@example.com"
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        User unchangedAdmin = userRepository.findById(savedAdmin.getId())
                .orElseThrow();

        assertEquals("ADMIN", unchangedAdmin.getRole());

        assertTrue(
                adminActivityLogRepository.findAll().isEmpty(),
                "Rejected demotion must not create an activity log"
        );
    }

    @Test
    void lastActiveAdministratorShouldNotBeDeactivated() {

        User admin = createUser(
                "last-admin@example.com",
                "ADMIN"
        );

        User savedAdmin = userRepository.saveAndFlush(admin);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.updateUserStatus(
                        savedAdmin.getId(),
                        false,
                        "operator@example.com"
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        User unchangedAdmin = userRepository.findById(savedAdmin.getId())
                .orElseThrow();

        assertTrue(unchangedAdmin.isActive());

        assertTrue(
                adminActivityLogRepository.findAll().isEmpty(),
                "Rejected operation must not create an activity log"
        );
    }

    private User createUser(String email, String role) {

        User user = new User();

        user.setFullName("Integration Test User");
        user.setEmail(email);
        user.setPassword("test-encoded-password");
        user.setRole(role);
        user.setActive(true);
        user.setAcquisitionSource("WEBSITE");

        return user;
    }
}
