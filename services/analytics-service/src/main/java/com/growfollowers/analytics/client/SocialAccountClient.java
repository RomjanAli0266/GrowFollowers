package com.growfollowers.analytics.client;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SocialAccountClient {

    private final RestClient restClient;

    public SocialAccountClient(
            @Value("${social.service.base-url:http://localhost:8082}")
            String socialServiceBaseUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(socialServiceBaseUrl)
                .build();
    }

    public SocialAccountResponse getAccount(
            Long socialAccountId,
            String authorizationHeader
    ) {
        try {
            return restClient.get()
                    .uri("/api/social-accounts/{accountId}", socialAccountId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().isError()) {
                            throw new ResponseStatusException(
                                    HttpStatus.FORBIDDEN,
                                    "Unable to access this social media account"
                            );
                        }

                        return response.bodyTo(SocialAccountResponse.class);
                    });

        } catch (HttpClientErrorException.Forbidden |
                 HttpClientErrorException.NotFound exception) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own this social media account"
            );
        }
    }

    public void verifyAccountOwnership(
            Long socialAccountId,
            String authorizationHeader
    ) {
        getAccount(socialAccountId, authorizationHeader);
    }
}