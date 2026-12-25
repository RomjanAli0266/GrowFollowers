
package com.growfollowers.socialmedia.client;

import com.growfollowers.socialmedia.dto.UserAccountStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class InternalUserStatusClient {

    private final RestClient restClient;

    public InternalUserStatusClient(
            @Value("${growfollowers.internal.api-key}") String internalApiKey,
            @Value("${growfollowers.user-service.base-url}") String userServiceBaseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(userServiceBaseUrl)
                .defaultHeader("X-Internal-API-Key", internalApiKey)
                .build();
    }

    public boolean isUserActive(Long userId) {

        UserAccountStatusResponse response = restClient.get()
                .uri("/internal/users/{userId}/status", userId)
                .retrieve()
                .body(UserAccountStatusResponse.class);

        if (response == null
                || response.userId() == null
                || !userId.equals(response.userId())
                || response.active() == null) {

            throw new IllegalStateException(
                    "User Service returned an invalid account status response"
            );
        }

        return response.active();
    }
}
