package com.app.shahbaztrades.components.trading;

/**
 * Decides trailing stop-loss actions and protective stop prices for daily MTF positions.
 */
public interface TrailingStopDecisionPolicy {

    TrailingStopPolicy.StopLossAction trailingAction(double ltp, double buyPrice,
                                                     boolean hasNoExitOrder, boolean marketClosing);

    double stopLossPrice(double buyPrice);
}
