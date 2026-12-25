
package com.growfollowers.user.service;

import com.growfollowers.user.dto.AdminActivityLogResponse;
import com.growfollowers.user.entity.AdminActivityLog;
import com.growfollowers.user.repository.AdminActivityLogRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminActivityLogServiceTests {

    @Mock
    private AdminActivityLogRepository adminActivityLogRepository;

    @InjectMocks
    private AdminActivityLogService adminActivityLogService;

    private AdminActivityLog log;

    @BeforeEach
    void setUp() {
        log = new AdminActivityLog();
        log.setActorEmail("admin@example.com");
        log.setTargetUserId(2L);
        log.setTargetUserEmail("user@example.com");
        log.setActionType("ROLE_CHANGED");
        log.setOldValue("USER");
        log.setNewValue("ADMIN");
    }

    @Test
    void shouldReturnPaginatedActivityLogs() {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Page<AdminActivityLog> page = new PageImpl<>(
                List.of(log),
                pageable,
                1
        );

        when(adminActivityLogRepository.searchActivityLogs(
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                any(Pageable.class)
        )).thenReturn(page);

        Page<AdminActivityLogResponse> result =
                adminActivityLogService.getActivityLogs(0, 20);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        AdminActivityLogResponse response = result.getContent().get(0);

        assertEquals("admin@example.com", response.actorEmail());
        assertEquals(2L, response.targetUserId());
        assertEquals("user@example.com", response.targetUserEmail());
        assertEquals("ROLE_CHANGED", response.actionType());
        assertEquals("USER", response.oldValue());
        assertEquals("ADMIN", response.newValue());

        verify(adminActivityLogRepository).searchActivityLogs(
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                eq(pageable)
        );
    }

    @Test
    void shouldApplyAllActivityFilters() {

        LocalDate fromDate = LocalDate.of(2026, 12, 1);
        LocalDate toDate = LocalDate.of(2026, 12, 23);

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Page<AdminActivityLog> page = new PageImpl<>(
                List.of(log),
                pageable,
                1
        );

        when(adminActivityLogRepository.searchActivityLogs(
                eq("admin@example.com"),
                eq("user@example.com"),
                eq(2L),
                eq("ROLE_CHANGED"),
                eq(fromDate.atStartOfDay()),
                eq(toDate.atTime(LocalTime.MAX)),
                eq(pageable)
        )).thenReturn(page);

        Page<AdminActivityLogResponse> result =
                adminActivityLogService.getActivityLogs(
                        0,
                        10,
                        " admin@example.com ",
                        " user@example.com ",
                        2L,
                        "ROLE_CHANGED",
                        fromDate,
                        toDate
                );

        assertEquals(1, result.getTotalElements());

        verify(adminActivityLogRepository).searchActivityLogs(
                eq("admin@example.com"),
                eq("user@example.com"),
                eq(2L),
                eq("ROLE_CHANGED"),
                eq(fromDate.atStartOfDay()),
                eq(toDate.atTime(LocalTime.MAX)),
                eq(pageable)
        );
    }

    @Test
    void shouldRejectNegativePageNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminActivityLogService.getActivityLogs(-1, 20)
        );

        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void shouldRejectZeroPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminActivityLogService.getActivityLogs(0, 0)
        );

        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void shouldRejectPageSizeAbove100() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminActivityLogService.getActivityLogs(0, 101)
        );

        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void shouldRejectInvalidDateRange() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminActivityLogService.getActivityLogs(
                        0,
                        20,
                        null,
                        null,
                        null,
                        null,
                        LocalDate.of(2026, 12, 23),
                        LocalDate.of(2026, 12, 1)
                )
        );

        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void shouldRejectInvalidActionType() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminActivityLogService.getActivityLogs(
                        0,
                        20,
                        null,
                        null,
                        null,
                        "INVALID_ACTION",
                        null,
                        null
                )
        );

        verifyNoInteractions(adminActivityLogRepository);
    }

    @Test
    void shouldRejectNonPositiveTargetUserId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminActivityLogService.getActivityLogs(
                        0,
                        20,
                        null,
                        null,
                        0L,
                        null,
                        null,
                        null
                )
        );

        verifyNoInteractions(adminActivityLogRepository);
    }
}
