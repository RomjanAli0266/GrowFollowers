package com.growfollowers.analytics.service;

import com.growfollowers.analytics.dto.NotificationPreferenceRequest;
import com.growfollowers.analytics.dto.NotificationPreferenceResponse;
import com.growfollowers.analytics.entity.NotificationPreference;
import com.growfollowers.analytics.repository.NotificationPreferenceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository repository;

    public NotificationPreferenceService(
            NotificationPreferenceRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional
    public NotificationPreferenceResponse getPreferences(Long userId) {
        validateUser(userId);

        NotificationPreference preference = repository
                .findByUserId(userId)
                .orElseGet(() -> repository.save(
                        new NotificationPreference(userId)
                ));

        return new NotificationPreferenceResponse(preference);
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(
            Long userId,
            NotificationPreferenceRequest request
    ) {
        validateUser(userId);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification preferences are required"
            );
        }

        NotificationPreference preference = repository
                .findByUserId(userId)
                .orElseGet(() -> new NotificationPreference(userId));

        preference.setNotificationsEnabled(
                request.notificationsEnabled()
        );

        preference.setGoalCompletionEnabled(
                request.goalCompletionEnabled()
        );

        return new NotificationPreferenceResponse(
                repository.save(preference)
        );
    }

    private void validateUser(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not authenticated"
            );
        }
    }
}