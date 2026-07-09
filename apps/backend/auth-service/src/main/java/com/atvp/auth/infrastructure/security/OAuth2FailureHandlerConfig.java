package com.atvp.auth.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.web.AuthenticationFailureHandler;

@Configuration
public class OAuth2FailureHandlerConfig {

    @Bean
    public AuthenticationFailureHandler oAuth2FailureHandler(
            @Value("${atvp.frontend-base-url}") String frontendBaseUrl) {
        return (request, response, exception) ->
                response.sendRedirect(frontendBaseUrl + "/login?error=oauth_failed");
    }
}
