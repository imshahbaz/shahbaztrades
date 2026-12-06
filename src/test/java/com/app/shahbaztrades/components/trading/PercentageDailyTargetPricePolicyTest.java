package com.app.shahbaztrades.components.trading;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PercentageDailyTargetPricePolicyTest {

    private final DailyTargetPricePolicy policy = new PercentageDailyTargetPricePolicy();

    @Test
    void targetFor_calculatesExactTargetWhenAlreadyOnTick() {
        assertEquals(203.00, policy.targetFor(new BigDecimal("1.5"), new BigDecimal("200")), 1e-9);
        assertEquals(1020.00, policy.targetFor(new BigDecimal("2"), new BigDecimal("1000")), 1e-9);
        assertEquals(25250.0, policy.targetFor(new BigDecimal("1"), new BigDecimal("25000")), 1e-9);
    }

    @Test
    void targetFor_roundsUpToExchangeTickAcrossPriceBands() {
        assertEquals(123.69, policy.targetFor(new BigDecimal("0.19"), new BigDecimal("123.45")), 1e-9);
        assertEquals(508.55, policy.targetFor(new BigDecimal("1.5"), new BigDecimal("501")), 1e-9);
        assertEquals(3253.60, policy.targetFor(new BigDecimal("1.5"), new BigDecimal("3205.50")), 1e-9);
        assertEquals(6120.50, policy.targetFor(new BigDecimal("2"), new BigDecimal("6000.10")), 1e-9);
        assertEquals(12121.0, policy.targetFor(new BigDecimal("1"), new BigDecimal("12000.20")), 1e-9);
        assertEquals(25255.0, policy.targetFor(new BigDecimal("1"), new BigDecimal("25001")), 1e-9);
    }

    @Test
    void targetFor_usesTargetPriceBandWhenCrossingTickBandBoundary() {
        assertEquals(1080.10, policy.targetFor(new BigDecimal("20"), new BigDecimal("900.01")), 1e-9);
    }

    @Test
    void targetFor_roundsMultiplierToSixDecimalPlacesBeforeMultiplying() {
        assertEquals(1003.40, policy.targetFor(new BigDecimal("0.3333333"), new BigDecimal("1000")), 1e-9);
    }

    @Test
    void targetFor_handlesZeroTargetPercentage() {
        assertEquals(500.00, policy.targetFor(BigDecimal.ZERO, new BigDecimal("500")), 1e-9);
        assertEquals(500.05, policy.targetFor(BigDecimal.ZERO, new BigDecimal("500.01")), 1e-9);
    }

    @Test
    void targetFor_throwsOnNullInputs() {
        assertThrows(NullPointerException.class,
                () -> policy.targetFor(null, new BigDecimal("100")));
        assertThrows(NullPointerException.class,
                () -> policy.targetFor(new BigDecimal("1.5"), null));
    }
}
