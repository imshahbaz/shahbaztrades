package com.app.shahbaztrades.components.marketdata;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * Maps an incoming tick timestamp to the closing instant of its target bar,
 * or empty when the tick falls outside the tradable bar window.
 */
public interface BarBucketingPolicy {

    Optional<Instant> barEndTimeFor(ZonedDateTime tickTimeIST);
}
