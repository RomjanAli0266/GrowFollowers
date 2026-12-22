
package com.growfollowers.analytics.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class InternalFacebookMetricsClient {

    private final RestClient restClient;

    public InternalFacebookMetricsClient(
            @Value("${growfollowers.internal.api-key}") String internalApiKey,
            @Value("${growfollowers.social-media.base-url}") String socialMediaBaseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(socialMediaBaseUrl)
                .defaultHeader("X-Internal-API-Key", internalApiKey)
                .build();
    }

    public Map<String, Long> getMetrics(
            Long userId,
            Long socialAccountId) {

        Map<String, Long> response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/internal/facebook/{accountId}/metrics")
                        .queryParam("userId", userId)
                        .build(socialAccountId))
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Long>>() {});

        return response == null ? Map.of() : response;
    }
}
