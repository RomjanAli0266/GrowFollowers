
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessAccountResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstagramBusinessAccountServiceTest {

    private HttpClient httpClient;
    private InstagramBusinessAccountService service;

    @BeforeEach
    void setUp() {
        httpClient = mock(HttpClient.class);

        service = new InstagramBusinessAccountService(
                new ObjectMapper(),
                httpClient
        );

        ReflectionTestUtils.setField(
                service,
                "graphApiVersion",
                "v22.0"
        );
    }

    @Test
    void returnsAssignedInstagramAccounts() throws Exception {

        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                    "data": [
                        {
                            "id": "17841400000000001",
                            "username": "test_instagram"
                        }
                    ]
                }
                """);

        when(httpClient.send(
                any(java.net.http.HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        InstagramBusinessAccountResponse result =
                service.getAssignedAccounts("mock-access-token");

        assertNotNull(result.getData());
        assertEquals(1, result.getData().size());
        assertEquals(
                "17841400000000001",
                result.getData().get(0).getId()
        );
        assertEquals(
                "test_instagram",
                result.getData().get(0).getUsername()
        );
    }

    @Test
    void identifiesInvalidAccessToken() throws Exception {

        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(400);
        when(response.body()).thenReturn("""
                {
                    "error": {
                        "message": "Invalid OAuth access token.",
                        "type": "OAuthException",
                        "code": 190
                    }
                }
                """);

        when(httpClient.send(
                any(java.net.http.HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        InstagramBusinessAccountService.MetaApiException exception =
                assertThrows(
                        InstagramBusinessAccountService.MetaApiException.class,
                        () -> service.getAssignedAccounts("mock-access-token")
                );

        assertTrue(exception.isInvalidAccessToken());
    }

    @Test
    void identifiesInvalidTokenSubcode() throws Exception {

        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(400);
        when(response.body()).thenReturn("""
                {
                    "error": {
                        "type": "OAuthException",
                        "code": 190,
                        "error_subcode": 463
                    }
                }
                """);

        when(httpClient.send(
                any(java.net.http.HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        InstagramBusinessAccountService.MetaApiException exception =
                assertThrows(
                        InstagramBusinessAccountService.MetaApiException.class,
                        () -> service.getAssignedAccounts("mock-access-token")
                );

        assertTrue(exception.isInvalidAccessToken());
    }

    @Test
    void treatsOtherMetaErrorsAsGenericFailures() throws Exception {

        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(403);
        when(response.body()).thenReturn("""
                {
                    "error": {
                        "message": "Permission denied.",
                        "type": "GraphMethodException",
                        "code": 200
                    }
                }
                """);

        when(httpClient.send(
                any(java.net.http.HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        InstagramBusinessAccountService.MetaApiException exception =
                assertThrows(
                        InstagramBusinessAccountService.MetaApiException.class,
                        () -> service.getAssignedAccounts("mock-access-token")
                );

        assertFalse(exception.isInvalidAccessToken());
    }

    @Test
    void rejectsMissingAccessToken() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getAssignedAccounts(" ")
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void rejectsSuccessfulResponseWithoutAccountList() throws Exception {

        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                    "paging": {}
                }
                """);

        when(httpClient.send(
                any(java.net.http.HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> service.getAssignedAccounts("mock-access-token")
        );
    }
}
