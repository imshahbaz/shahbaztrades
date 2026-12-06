package com.app.shahbaztrades.components.trading;

import com.app.shahbaztrades.util.PriceUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Computes a tick-aligned exit price for daily MTF trades from a percentage markup over entry.
 */
@Component
public class PercentageDailyTargetPricePolicy implements DailyTargetPricePolicy {

    private static final int PER_SHARE_SCALE = 6;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal(100);

    @Override
    public double targetFor(BigDecimal targetPercentage, BigDecimal entryPrice) {
        var totalTargetPercentage = ONE_HUNDRED.add(targetPercentage);
        return PriceUtil.fixToTick(
                entryPrice.multiply(totalTargetPercentage.divide(ONE_HUNDRED, PER_SHARE_SCALE, RoundingMode.HALF_UP))
                        .doubleValue());
    }
}
