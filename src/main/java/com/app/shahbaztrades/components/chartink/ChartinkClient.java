package com.app.shahbaztrades.components.chartink;

import com.app.shahbaztrades.util.Constants;
import com.app.shahbaztrades.util.HttpUtil;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

@Component
public class ChartinkClient {

    private static final String BASE_URL = "https://chartink.com";
    private final RestClient restClient;
    private final ChartinkSessionProvider sessionProvider;

    public ChartinkClient(RestClient.Builder restClientBuilder, ChartinkSessionProvider sessionProvider) {
        this.restClient = restClientBuilder
                .baseUrl(BASE_URL)
                .defaultHeader("Accept", "application/json")
                .requestFactory(HttpUtil.requestFactory(Duration.ofSeconds(25)))
                .build();
        this.sessionProvider = sessionProvider;
    }

    public String fetchCsrfToken() {
        return sessionProvider.fetchCsrfToken();
    }

    public String fetchData(String token, Map<String, String> payload) {
        return executePost("/screener/process", token, payload);
    }

    public String fetchBackTestData(String token, Map<String, String> payload) {
        return executePost("/backtest/process", token, payload);
    }

    private String executePost(String endpoint, String token, Map<String, String> payload) {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        payload.forEach(formData::add);

        return restClient.post()
                .uri(endpoint)
                .header("X-XSRF-TOKEN", token)
                .header("Cookie", sessionProvider.cookieHeader())
                .header("User-Agent", Constants.DEFAULT_UA)
                .header("Referer", BASE_URL + "/")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formData)
                .retrieve()
                .body(String.class);
    }
}