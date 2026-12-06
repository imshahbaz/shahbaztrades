package com.app.shahbaztrades.components.observer;

import com.app.shahbaztrades.model.dto.strategy.ActiveTrade;

/**
 * Registers and removes continuous {@link ActiveTrade} positions for live target monitoring.
 */
public interface ActiveTradeWatcher {

    void watch(ActiveTrade trade);

    void unwatch(ActiveTrade trade);
}
