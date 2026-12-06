package com.app.shahbaztrades.components.trading;

import java.math.BigDecimal;

/**
 * Computes the exit target price for a continuous trade.
 */
public interface ContinuousTargetPricePolicy {

    /**
     * @param capitalDeployed the order's capital, which the target percentage is taken against
     * @param entryPrice      fill price of the entry leg
     * @param quantity        shares bought, used to spread flat brokerage across the position
     * @return a tick-aligned sell price
     */
    double targetFor(BigDecimal capitalDeployed, BigDecimal entryPrice, int quantity);
}
