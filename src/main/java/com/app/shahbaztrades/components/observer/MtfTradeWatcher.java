package com.app.shahbaztrades.components.observer;

import com.app.shahbaztrades.model.dto.order.ActiveMtfTrade;
import com.app.shahbaztrades.model.dto.order.MtfTickEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Watches {@link ActiveMtfTrade} positions and emits an event on every price change.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MtfTradeWatcher implements TickObserver {

    private final WatchRegistry<ActiveMtfTrade> mtfWatches =
            new WatchRegistry<>(trade -> trade.getOrder().getMargin().getToken(),
                    trade -> trade.getOrder().getId());
    private final ApplicationEventPublisher applicationEventPublisher;

    public void watch(ActiveMtfTrade trade) {
        if (!mtfWatches.watch(trade)) {
            return;
        }
        log.info("Watchdog: Added {} for user {} for Mtf Trade: {}",
                trade.getOrder().getMargin().getSymbol(), trade.getOrder().getUserId(), trade.getOrder().getId());
    }

    public void unwatch(ActiveMtfTrade trade) {
        mtfWatches.unwatch(trade);
    }

    public void clearTrigger(ActiveMtfTrade trade) {
        mtfWatches.release(trade);
    }

    @Override
    public void onTick(String token, double ltp) {
        for (ActiveMtfTrade trade : mtfWatches.watching(token)) {
            if (ltp == trade.getPrevLtp()) {
                continue;
            }

            if (ltp > trade.getPeakPrice()) {
                trade.setPeakPrice(ltp);
            }

            if (mtfWatches.claim(trade)) {
                trade.setPrevLtp(ltp);
                trade.setLtp(ltp);
                applicationEventPublisher.publishEvent(new MtfTickEvent(trade, ltp, trade.getPeakPrice()));
            }
        }
    }

    @Override
    public void purgeIfSessionOver() {
        if (mtfWatches.purge()) {
            log.info("Market session over. Purging mtf watchdog cache.");
        }
    }

    public int getWatchedTokenCount() {
        return mtfWatches.watchedTokenCount();
    }

    public int getWatchedTradeCount() {
        return mtfWatches.watchedTradeCount();
    }

    public int getInFlightTriggerCount() {
        return mtfWatches.inFlightCount();
    }
}
