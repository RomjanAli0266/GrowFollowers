
package com.growfollowers.analytics.client;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

@Component
public class InternalSocialAccountClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public InternalSocialAccountClient(
            @Value("${growfollowers.internal.api-key}") String internalApiKey,
            @Value("${growfollowers.social-media.base-url}") String socialMediaBaseUrl
    ) {
        this.internalApiKey = internalApiKey;

        this.restClient = RestClient.builder()
                .baseUrl(socialMediaBaseUrl)
                .defaultHeader("X-Internal-API-Key", internalApiKey)
                .build();
    }

    @PostConstruct
    public void verifyInternalApiKeyConfiguration() {
        try {
            String fingerprint = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(internalApiKey.getBytes(StandardCharsets.UTF_8))
            ).substring(0, 12);

            System.out.println(
                    "[INTERNAL AUTH] Analytics key length: "
                            + internalApiKey.length()
                            + ", fingerprint: " + fingerprint
            );

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not verify internal API key", exception
            );
        }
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
