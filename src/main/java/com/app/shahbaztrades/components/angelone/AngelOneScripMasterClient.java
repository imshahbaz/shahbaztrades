package com.app.shahbaztrades.components.angelone;

import com.app.shahbaztrades.model.dto.angelone.MinimalInstrument;
import com.app.shahbaztrades.model.entity.Margin;
import com.app.shahbaztrades.util.HttpUtil;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.json.JsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class AngelOneScripMasterClient {

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String scripMasterUrl;

    public AngelOneScripMasterClient(
            JsonMapper jsonMapper,
            RestClient.Builder restClientBuilder,
            @Value("${angelone.scrip-master.url:https://margincalculator.angelbroking.com/OpenAPI_File/files/OpenAPIScripMaster.json}") String scripMasterUrl,
            @Value("${angelone.scrip-master.timeout-seconds:60}") long timeoutSeconds
    ) {
        this.jsonMapper = jsonMapper;
        this.scripMasterUrl = scripMasterUrl;
        this.restClient = restClientBuilder
                .requestFactory(HttpUtil.requestFactory(Duration.ofSeconds(timeoutSeconds)))
                .build();
    }

    public List<Margin> getTokens(Map<String, Margin> cachedMargin) {
        List<Margin> margins = new ArrayList<>();
        restClient.get()
                .uri(scripMasterUrl)
                .exchange((_, response) -> handleResponse(response, cachedMargin, margins));

        return margins;
    }

    private Void handleResponse(ClientHttpResponse response, Map<String, Margin> cachedMargin, List<Margin> margins) {
        try {
            if (response.getStatusCode().isError()) {
                log.error("Failed to fetch Scrip Master. Status: {}", response.getStatusCode());
                return null;
            }

            try (InputStream is = response.getBody();
                 JsonParser parser = jsonMapper.getFactory().createParser(is)) {

                if (parser.nextToken() != JsonToken.START_ARRAY) return null;

                while (parser.nextToken() == JsonToken.START_OBJECT) {
                    processInstrument(parser, cachedMargin, margins);
                }
            }
        } catch (IOException e) {
            log.error("Error while streaming Scrip Master JSON", e);
        }
        return null;
    }

    private void processInstrument(JsonParser parser, Map<String, Margin> cachedMargin, List<Margin> margins) throws IOException {
        MinimalInstrument inst = jsonMapper.readValue(parser, MinimalInstrument.class);
        Margin margin;
        if ("NSE".equals(inst.exchSeg()) && inst.symbol().endsWith("-EQ") && (margin = cachedMargin.get(inst.name())) != null) {
            margin.setToken(inst.token());
            margins.add(margin);
        }
    }
}
