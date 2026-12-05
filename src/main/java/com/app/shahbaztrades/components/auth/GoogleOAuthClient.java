package com.app.shahbaztrades.components.auth;

import com.app.shahbaztrades.model.dto.auth.GoogleUser;
import com.app.shahbaztrades.service.MongoConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Handles Google OAuth2 authorization-code exchange and userinfo retrieval.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoogleOAuthClient {

    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String USERINFO_URL = "https://www.googleapis.com/oauth2/v2/userinfo?access_token=";

    private final MongoConfigService mongoConfigService;
    private final RestClient restClient;

    public GoogleUser googleCallbackProcessing(String code, String uuid) {
        try {
            String accessToken = exchangeCodeForToken(code);
            return fetchGoogleUserInfo(accessToken);
        } catch (Exception e) {
            log.error("Google background processing failed for UUID: {}", uuid, e);
            return null;
        }
    }

    private String exchangeCodeForToken(String code) {
        var config = mongoConfigService.getConfig().getGoogleAuth();

        Map<String, String> params = Map.of(
                "code", code,
                "client_id", config.getClientId(),
                "client_secret", config.getSecret(),
                "redirect_uri", config.getCallbackUrl(),
                "grant_type", "authorization_code"
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restClient.post()
                .uri(TOKEN_URL)
                .body(params)
                .retrieve()
                .body(Map.class);
        if (response == null || !response.containsKey("access_token")) {
            throw new IllegalStateException("Failed to exchange code for access token");
        }
        return (String) response.get("access_token");
    }

    private GoogleUser fetchGoogleUserInfo(String accessToken) {
        return restClient.get()
                .uri(USERINFO_URL + accessToken)
                .retrieve()
                .body(GoogleUser.class);
    }
}
