package com.app.shahbaztrades.components.observer;

import com.app.shahbaztrades.model.dto.order.ActiveMtfTrade;
import com.app.shahbaztrades.model.dto.strategy.ActiveTrade;
import com.app.shahbaztrades.util.DateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Coordinates registered {@link TickObserver}s and exposes a unified facade for trade watching,
 * monitoring counters, and end-of-session purging.
 */
@Component
@RequiredArgsConstructor
public class TradeWatchdog implements ActiveTradeWatcher, ActiveMtfTradeWatcher {

    private final TargetTradeWatcher targetTradeWatcher;
    private final MtfTradeWatcher mtfTradeWatcher;
    private final List<TickObserver> tickObservers;

    // --- continuous trades: fire once on reaching target ------------------

    @Override
    public void watch(ActiveTrade trade) {
        targetTradeWatcher.watch(trade);
    }

    @Override
    public void unwatch(ActiveTrade trade) {
        targetTradeWatcher.unwatch(trade);
    }

    public void clearTrigger(ActiveTrade trade) {
        targetTradeWatcher.clearTrigger(trade);
    }

    // --- MTF positions: report every price change -------------------------

    public void watchMtfTrade(ActiveMtfTrade trade) {
        mtfTradeWatcher.watch(trade);
    }

    @Override
    public void unwatchMtfTrade(ActiveMtfTrade trade) {
        mtfTradeWatcher.unwatch(trade);
    }

    @Override
    public void clearMtfTrigger(ActiveMtfTrade trade) {
        mtfTradeWatcher.clearTrigger(trade);
    }

    // --- tick handling ----------------------------------------------------

    public void onTick(String token, double ltp) {
        if (ltp <= 0) {
            return;
        }
        for (TickObserver observer : tickObservers) {
            observer.onTick(token, ltp);
        }
    }

    // --- monitoring -------------------------------------------------------

    public int getWatchedTokenCount() {
        return targetTradeWatcher.getWatchedTokenCount();
    }

    public int getWatchedTradeCount() {
        return targetTradeWatcher.getWatchedTradeCount();
    }

    public int getMtfWatchedTokenCount() {
        return mtfTradeWatcher.getWatchedTokenCount();
    }

    public int getMtfWatchedTradeCount() {
        return mtfTradeWatcher.getWatchedTradeCount();
    }

    public int getInFlightTriggerCount() {
        return targetTradeWatcher.getInFlightTriggerCount();
    }

    public int getInFlightMtfTriggerCount() {
        return mtfTradeWatcher.getInFlightTriggerCount();
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
    public void purgeAtSquareOff() {
        if (!DateUtil.isSquareOffTimeReached()) {
            return;
        }
        for (TickObserver observer : tickObservers) {
            observer.purgeIfSessionOver();
        }
    }
}
