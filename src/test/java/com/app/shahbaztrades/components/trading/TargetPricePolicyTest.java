package com.app.shahbaztrades.components.trading;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TargetPricePolicyTest {

    private final TargetPricePolicy policy = new TargetPricePolicy();

    @Test
    void targetForDailyTrading_calculatesExactTargetWhenAlreadyOnTick() {
        assertEquals(203.00, policy.targetForDailyTrading(new BigDecimal("1.5"), new BigDecimal("200")), 1e-9);
        assertEquals(1020.00, policy.targetForDailyTrading(new BigDecimal("2"), new BigDecimal("1000")), 1e-9);
        assertEquals(25250.0, policy.targetForDailyTrading(new BigDecimal("1"), new BigDecimal("25000")), 1e-9);
    }

    @Test
    void targetForDailyTrading_roundsUpToExchangeTickAcrossPriceBands() {
        // < 250 -> 0.01 tick (CEILING): 123.45 * 1.0019 = 123.684555 -> 123.69
        assertEquals(123.69, policy.targetForDailyTrading(new BigDecimal("0.19"), new BigDecimal("123.45")), 1e-9);

        // 250..1000 -> 0.05 tick (CEILING): 501 * 1.015 = 508.515 -> 508.55
        assertEquals(508.55, policy.targetForDailyTrading(new BigDecimal("1.5"), new BigDecimal("501")), 1e-9);

        // 1000..5000 -> 0.10 tick (CEILING): 3205.50 * 1.015 = 3253.5825 -> 3253.60
        assertEquals(3253.60, policy.targetForDailyTrading(new BigDecimal("1.5"), new BigDecimal("3205.50")), 1e-9);

        // 5000..10000 -> 0.50 tick (CEILING): 6000.10 * 1.02 = 6120.102 -> 6120.50
        assertEquals(6120.50, policy.targetForDailyTrading(new BigDecimal("2"), new BigDecimal("6000.10")), 1e-9);

        // 10000..20000 -> 1.00 tick (CEILING): 12000.20 * 1.01 = 12120.202 -> 12121.0
        assertEquals(12121.0, policy.targetForDailyTrading(new BigDecimal("1"), new BigDecimal("12000.20")), 1e-9);

        // > 20000 -> 5.00 tick (CEILING): 25001 * 1.01 = 25251.01 -> 25255.0
        assertEquals(25255.0, policy.targetForDailyTrading(new BigDecimal("1"), new BigDecimal("25001")), 1e-9);
    }

    @Test
    void targetForDailyTrading_usesTargetPriceBandWhenCrossingTickBandBoundary() {
        // Entry 900.01 is in the 0.05 tick band, but +20% target 1080.012 crosses > 1000 into the 0.10 tick band.
        assertEquals(1080.10, policy.targetForDailyTrading(new BigDecimal("20"), new BigDecimal("900.01")), 1e-9);
    }

    @Test
    void targetForDailyTrading_roundsMultiplierToSixDecimalPlacesBeforeMultiplying() {
        // (100 + 0.3333333) / 100 -> 1.003333 (scale 6, HALF_UP); 1000 * 1.003333 = 1003.333 -> 1003.40
        assertEquals(1003.40, policy.targetForDailyTrading(new BigDecimal("0.3333333"), new BigDecimal("1000")), 1e-9);
    }

    @Test
    void targetForDailyTrading_handlesZeroTargetPercentage() {
        assertEquals(500.00, policy.targetForDailyTrading(BigDecimal.ZERO, new BigDecimal("500")), 1e-9);
        assertEquals(500.05, policy.targetForDailyTrading(BigDecimal.ZERO, new BigDecimal("500.01")), 1e-9);
    }

    @Test
    void targetForDailyTrading_throwsOnNullInputs() {
        assertThrows(NullPointerException.class,
                () -> policy.targetForDailyTrading(null, new BigDecimal("100")));
        assertThrows(NullPointerException.class,
                () -> policy.targetForDailyTrading(new BigDecimal("1.5"), null));
    }
}
