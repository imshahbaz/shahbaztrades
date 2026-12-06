package com.app.shahbaztrades.components.trading;

/**
 * Publishes user-facing notifications for continuous trade lifecycle events.
 */
public interface ContinuousTradeNotifier {

    void buyExecuted(long userId, int quantity, String symbol, double price);

    void sellExecuted(long userId, int quantity, String symbol, double price);

    void orphanedPosition(long userId, int quantity, String symbol);
}
