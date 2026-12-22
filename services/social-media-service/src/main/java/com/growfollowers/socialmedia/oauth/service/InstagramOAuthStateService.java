
package com.growfollowers.socialmedia.oauth.service;

import com.growfollowers.socialmedia.oauth.entity.InstagramOAuthState;
import com.growfollowers.socialmedia.oauth.repository.InstagramOAuthStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class InstagramOAuthStateService {

    private final InstagramOAuthStateRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();

    public InstagramOAuthStateService(
            InstagramOAuthStateRepository repository) {
        this.repository = repository;
    }

    public String createState(Long userId) {
        return createState(userId, null);
    }

    // Facebook Page ID is optional until the user selects a Page.
    public String createFacebookState(
            Long userId,
            String facebookPageId) {

        if (userId == null) {
            throw new IllegalArgumentException("Invalid OAuth user");
        }

        String normalizedPageId = null;

        if (facebookPageId != null && !facebookPageId.isBlank()) {
            normalizedPageId = facebookPageId.trim();

            if (!normalizedPageId.matches("\\d{1,100}")) {
                throw new IllegalArgumentException(
                        "Invalid Facebook Page ID"
                );
            }
        }

        return createState(userId, normalizedPageId);
    }

    private String createState(Long userId, String facebookPageId) {

        if (userId == null) {
            throw new IllegalArgumentException("Invalid OAuth user");
        }

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String rawState = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        InstagramOAuthState state = new InstagramOAuthState();
        state.setStateHash(hashState(rawState));
        state.setUserId(userId);
        state.setFacebookPageId(facebookPageId);
        state.setExpiresAt(
                Instant.now().plus(5, ChronoUnit.MINUTES)
        );

        repository.save(state);

        return rawState;
    }

    @Transactional
    public Long consumeState(String rawState) {
        return consumeStateDetails(rawState).getUserId();
    }

    @Transactional
    public OAuthStateData consumeStateDetails(String rawState) {

        if (rawState == null || rawState.isBlank()) {
            throw new IllegalArgumentException("Invalid OAuth state");
        }

        String stateHash = hashState(rawState);
        Instant now = Instant.now();

        int updated = repository.consumeState(stateHash, now);

        if (updated != 1) {
            throw new IllegalArgumentException(
                    "OAuth state is invalid, expired, or already used"
            );
        }

        InstagramOAuthState state = repository.findByStateHash(stateHash)
                .orElseThrow(() ->
                        new IllegalStateException("OAuth state not found"));

        return new OAuthStateData(
                state.getUserId(),
                state.getFacebookPageId()
        );
    }

    private String hashState(String rawState) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawState.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash OAuth state",
                    exception
            );
        }
    }

    public static class OAuthStateData {

        private final Long userId;
        private final String facebookPageId;

        public OAuthStateData(
                Long userId,
                String facebookPageId) {
            this.userId = userId;
            this.facebookPageId = facebookPageId;
        }

        public Long getUserId() {
            return userId;
        }

        public String getFacebookPageId() {
            return facebookPageId;
        }
    }
}
