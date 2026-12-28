
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.FacebookPageListResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class FacebookPageDiscoveryService {

    private static final Logger logger =
            LoggerFactory.getLogger(FacebookPageDiscoveryService.class);

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public FacebookPageDiscoveryService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    // Existing automatic Page discovery with pagination
    public List<FacebookPageListResponse.FacebookPage> getManagedPages(
            String accessToken) {

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Facebook access token is missing."
            );
        }

        List<FacebookPageListResponse.FacebookPage> allPages =
                new ArrayList<>();

        Set<String> processedCursors = new HashSet<>();
        String afterCursor = null;

        try {
            while (true) {

                UriComponentsBuilder builder = UriComponentsBuilder
                        .fromUriString(
                                "https://graph.facebook.com/"
                                        + graphApiVersion
                                        + "/me/accounts"
                        )
                        .queryParam(
                                "fields",
                                "id,name,access_token,tasks"
                        )
                        .queryParam("limit", 100);

                if (afterCursor != null) {
                    builder.queryParam("after", afterCursor);
                }

                URI uri = builder.build().encode().toUri();

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(uri)
                        .header("Accept", "application/json")
                        .header("Authorization", "Bearer " + accessToken)
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                JsonNode body = objectMapper.readTree(response.body());

                if (response.statusCode() < 200
                        || response.statusCode() >= 300) {

                    logMetaError(
                            "Facebook Page discovery",
                            response.statusCode(),
                            body
                    );

                    throw new IllegalStateException(
                            "Facebook Page discovery failed."
                    );
                }

                FacebookPageListResponse pageResponse =
                        objectMapper.treeToValue(
                                body,
                                FacebookPageListResponse.class
                        );

                if (pageResponse.getData() != null) {
                    allPages.addAll(pageResponse.getData());
                }

                logger.info(
                        "Facebook Page discovery response: HTTP={}, "
                                + "pagesInResponse={}, totalPages={}",
                        response.statusCode(),
                        pageResponse.getData() == null
                                ? 0
                                : pageResponse.getData().size(),
                        allPages.size()
                );

                if (pageResponse.getData() != null) {
                    for (FacebookPageListResponse.FacebookPage page
                            : pageResponse.getData()) {

                        logger.info(
                                "Facebook Page discovered: id={}, name={}, tasks={}",
                                page.getId(),
                                page.getName(),
                                page.getTasks()
                        );
                    }
                }

                JsonNode nextCursor = body.path("paging")
                        .path("cursors")
                        .path("after");

                boolean hasNext = body.path("paging")
                        .path("next")
                        .isTextual();

                if (!hasNext
                        || nextCursor.isMissingNode()
                        || nextCursor.isNull()
                        || nextCursor.asText().isBlank()) {
                    break;
                }

                afterCursor = nextCursor.asText();

                if (!processedCursors.add(afterCursor)) {
                    throw new IllegalStateException(
                            "Facebook pagination returned a repeated cursor."
                    );
                }
            }

            logger.info(
                    "Facebook Page discovery completed. Total Pages found={}",
                    allPages.size()
            );

            return allPages;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Facebook Page discovery was interrupted."
            );

        } catch (Exception exception) {

            if (exception instanceof IllegalStateException) {
                throw (IllegalStateException) exception;
            }

            logger.error(
                    "Unexpected Facebook Page discovery error. ErrorType={}",
                    exception.getClass().getSimpleName()
            );

            throw new IllegalStateException(
                    "Unable to retrieve Facebook Pages."
            );
        }
    }

    // New direct lookup using the authenticated user's access token
    public FacebookPageListResponse.FacebookPage getPageById(
            String pageId,
            String userAccessToken) {

        if (pageId == null || !pageId.trim().matches("\\d{1,100}")) {
            throw new IllegalArgumentException(
                    "Invalid Facebook Page ID."
            );
        }

        if (userAccessToken == null || userAccessToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Facebook access token is missing."
            );
        }

        String normalizedPageId = pageId.trim();

        try {
            URI uri = UriComponentsBuilder
                    .fromUriString(
                            "https://graph.facebook.com/"
                                    + graphApiVersion
                                    + "/"
                                    + normalizedPageId
                    )
                    .queryParam(
                            "fields",
                            "id,name,access_token"
                    )
                    .build()
                    .encode()
                    .toUri();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + userAccessToken)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            JsonNode body = objectMapper.readTree(response.body());

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                logMetaError(
                        "Facebook direct Page lookup",
                        response.statusCode(),
                        body
                );

                throw new IllegalStateException(
                        "Unable to access the requested Facebook Page. "
                                + "Check Page access and app permissions."
                );
            }

            FacebookPageListResponse.FacebookPage page =
                    objectMapper.treeToValue(
                            body,
                            FacebookPageListResponse.FacebookPage.class
                    );

            if (page.getId() == null
                    || !normalizedPageId.equals(page.getId())) {

                throw new IllegalStateException(
                        "Facebook returned a different Page ID."
                );
            }

            if (page.getName() == null || page.getName().isBlank()) {
                throw new IllegalStateException(
                        "Facebook Page name was not returned."
                );
            }

            if (page.getAccessToken() == null
                    || page.getAccessToken().isBlank()) {

                throw new IllegalStateException(
                        "Facebook did not provide a Page access token. "
                                + "Check the granted permissions."
                );
            }

            logger.info(
                    "Facebook direct Page lookup successful: id={}, name={}",
                    page.getId(),
                    page.getName()
            );

            return page;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Facebook Page lookup was interrupted."
            );

        } catch (Exception exception) {

            if (exception instanceof IllegalStateException) {
                throw (IllegalStateException) exception;
            }

            logger.error(
                    "Unexpected Facebook direct Page lookup error. ErrorType={}",
                    exception.getClass().getSimpleName()
            );

            throw new IllegalStateException(
                    "Unable to retrieve the requested Facebook Page."
            );
        }
    }

    private void logMetaError(
            String operation,
            int httpStatus,
            JsonNode body) {

        JsonNode error = body.path("error");

        logger.error(
                "{} failed. HTTP status={}, errorCode={}, errorType={}",
                operation,
                httpStatus,
                error.path("code").asText("unknown"),
                error.path("type").asText("unknown")
        );
    }
}
