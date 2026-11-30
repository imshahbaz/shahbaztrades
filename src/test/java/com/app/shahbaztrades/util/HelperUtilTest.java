package com.app.shahbaztrades.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HelperUtilTest {

    @Test
    void fixToTick_snapsToPennyTickBelow250() {
        // tick = 0.01 for price < 250 (rounded up to next tick via CEILING)
        assertEquals(100.08, PriceUtil.fixToTick(100.071), 1e-9);
        assertEquals(100.06, PriceUtil.fixToTick(100.054), 1e-9);
    }

    @Test
    void fixToTick_snapsToFivePaisaTickBetween250And1000() {
        // tick = 0.05 for 250 <= price <= 1000 (rounded up to next tick via CEILING)
        assertEquals(500.10, PriceUtil.fixToTick(500.07), 1e-9);
        assertEquals(500.10, PriceUtil.fixToTick(500.08), 1e-9);
    }

    @Test
    void fixToTick_snapsToTenPaisaTickBetween1000And5000() {
        assertEquals(1500.20, PriceUtil.fixToTick(1500.13), 1e-9);
        assertEquals(1500.20, PriceUtil.fixToTick(1500.16), 1e-9);
    }

    @Test
    void fixToTick_snapsToRupeeTickAbove10000() {
        assertEquals(12346.0, PriceUtil.fixToTick(12345.4), 1e-9);
        assertEquals(12346.0, PriceUtil.fixToTick(12345.6), 1e-9);
    }


    @Test
    void generateRandomString_hasRequestedLength() {
        assertEquals(20, AuthUtil.generateRandomString(20).length());
    }
}
