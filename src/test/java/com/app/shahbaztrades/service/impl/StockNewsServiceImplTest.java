package com.app.shahbaztrades.service.impl;

import com.app.shahbaztrades.components.analysis.TradingViewClient;
import com.app.shahbaztrades.model.dto.analysis.TradingViewNewsResponse;
import com.app.shahbaztrades.repo.redis.TvNewsRedisRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockNewsServiceImplTest {

    @Mock
    private TradingViewClient tradingViewClient;
    @Mock
    private TvNewsRedisRepo<List<TradingViewNewsResponse.NewsItem>> tvNewsRedisRepo;

    private StockNewsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StockNewsServiceImpl(tradingViewClient, tvNewsRedisRepo);
    }

    @Test
    void getStockNews_servesTheCacheWithoutCallingTradingView() {
        var cached = List.of(new TradingViewNewsResponse.NewsItem("Headline", 1L));
        when(tvNewsRedisRepo.get("TCS")).thenReturn(cached);

        assertSame(cached, service.getStockNews("TCS"));

        verify(tvNewsRedisRepo, never()).set(anyString(), anyList(), any());
    }
}
