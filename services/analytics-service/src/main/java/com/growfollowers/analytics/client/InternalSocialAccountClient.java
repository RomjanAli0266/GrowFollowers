
package com.growfollowers.analytics.client;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class InternalSocialAccountClient {

    private final RestClient restClient;

    public InternalSocialAccountClient(
            @Value("${growfollowers.internal.api-key}") String internalApiKey,
            @Value("${growfollowers.social-media.base-url}") String socialMediaBaseUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(socialMediaBaseUrl)
                .defaultHeader("X-Internal-API-Key", internalApiKey)
                .build();
    }

    public List<SocialAccountResponse> getAllAccounts() {

        SocialAccountResponse[] accounts = restClient.get()
                .uri("/internal/social-accounts")
                .retrieve()
                .body(SocialAccountResponse[].class);

        return accounts == null
                ? List.of()
                : List.of(accounts);
    }
}
