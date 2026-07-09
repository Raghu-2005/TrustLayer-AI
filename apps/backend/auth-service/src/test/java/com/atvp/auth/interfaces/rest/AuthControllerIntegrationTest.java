package com.atvp.auth.interfaces.rest;

import com.atvp.auth.application.port.EmailSender;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end verification of the core identity lifecycle against a real
 * Postgres instance (Testcontainers) — no mocked repositories. Only the
 * outbound EmailSender is mocked, since we don't want CI to depend on an
 * SMTP server; we capture the link it "sent" to drive the rest of the flow.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class AuthControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("atvp_auth_test")
            .withUsername("atvp")
            .withPassword("atvp");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailSender emailSender;

    @Test
    void fullLifecycle_registerVerifyLoginRefresh_succeeds() throws Exception {
        String email = "lifecycle-" + System.nanoTime() + "@example.com";

        // 1. Register
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email, "password", "SuperSecret123!"))))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailSender).sendVerificationEmail(anyString(), linkCaptor.capture());
        String verificationToken = extractTokenParam(linkCaptor.getValue());

        // 2. Login before verification should fail (email not verified)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email, "password", "SuperSecret123!"))))
                .andExpect(status().isUnauthorized());

        // 3. Verify email
        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("token", verificationToken))))
                .andExpect(status().isOk());

        // 4. Login succeeds now, returns a token pair
        String loginResponseJson = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email, "password", "SuperSecret123!"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        var loginResponse = objectMapper.readTree(loginResponseJson);
        assertThat(loginResponse.get("mfaRequired").asBoolean()).isFalse();
        String refreshToken = loginResponse.get("tokens").get("refreshToken").asText();
        assertThat(loginResponse.get("tokens").get("accessToken").asText()).isNotBlank();

        // 5. Refresh rotates the token
        String refreshResponseJson = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String rotatedRefreshToken = objectMapper.readTree(refreshResponseJson).get("refreshToken").asText();
        assertThat(rotatedRefreshToken).isNotEqualTo(refreshToken);

        // 6. Reusing the OLD (already-rotated) refresh token must be rejected (reuse detection)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());

        // 7. And because reuse revokes the whole family, the ROTATED token is now also dead
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", rotatedRefreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_duplicateEmail_returnsConflict() throws Exception {
        String email = "dup-" + System.nanoTime() + "@example.com";
        Map<String, String> body = Map.of("email", email, "password", "SuperSecret123!");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict());
    }

    @Test
    void register_weakPassword_returnsBadRequest() throws Exception {
        Map<String, String> body = Map.of("email", "weak@example.com", "password", "short");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    private String extractTokenParam(String link) {
        var matcher = Pattern.compile("token=([^&\\s]+)").matcher(link);
        if (!matcher.find()) {
            throw new IllegalStateException("No token param found in link: " + link);
        }
        return matcher.group(1);
    }
}
