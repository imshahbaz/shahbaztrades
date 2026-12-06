package com.app.shahbaztrades.components.yahoo;

import com.app.shahbaztrades.model.dto.yahoo.YahooChartResponse;
import com.app.shahbaztrades.util.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * HTTP client for fetching chart data from Yahoo Finance.
 */
@Slf4j
@Component
public class YahooChartHttpClient {

    private static final String BASE_URL = "https://query1.finance.yahoo.com/v8/finance/chart";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0.0.0 Safari/537.36";

    private final RestClient restClient;

    public YahooChartHttpClient(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .baseUrl(BASE_URL)
                .requestFactory(HttpUtil.requestFactory(Duration.ofSeconds(15)))
                .defaultHeader("User-Agent", USER_AGENT)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public YahooChartResponse fetchChart(String symbol, String timeRange, String interval) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/{symbol}.NS")
                        .queryParam("range", timeRange)
                        .queryParam("interval", interval)
                        .build(symbol))
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        (_, resp) ->
                                log.error("Yahoo API Error: {} {}", resp.getStatusCode(), resp.getStatusText()))
                .body(YahooChartResponse.class);
    }
}
