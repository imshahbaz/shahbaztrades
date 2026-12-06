package com.app.shahbaztrades.components.marketdata;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Buckets IST ticks into 15-minute bars, ignoring pre-open ticks before 09:14
 * and folding the 09:14–09:15 pre-open auction minute into the 09:15 opening bar.
 */
@Component
public class FifteenMinuteBarPolicy implements BarBucketingPolicy {

    private static final LocalTime MARKET_OPEN = LocalTime.of(9, 15);
    private static final int PRE_OPEN_GRACE_MINUTE = 14;
    private static final int BAR_MINUTES = 15;

    @Override
    public Optional<Instant> barEndTimeFor(ZonedDateTime tickTimeIST) {
        ZonedDateTime adjusted = tickTimeIST;
        if (adjusted.getHour() == MARKET_OPEN.getHour() && adjusted.getMinute() < MARKET_OPEN.getMinute()) {
            if (adjusted.getMinute() >= PRE_OPEN_GRACE_MINUTE) {
                adjusted = adjusted.plusMinutes(1);
            } else {
                return Optional.empty();
            }
        }

        int startMinute = (adjusted.getMinute() / BAR_MINUTES) * BAR_MINUTES;
        Instant barEnd = adjusted.truncatedTo(ChronoUnit.HOURS)
                .withMinute(startMinute)
                .plusMinutes(BAR_MINUTES)
                .toInstant();
        return Optional.of(barEnd);
    }
}
