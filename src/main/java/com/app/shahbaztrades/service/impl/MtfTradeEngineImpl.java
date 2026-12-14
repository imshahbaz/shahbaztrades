package com.app.shahbaztrades.service.impl;

import com.app.shahbaztrades.components.strategy.DailyTradingStrategy;
import com.app.shahbaztrades.model.entity.Order;
import com.app.shahbaztrades.service.MtfTradeEngine;
import com.app.shahbaztrades.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class MtfTradeEngineImpl implements MtfTradeEngine {

    private final OrderService orderService;
    private final DailyTradingStrategyRegistry dailyTradingStrategyRegistry;
    private final AsyncTaskExecutor asyncTaskExecutor;

    @Override
    @Async("taskExecutor")
    public void initiateMtfOrders() {
        forEachTodayOrder("Initiate MTF", DailyTradingStrategy::initialiseTrade);
    }

    @Override
    @Async("taskExecutor")
    public void updateMtfOrderStatus() {
        forEachTodayOrder("Update MTF Status", DailyTradingStrategy::updateTradeStatus);
    }

    @Override
    @Async("taskExecutor")
    public void startTrading() {
        forEachTodayOrder("Start Trading", DailyTradingStrategy::startTrading);
    }

    @Override
    public void startTradingV2() {
        var orders = orderService.getTodayOrders();
        if (CollectionUtils.isEmpty(orders)) {
            log.info("No Orders found for today for v2");
            return;
        }
        var delayedExecutor = CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS, asyncTaskExecutor);
        for (var order : orders) {
            CompletableFuture.supplyAsync(() -> dailyTradingStrategyRegistry.getStrategy(order.getStrategyName()), asyncTaskExecutor)
                    .thenApply(strategy -> {
                        strategy.initialiseTrade(order);
                        return strategy;
                    })
                    .thenApplyAsync(strategy -> {
                        strategy.updateTradeStatus(order);
                        return strategy;
                    }, delayedExecutor)
                    .thenAcceptAsync(strategy -> strategy.startTrading(order), delayedExecutor)
                    .exceptionally(e -> {
                        log.error("Error during execution for order {}", order.getId(), e);
                        return null;
                    });
        }
    }

    /**
     * Runs one step of the daily run over today's orders. A failure is contained to its own order:
     * one broker rejection must not abandon everyone else's orders for the day.
     */
    private void forEachTodayOrder(String step, BiConsumer<DailyTradingStrategy, Order> action) {
        var orders = orderService.getTodayOrders();
        if (CollectionUtils.isEmpty(orders)) {
            log.info("No Orders found for today for {}", step);
            return;
        }

        for (var order : orders) {
            asyncTaskExecutor.execute(() -> {
                try {
                    action.accept(dailyTradingStrategyRegistry.getStrategy(order.getStrategyName()), order);
                } catch (Exception e) {
                    log.error("Error during {} for order {}", step, order.getId(), e);
                }
            });
        }
    }
}
