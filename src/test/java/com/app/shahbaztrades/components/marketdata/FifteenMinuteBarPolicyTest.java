package com.app.shahbaztrades.components.marketdata;

import com.app.shahbaztrades.util.DateUtil;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FifteenMinuteBarPolicyTest {

    private final FifteenMinuteBarPolicy policy = new FifteenMinuteBarPolicy();

    private ZonedDateTime ist(int hour, int minute, int second) {
        return ZonedDateTime.of(2026, 12, 6, hour, minute, second, 0, DateUtil.IST_ZONE);
    }

    @Test
    void barEndTimeFor_dropsPreOpenTicksBefore914() {
        assertTrue(policy.barEndTimeFor(ist(9, 13, 59)).isEmpty());
        assertTrue(policy.barEndTimeFor(ist(9, 0, 0)).isEmpty());
    }

    @Test
    void barEndTimeFor_folds914GraceMinuteInto915OpeningBar() {
        Optional<java.time.Instant> result = policy.barEndTimeFor(ist(9, 14, 30));
        assertEquals(Optional.of(ist(9, 30, 0).toInstant()), result);
    }

    @Test
    void barEndTimeFor_bucketsInto15MinuteIntervals() {
        assertEquals(Optional.of(ist(9, 30, 0).toInstant()), policy.barEndTimeFor(ist(9, 15, 0)));
        assertEquals(Optional.of(ist(9, 30, 0).toInstant()), policy.barEndTimeFor(ist(9, 29, 59)));
        assertEquals(Optional.of(ist(10, 0, 0).toInstant()), policy.barEndTimeFor(ist(9, 45, 1)));
        assertEquals(Optional.of(ist(15, 30, 0).toInstant()), policy.barEndTimeFor(ist(15, 29, 0)));
    }
}
