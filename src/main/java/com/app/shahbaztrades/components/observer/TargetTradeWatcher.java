package com.app.shahbaztrades.components.observer;

import com.app.shahbaztrades.model.dto.strategy.ActiveTrade;
import com.app.shahbaztrades.model.dto.strategy.TradeCompletionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Watches continuous {@link ActiveTrade} positions and fires once when price reaches target.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TargetTradeWatcher implements TickObserver {

    private final WatchRegistry<ActiveTrade> targetWatches =
            new WatchRegistry<>(ActiveTrade::getToken, ActiveTrade::getStrategyOrderId);
    private final ApplicationEventPublisher applicationEventPublisher;

    public void watch(ActiveTrade trade) {
        if (!targetWatches.watch(trade)) {
            return;
        }
        log.info("Watchdog: Added {} for user {}. Target: {}",
                trade.getSymbol(), trade.getUserId(), trade.getTargetPrice());
    }

    public void unwatch(ActiveTrade trade) {
        targetWatches.unwatch(trade);
    }

    public void clearTrigger(ActiveTrade trade) {
        targetWatches.release(trade);
    }

    @Override
    public void onTick(String token, double ltp) {
        for (ActiveTrade trade : targetWatches.watching(token)) {
            if (ltp >= trade.getTargetPrice() && targetWatches.claim(trade)) {
                applicationEventPublisher.publishEvent(new TradeCompletionEvent(trade.getUserId(), trade));
            }
        }
    }

    @Override
    public void purgeIfSessionOver() {
        if (targetWatches.purge()) {
            log.info("Market session over. Purging watchdog cache.");
        }
    }

    public int getWatchedTokenCount() {
        return targetWatches.watchedTokenCount();
    }

    public int getWatchedTradeCount() {
        return targetWatches.watchedTradeCount();
    }

    public int getInFlightTriggerCount() {
        return targetWatches.inFlightCount();
    }
}
