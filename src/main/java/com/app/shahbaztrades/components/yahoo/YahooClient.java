package com.app.shahbaztrades.components.yahoo;

import com.app.shahbaztrades.model.dto.market.Candle;
import com.app.shahbaztrades.model.enums.YahooTimeRange;
import com.app.shahbaztrades.repo.redis.YahooMonthlyHistoricalDataRepo;
import com.app.shahbaztrades.util.DateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class YahooClient {

    private static final String DAILY_INTERVAL = "1d";

    private final YahooChartHttpClient yahooChartHttpClient;
    private final YahooChartMapper yahooChartMapper;
    private final YahooMonthlyHistoricalDataRepo<List<Candle>> yahooMonthlyHistoricalDataRepo;

    public List<Candle> getMonthlyHistoricalData(String symbol) {
        List<Candle> cached = yahooMonthlyHistoricalDataRepo.get(symbol);
        if (cached != null) {
            return cached;
        }

        var lock = yahooMonthlyHistoricalDataRepo.getLock(symbol);
        try {
            if (!lock.tryLock(2, -1, TimeUnit.SECONDS)) {
                log.warn("Could not acquire distributed lock within 2 seconds for symbol: {}. Returning empty list.", symbol);
                return Collections.emptyList();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Collections.emptyList();
        }

        try {
            return fetchAndCache(symbol, YahooTimeRange.RANGE_1MO.getValue(), DAILY_INTERVAL);
        } finally {
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private List<Candle> fetchAndCache(String symbol, String timeRange, String interval) {
        try {
            List<Candle> cached = yahooMonthlyHistoricalDataRepo.get(symbol);
            if (cached != null) {
                return cached;
            }

            log.info("Fetching fresh historical data from Yahoo for: {}", symbol);
            var response = yahooChartHttpClient.fetchChart(symbol, timeRange, interval);

            List<Candle> list = yahooChartMapper.toCandles(response);
            if (!list.isEmpty()) {
                Collections.reverse(list);
                yahooMonthlyHistoricalDataRepo.set(symbol, list, DateUtil.getDurationUntilMarketOpen(Duration.ofMinutes(10)));
            }

            return list;
        } catch (Exception e) {
            log.error("Critical failure fetching Yahoo data for {}", symbol, e);
            return Collections.emptyList();
        }
    }
}