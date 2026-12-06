package com.app.shahbaztrades.components.observer;

import com.app.shahbaztrades.model.dto.order.ActiveMtfTrade;

/**
 * Controls monitoring lifecycle for active daily MTF positions.
 */
public interface ActiveMtfTradeWatcher {

    void unwatchMtfTrade(ActiveMtfTrade trade);

    void clearMtfTrigger(ActiveMtfTrade trade);
}
