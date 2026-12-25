
package com.growfollowers.analytics.client;

import com.growfollowers.analytics.dto.InternalUserRoleResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class InternalUserRoleClient {

    private final RestClient restClient;

    public InternalUserRoleClient(
            @Value("${growfollowers.internal.api-key}") String internalApiKey,
            @Value("${growfollowers.user-service.base-url}") String userServiceBaseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(userServiceBaseUrl)
                .defaultHeader("X-Internal-API-Key", internalApiKey)
                .build();
    }

    public InternalUserRoleResponse getCurrentUserState(Long userId) {

        InternalUserRoleResponse response = restClient.get()
                .uri("/internal/users/{userId}/role", userId)
                .retrieve()
                .body(InternalUserRoleResponse.class);

        if (response == null
                || response.userId() == null
                || !userId.equals(response.userId())
                || response.role() == null
                || response.role().isBlank()
                || response.active() == null) {

            throw new IllegalStateException(
                    "User Service returned an invalid user status response"
            );
        }

        return response;
    }

    public String getCurrentRole(Long userId) {
        return getCurrentUserState(userId).role();
    }
}
