package com.app.shahbaztrades.components.trading;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FeeAwareTargetPricePolicyTest {

    @Test
    void targetFor_calculatesTickAlignedTargetCoveringFees() {
        ContinuousTargetPricePolicy policy = new FeeAwareTargetPricePolicy();
        double target = policy.targetFor(new BigDecimal("100000"), new BigDecimal("4721.088"), 93);
        assertEquals(4724.4, target, 1e-9);
    }
}
