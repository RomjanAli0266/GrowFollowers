package com.growfollowers.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.user.dto.RegisterRequest;
import com.growfollowers.user.service.UserService;
import com.growfollowers.user.security.JwtService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.growfollowers.user.repository.UserRepository;
import com.growfollowers.user.service.AdminActivityLogService;

@WebMvcTest
@AutoConfigureMockMvc(addFilters = false)
class UserControllerRegistrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AdminActivityLogService adminActivityLogService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void validRegistrationShouldReturnCreated() throws Exception {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("test@example.com");
        request.setPassword("StrongPass123");

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(userService).registerUser(any(RegisterRequest.class));
    }

    @Test
    void missingFullNameShouldReturnBadRequest() throws Exception {

        String request = """
                {
                    "email": "test@example.com",
                    "password": "StrongPass123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void invalidEmailShouldReturnBadRequest() throws Exception {

        String request = """
                {
                    "fullName": "Test User",
                    "email": "invalid-email",
                    "password": "StrongPass123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void shortPasswordShouldReturnBadRequest() throws Exception {

        String request = """
                {
                    "fullName": "Test User",
                    "email": "test@example.com",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void missingPasswordShouldReturnBadRequest() throws Exception {

        String request = """
                {
                    "fullName": "Test User",
                    "email": "test@example.com"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }
}