package com.app.shahbaztrades.components.angelone;

import com.app.shahbaztrades.service.BrokerSession;
import jakarta.websocket.ClientEndpointConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.app.shahbaztrades.util.Constants.BEARER_PREFIX;

@Component
@RequiredArgsConstructor
public class SmartStreamAuthConfigurator extends ClientEndpointConfig.Configurator {

    private final BrokerSession brokerSession;

    @Override
    public void beforeRequest(Map<String, List<String>> headers) {
        headers.put("Authorization", List.of(BEARER_PREFIX + brokerSession.jwtToken()));
        headers.put("x-api-key", List.of(brokerSession.apiKey()));
        headers.put("x-client-code", List.of(brokerSession.clientId()));
        headers.put("x-feed-token", List.of(brokerSession.feedToken()));
    }
}
