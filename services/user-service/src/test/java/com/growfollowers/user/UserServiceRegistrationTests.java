
package com.growfollowers.user;

import com.growfollowers.user.dto.RegisterRequest;
import com.growfollowers.user.dto.UserResponse;
import com.growfollowers.user.entity.AdminActivityLog;
import com.growfollowers.user.entity.AdminRoleLock;
import com.growfollowers.user.entity.User;
import com.growfollowers.user.repository.AdminActivityLogRepository;
import com.growfollowers.user.repository.AdminRoleLockRepository;
import com.growfollowers.user.repository.UserRepository;
import com.growfollowers.user.security.JwtService;
import com.growfollowers.user.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceRegistrationTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AdminRoleLockRepository adminRoleLockRepository;

    @Mock
    private AdminActivityLogRepository adminActivityLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UserService userService;

    private RegisterRequest request;

    @BeforeEach
    void setUp() {
        request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("TEST@EXAMPLE.COM");
        request.setPassword("StrongPass123");
    }

    @Test
    void registrationShouldAlwaysAssignUserRoleAndActivateAccount() {

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.existsByReferralCode(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode("StrongPass123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(100L);
                    return user;
                });

        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("USER", savedUser.getRole());
        assertEquals("test@example.com", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPassword());
        assertTrue(savedUser.isActive());
        assertEquals("WEBSITE", savedUser.getAcquisitionSource());

        assertNotNull(savedUser.getReferralCode());
        assertEquals(8, savedUser.getReferralCode().length());
        assertNull(savedUser.getReferredBy());

        assertEquals("USER", response.getRole());
        assertEquals("test@example.com", response.getEmail());
        assertTrue(response.isActive());

        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void registrationShouldAcceptValidReferralCode() {

        request.setReferralCode("abc123xy");

        User referrer = createUser(
                10L,
                "referrer@example.com",
                "USER"
        );
        referrer.setReferralCode("ABC123XY");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.findByReferralCode("ABC123XY"))
                .thenReturn(Optional.of(referrer));

        when(userRepository.existsByReferralCode(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode("StrongPass123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("REFERRAL", savedUser.getAcquisitionSource());
        assertEquals(referrer, savedUser.getReferredBy());
        assertNotNull(savedUser.getReferralCode());

        assertEquals("REFERRAL", response.getAcquisitionSource());
    }

    @Test
    void registrationShouldRejectInvalidReferralCode() {

        request.setReferralCode("INVALID1");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.findByReferralCode("INVALID1"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.registerUser(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrationShouldRejectInactiveReferrer() {

        request.setReferralCode("ABC123XY");

        User referrer = createUser(
                10L,
                "referrer@example.com",
                "USER"
        );
        referrer.setActive(false);
        referrer.setReferralCode("ABC123XY");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.findByReferralCode("ABC123XY"))
                .thenReturn(Optional.of(referrer));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.registerUser(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrationShouldRejectSelfReferral() {

        request.setReferralCode("ABC123XY");

        User referrer = createUser(
                10L,
                "test@example.com",
                "USER"
        );
        referrer.setReferralCode("ABC123XY");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.findByReferralCode("ABC123XY"))
                .thenReturn(Optional.of(referrer));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.registerUser(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrationShouldRejectReferralSourceWithoutCode() {

        request.setAcquisitionSource("REFERRAL");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.registerUser(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrationShouldAcceptCampaignSource() {

        request.setAcquisitionSource("CAMPAIGN");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.existsByReferralCode(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode("StrongPass123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.registerUser(request);

        assertEquals("CAMPAIGN", response.getAcquisitionSource());
    }

    @Test
    void registrationShouldRejectInvalidAcquisitionSource() {

        request.setAcquisitionSource("INVALID");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.registerUser(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrationShouldRejectDuplicateEmail() {

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.registerUser(request)
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrationShouldNormalizeEmail() {

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.existsByReferralCode(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode("StrongPass123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.registerUser(request);

        assertEquals("test@example.com", response.getEmail());
        assertTrue(response.isActive());

        verify(userRepository).existsByEmail("test@example.com");
    }

    @Test
    void adminShouldPromoteUserToAdmin() {

        User user = createUser(4L, "user@example.com", "USER");

        mockAdminRoleLock();

        when(userRepository.findById(4L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response =
                userService.updateUserRole(
                        4L,
                        "ADMIN",
                        "admin@example.com"
                );

        assertEquals("ADMIN", user.getRole());
        assertEquals("ADMIN", response.getRole());

        verify(userRepository).save(user);
        verify(adminRoleLockRepository).findByIdForUpdate(1L);
        verifyActivityLog(
                "admin@example.com",
                4L,
                "user@example.com",
                "ROLE_CHANGED",
                "USER",
                "ADMIN"
        );
    }

    @Test
    void adminShouldDemoteAnotherAdminToUser() {

        User user = createUser(6L, "another-admin@example.com", "ADMIN");

        mockAdminRoleLock();

        when(userRepository.findById(6L))
                .thenReturn(Optional.of(user));

        when(userRepository.countByRoleAndActiveTrue("ADMIN"))
                .thenReturn(2L);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response =
                userService.updateUserRole(
                        6L,
                        "USER",
                        "admin@example.com"
                );

        assertEquals("USER", user.getRole());
        assertEquals("USER", response.getRole());

        verify(userRepository).save(user);
        verifyActivityLog(
                "admin@example.com",
                6L,
                "another-admin@example.com",
                "ROLE_CHANGED",
                "ADMIN",
                "USER"
        );
    }

    @Test
    void adminShouldNotDemoteOwnAccount() {

        User admin = createUser(1L, "admin@example.com", "ADMIN");

        mockAdminRoleLock();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(admin));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.updateUserRole(
                                1L,
                                "USER",
                                "admin@example.com"
                        )
                );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("ADMIN", admin.getRole());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void roleUpdateShouldRejectInvalidRole() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.updateUserRole(
                                4L,
                                "SUPERADMIN",
                                "admin@example.com"
                        )
                );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(adminRoleLockRepository, never())
                .findByIdForUpdate(any());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void roleUpdateShouldReturnNotFoundForMissingUser() {

        mockAdminRoleLock();

        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.updateUserRole(
                                999L,
                                "ADMIN",
                                "admin@example.com"
                        )
                );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void adminShouldDeactivateAnotherUser() {

        User user = createUser(4L, "user@example.com", "USER");

        mockAdminRoleLock();

        when(userRepository.findById(4L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response =
                userService.updateUserStatus(
                        4L,
                        false,
                        "admin@example.com"
                );

        assertFalse(user.isActive());
        assertFalse(response.isActive());

        verify(userRepository).save(user);
        verifyActivityLog(
                "admin@example.com",
                4L,
                "user@example.com",
                "ACCOUNT_STATUS_CHANGED",
                "ACTIVE",
                "INACTIVE"
        );
    }

    @Test
    void adminShouldReactivateInactiveUser() {

        User user = createUser(4L, "user@example.com", "USER");
        user.setActive(false);

        mockAdminRoleLock();

        when(userRepository.findById(4L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response =
                userService.updateUserStatus(
                        4L,
                        true,
                        "admin@example.com"
                );

        assertTrue(user.isActive());
        assertTrue(response.isActive());

        verify(userRepository).save(user);
        verifyActivityLog(
                "admin@example.com",
                4L,
                "user@example.com",
                "ACCOUNT_STATUS_CHANGED",
                "INACTIVE",
                "ACTIVE"
        );
    }

    @Test
    void adminShouldNotDeactivateOwnAccount() {

        User admin = createUser(1L, "admin@example.com", "ADMIN");

        mockAdminRoleLock();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(admin));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.updateUserStatus(
                                1L,
                                false,
                                "admin@example.com"
                        )
                );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertTrue(admin.isActive());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void adminShouldNotDeactivateLastActiveAdministrator() {

        User admin = createUser(6L, "another-admin@example.com", "ADMIN");

        mockAdminRoleLock();

        when(userRepository.findById(6L))
                .thenReturn(Optional.of(admin));

        when(userRepository.countByRoleAndActiveTrue("ADMIN"))
                .thenReturn(1L);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.updateUserStatus(
                                6L,
                                false,
                                "admin@example.com"
                        )
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(admin.isActive());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void statusUpdateShouldReturnNotFoundForMissingUser() {

        mockAdminRoleLock();

        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> userService.updateUserStatus(
                                999L,
                                false,
                                "admin@example.com"
                        )
                );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void unchangedRoleShouldNotCreateActivityLog() {

        User user = createUser(4L, "user@example.com", "USER");

        mockAdminRoleLock();

        when(userRepository.findById(4L))
                .thenReturn(Optional.of(user));

        UserResponse response =
                userService.updateUserRole(
                        4L,
                        "USER",
                        "admin@example.com"
                );

        assertEquals("USER", response.getRole());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void unchangedStatusShouldNotCreateActivityLog() {

        User user = createUser(4L, "user@example.com", "USER");

        mockAdminRoleLock();

        when(userRepository.findById(4L))
                .thenReturn(Optional.of(user));

        UserResponse response =
                userService.updateUserStatus(
                        4L,
                        true,
                        "admin@example.com"
                );

        assertTrue(response.isActive());
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void adminShouldNotDemoteLastActiveAdministrator() {

        User admin = createUser(6L, "another-admin@example.com", "ADMIN");

        mockAdminRoleLock();

        when(userRepository.findById(6L))
                .thenReturn(Optional.of(admin));

        when(userRepository.countByRoleAndActiveTrue("ADMIN"))
                .thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.updateUserRole(
                        6L,
                        "USER",
                        "admin@example.com"
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("ADMIN", admin.getRole());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void roleUpdateShouldFailWhenAdminRoleLockIsMissing() {

        when(adminRoleLockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> userService.updateUserRole(
                        4L,
                        "ADMIN",
                        "admin@example.com"
                )
        );

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void statusUpdateShouldFailWhenAdminRoleLockIsMissing() {

        when(adminRoleLockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> userService.updateUserStatus(
                        4L,
                        false,
                        "admin@example.com"
                )
        );

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(adminActivityLogRepository);
    }

    private void verifyActivityLog(
            String actorEmail,
            Long targetUserId,
            String targetEmail,
            String actionType,
            String oldValue,
            String newValue) {

        ArgumentCaptor<AdminActivityLog> captor =
                ArgumentCaptor.forClass(AdminActivityLog.class);

        verify(adminActivityLogRepository).save(captor.capture());

        AdminActivityLog log = captor.getValue();

        assertEquals(actorEmail, log.getActorEmail());
        assertEquals(targetUserId, log.getTargetUserId());
        assertEquals(targetEmail, log.getTargetUserEmail());
        assertEquals(actionType, log.getActionType());
        assertEquals(oldValue, log.getOldValue());
        assertEquals(newValue, log.getNewValue());
    }

    private void mockAdminRoleLock() {
        when(adminRoleLockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(mock(AdminRoleLock.class)));
    }

    private User createUser(Long id, String email, String role) {
        User user = new User();
        user.setId(id);
        user.setFullName("Test User");
        user.setEmail(email);
        user.setPassword("encoded-password");
        user.setRole(role);
        user.setActive(true);
        return user;
    }
}
