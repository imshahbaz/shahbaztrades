package com.app.shahbaztrades.components.angelone;

import com.app.shahbaztrades.model.dto.angelone.websocket.AngelOneLoginResponse;
import com.app.shahbaztrades.model.entity.ServerConfigurations;
import com.app.shahbaztrades.util.HttpUtil;
import com.app.shahbaztrades.util.TotpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Component
public class AngelOneAuthClient {

    private final RestClient restClient;

    public AngelOneAuthClient(
            RestClient.Builder restClientBuilder,
            @Value("${angelone.api.base-url:https://apiconnect.angelone.in}") String baseUrl,
            @Value("${angelone.auth.timeout-seconds:10}") long timeoutSeconds
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(HttpUtil.requestFactory(Duration.ofSeconds(timeoutSeconds)))
                .build();
    }

    public AngelOneLoginResponse.LoginData getWebsocketLogin(ServerConfigurations.AngelOneConfig config) {
        String otp = TotpUtil.generateTOTP(config.getSeed());
        if (otp.isEmpty()) {
            throw new IllegalStateException("Failed to generate TOTP");
        }

        AngelOneLoginResponse response = restClient.post()
                .uri("/rest/auth/angelbroking/user/v1/loginByPassword")
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-UserType", "USER")
                .header("X-SourceID", "WEB")
                .header("X-ClientLocalIP", "127.0.0.1")
                .header("X-ClientPublicIP", "127.0.0.1")
                .header("X-MACAddress", "MAC")
                .header("X-PrivateKey", config.getApiKey())
                .body(Map.of(
                        "clientcode", config.getClientId(),
                        "password", config.getPassword(),
                        "totp", otp
                ))
                .retrieve()
                .body(AngelOneLoginResponse.class);

        if (response == null || !response.isStatus()) {
            String msg = (response != null) ? response.getMessage() : "No response";
            log.error("AngelOne login rejected: {}", msg);
            throw new IllegalStateException("Broker auth failed: " + msg);
        }

        return response.getData();
    }
}
