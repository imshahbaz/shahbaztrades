package com.app.shahbaztrades.components.auth;

import com.app.shahbaztrades.model.dto.auth.GoogleUser;
import com.app.shahbaztrades.service.MongoConfigService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.google.auth.oauth2.TokenVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Verifies Google Sign-In ID tokens and maps their payload to {@link GoogleUser}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoogleIdTokenVerifier {

    private final MongoConfigService mongoConfigService;
    private final JsonMapper jsonMapper;
    private volatile TokenVerifier verifier;

    public GoogleUser validateIdToken(String idTokenString) {
        if (StringUtils.isEmpty(idTokenString)) {
            throw new IllegalArgumentException("Empty ID token");
        }

        try {
            var result = getVerifier().verify(idTokenString);
            return jsonMapper.convertValue(result.getPayload(), GoogleUser.class);
        } catch (TokenVerifier.VerificationException e) {
            log.warn("Google ID token verification failed: {}", e.getMessage());
            return null;
        } catch (Exception e) {
            log.error("Unexpected error during Google ID token verification", e);
            return null;
        }
    }

    private TokenVerifier getVerifier() {
        if (verifier == null) {
            synchronized (this) {
                if (verifier == null) {
                    verifier = TokenVerifier.newBuilder()
                            .setAudience(mongoConfigService.getConfig().getGoogleAuth().getClientId())
                            .build();
                }
            }
        }
        return verifier;
    }
}
