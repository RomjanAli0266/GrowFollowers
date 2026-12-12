
package com.growfollowers.socialmedia.oauth.service;

import com.growfollowers.socialmedia.oauth.dto.MockYouTubeAuthorizationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class MockYouTubeOAuthService {

    private static final long EXPIRATION_SECONDS = 300;

    private static final String AUTHORIZATION_URL =
            "http://localhost:8090/api/social-accounts/youtube/mock/authorize";

    private final ConcurrentMap<String, PendingAuthorization>
            pendingAuthorizations = new ConcurrentHashMap<>();

    public MockYouTubeAuthorizationResponse generateAuthorizationUrl(
            Long userId) {

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User authentication is required"
            );
        }

        String state = UUID.randomUUID().toString();

        Instant expiresAt = Instant.now()
                .plusSeconds(EXPIRATION_SECONDS);

        pendingAuthorizations.put(
                state,
                new PendingAuthorization(userId, expiresAt)
        );

        String authorizationUrl =
                AUTHORIZATION_URL + "?state=" + state;

        return new MockYouTubeAuthorizationResponse(
                authorizationUrl,
                state,
                EXPIRATION_SECONDS
        );
    }

    public Long consumeAuthorizationState(String state) {

        if (state == null || state.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Authorization state is required"
            );
        }

        PendingAuthorization authorization =
                pendingAuthorizations.remove(state);

        if (authorization == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid or already used authorization state"
            );
        }

        if (Instant.now().isAfter(authorization.expiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Authorization state has expired"
            );
        }

        return authorization.userId();
    }

    private record PendingAuthorization(
            Long userId,
            Instant expiresAt
    ) {
    }
}
