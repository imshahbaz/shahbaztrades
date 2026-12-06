package com.app.shahbaztrades.components.trading;

import com.app.shahbaztrades.util.PriceUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Computes the exit price a continuous trade must reach to clear taxes, flat brokerage with GST,
 * and the configured capital target.
 */
@Component
public class FeeAwareTargetPricePolicy implements ContinuousTargetPricePolicy {

    private static final BigDecimal DEFAULT_TAX_PER_SHARE = new BigDecimal("0.00035");
    private static final BigDecimal DEFAULT_FIXED_BROKERAGE_WITH_GST = new BigDecimal("47.2");
    private static final BigDecimal DEFAULT_TARGET_PERCENTAGE = new BigDecimal("0.001");
    private static final int PER_SHARE_SCALE = 6;

    @Override
    public double targetFor(BigDecimal capitalDeployed, BigDecimal entryPrice, int quantity) {
        var targetOnCapital = capitalDeployed.multiply(DEFAULT_TARGET_PERCENTAGE);
        var totalFixedBurden = targetOnCapital.add(DEFAULT_FIXED_BROKERAGE_WITH_GST);
        var taxPerShare = entryPrice.multiply(DEFAULT_TAX_PER_SHARE);
        var fixedBurdenPerShare = totalFixedBurden.divide(BigDecimal.valueOf(quantity), PER_SHARE_SCALE, RoundingMode.HALF_UP);
        var target = entryPrice.add(taxPerShare).add(fixedBurdenPerShare);
        return PriceUtil.fixToTick(target.doubleValue());
    }
}
