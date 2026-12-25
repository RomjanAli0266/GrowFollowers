
package com.growfollowers.user.service;

import com.growfollowers.user.dto.AdminActivityLogResponse;
import com.growfollowers.user.entity.AdminActivityLog;
import com.growfollowers.user.repository.AdminActivityLogRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class AdminActivityLogService {

    private final AdminActivityLogRepository adminActivityLogRepository;

    public AdminActivityLogService(
            AdminActivityLogRepository adminActivityLogRepository) {
        this.adminActivityLogRepository = adminActivityLogRepository;
    }

    // Existing pagination method retained
    public Page<AdminActivityLogResponse> getActivityLogs(
            int page,
            int size) {

        return getActivityLogs(
                page, size, null, null, null, null, null, null
        );
    }

    // Search activity logs with optional filters
    public Page<AdminActivityLogResponse> getActivityLogs(
            int page,
            int size,
            String actorEmail,
            String targetUserEmail,
            Long targetUserId,
            String actionType,
            LocalDate fromDate,
            LocalDate toDate) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        if (fromDate != null && toDate != null
                && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException(
                    "From date cannot be after To date");
        }

        if (targetUserId != null && targetUserId < 1) {
            throw new IllegalArgumentException(
                    "Target user ID must be positive");
        }

        actorEmail = normalize(actorEmail);
        targetUserEmail = normalize(targetUserEmail);
        actionType = normalize(actionType);

        if (actionType != null
                && !actionType.equals("ROLE_CHANGED")
                && !actionType.equals("ACCOUNT_STATUS_CHANGED")) {
            throw new IllegalArgumentException(
                    "Invalid activity action type");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Page<AdminActivityLog> logs =
                adminActivityLogRepository.searchActivityLogs(
                        actorEmail,
                        targetUserEmail,
                        targetUserId,
                        actionType,
                        fromDate == null
                                ? null
                                : fromDate.atStartOfDay(),
                        toDate == null
                                ? null
                                : toDate.atTime(LocalTime.MAX),
                        pageable
                );

        return logs.map(log -> new AdminActivityLogResponse(
                log.getId(),
                log.getActorEmail(),
                log.getTargetUserId(),
                log.getTargetUserEmail(),
                log.getActionType(),
                log.getOldValue(),
                log.getNewValue(),
                log.getCreatedAt()
        ));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
