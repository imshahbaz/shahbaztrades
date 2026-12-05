package com.app.shahbaztrades.service.impl;

import com.app.shahbaztrades.model.dto.chartink.ChartInkBacktestMarginDto;
import com.app.shahbaztrades.model.dto.strategy.StrategyDto;
import com.app.shahbaztrades.model.entity.Strategy;
import com.app.shahbaztrades.model.enums.TimeFrame;
import com.app.shahbaztrades.service.ChartInkService;
import com.app.shahbaztrades.service.MarketDataQuery;
import com.app.shahbaztrades.service.StrategyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StrategyBacktestServiceImplTest {

    @Mock
    private StrategyService strategyService;
    @Mock
    private ChartInkService chartInkService;
    @Mock
    private MarketDataQuery marketDataQuery;
    @Mock
    private MongoTemplate mongoTemplate;

    private StrategyBacktestServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StrategyBacktestServiceImpl(strategyService, chartInkService, marketDataQuery, mongoTemplate);
    }

    @Test
    void updateStrategyBacktestData_isANoOpWithoutActiveDailyStrategies() {
        when(strategyService.getAllStrategies(TimeFrame.DAILY)).thenReturn(List.of());

        service.updateStrategyBacktestData();

        verify(chartInkService, never()).fetchBacktestDataWithMargin(anyString());
        verify(strategyService, never()).refreshStrategyCache();
    }

    @Test
    void updateStrategyBacktestData_skipsTheWriteWhenNoTradesCouldBeEvaluated() {
        // Writing a 0% success rate off zero trades would corrupt the strategy ranking.
        when(strategyService.getAllStrategies(TimeFrame.DAILY))
                .thenReturn(List.of(StrategyDto.builder().name("RSI").build()));
        when(chartInkService.fetchBacktestDataWithMargin("RSI")).thenReturn(List.of());

        service.updateStrategyBacktestData();

        verify(mongoTemplate, never()).updateFirst(any(Query.class), any(Update.class), eq(Strategy.class));
        verify(strategyService).refreshStrategyCache();
    }

    @Test
    void updateStrategyBacktestData_refreshesTheCacheAfterProcessing() {
        when(strategyService.getAllStrategies(TimeFrame.DAILY))
                .thenReturn(List.of(StrategyDto.builder().name("RSI").build()));
        when(chartInkService.fetchBacktestDataWithMargin("RSI"))
                .thenReturn(List.<ChartInkBacktestMarginDto>of());

        service.updateStrategyBacktestData();

        verify(strategyService).refreshStrategyCache();
    }
}
