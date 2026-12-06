package com.app.shahbaztrades.components.trading;

import java.math.BigDecimal;

/**
 * Computes the exit target price for a daily MTF trade.
 */
public interface DailyTargetPricePolicy {

    double targetFor(BigDecimal targetPercentage, BigDecimal entryPrice);
}
