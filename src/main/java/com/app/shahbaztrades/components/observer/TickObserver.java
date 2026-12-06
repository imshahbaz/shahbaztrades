package com.app.shahbaztrades.components.observer;

/**
 * Reacts to incoming market ticks and purges state when the trading session ends.
 */
public interface TickObserver {

    void onTick(String token, double ltp);

    void purgeIfSessionOver();
}
