package com.app.shahbaztrades.service.impl;

import com.app.shahbaztrades.components.strategy.DailyTradingStrategy;
import com.app.shahbaztrades.exceptions.NotFoundException;
import com.app.shahbaztrades.model.entity.Order;
import com.app.shahbaztrades.model.enums.BrokerType;
import com.app.shahbaztrades.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.support.TaskExecutorAdapter;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MtfTradeEngineImplTest {

    @Mock
    private OrderService orderService;
    @Mock
    private DailyTradingStrategyRegistry dailyTradingStrategyRegistry;

    @Mock
    private DailyTradingStrategy strategy;

    private MtfTradeEngineImpl service;

    @BeforeEach
    void setUp() {
        service = new MtfTradeEngineImpl(orderService, dailyTradingStrategyRegistry,
                new TaskExecutorAdapter(Runnable::run));
    }

    private Order order(String id, String strategyName) {
        return Order.builder()
                .id(id).userId(7L).symbol("TCS").quantity(10)
                .broker(BrokerType.ZERODHA).strategyName(strategyName)
                .date(Instant.parse("2020-01-15T03:30:00Z"))
                .build();
    }

    @Test
    void initiateMtfOrders_dispatchesEachOrderToItsStrategy() {
        when(orderService.getTodayOrders()).thenReturn(List.of(order("o1", "TARGET PROFIT"), order("o2", "TRAILING PROFIT")));
        when(dailyTradingStrategyRegistry.getStrategy(anyString())).thenReturn(strategy);

        service.initiateMtfOrders();

        verify(strategy, times(2)).initialiseTrade(any(Order.class));
    }

    @Test
    void initiateMtfOrders_keepsGoingWhenOneOrderFails() {
        // One user's broker outage must not stop every other user's morning orders.
        when(orderService.getTodayOrders()).thenReturn(List.of(order("o1", "BAD"), order("o2", "TRAILING PROFIT")));
        when(dailyTradingStrategyRegistry.getStrategy("BAD")).thenThrow(new NotFoundException("no strategy"));
        when(dailyTradingStrategyRegistry.getStrategy("TRAILING PROFIT")).thenReturn(strategy);

        service.initiateMtfOrders();

        verify(strategy).initialiseTrade(any(Order.class));
    }

    @Test
    void initiateMtfOrders_isANoOpWhenThereAreNoOrders() {
        when(orderService.getTodayOrders()).thenReturn(List.of());

        service.initiateMtfOrders();

        verify(dailyTradingStrategyRegistry, never()).getStrategy(anyString());
    }

    @Test
    void updateMtfOrderStatus_dispatchesEachOrderAndSurvivesFailures() {
        when(orderService.getTodayOrders()).thenReturn(List.of(order("o1", "BAD"), order("o2", "TARGET PROFIT")));
        when(dailyTradingStrategyRegistry.getStrategy("BAD")).thenThrow(new NotFoundException("no strategy"));
        when(dailyTradingStrategyRegistry.getStrategy("TARGET PROFIT")).thenReturn(strategy);

        service.updateMtfOrderStatus();

        verify(strategy).updateTradeStatus(any(Order.class));
    }

    @Test
    void startTrading_dispatchesEachOrderAndSurvivesFailures() {
        when(orderService.getTodayOrders()).thenReturn(List.of(order("o1", "BAD"), order("o2", "TARGET PROFIT")));
        when(dailyTradingStrategyRegistry.getStrategy("BAD")).thenThrow(new NotFoundException("no strategy"));
        when(dailyTradingStrategyRegistry.getStrategy("TARGET PROFIT")).thenReturn(strategy);

        service.startTrading();

        verify(strategy).startTrading(any(Order.class));
    }
}
