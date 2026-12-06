package com.app.shahbaztrades.components.trading;

/**
 * Publishes user-facing notifications for daily MTF trade execution events.
 */
public interface DailyTradeNotifier {

    void marketSellPlaced(long userId, int quantity, String symbol);

    void stopLossPlaced(long userId, int quantity, String symbol, double price);
}
