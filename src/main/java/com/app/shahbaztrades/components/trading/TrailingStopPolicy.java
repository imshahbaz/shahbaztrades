package com.app.shahbaztrades.components.trading;

import com.app.shahbaztrades.util.PriceUtil;
import org.springframework.stereotype.Component;

@Component
public class TrailingStopPolicy implements TrailingStopDecisionPolicy {

    private static final double PROFIT_ACTIVATION_MULTIPLIER = 1.004;
    private static final double STOP_LOSS_TRIGGER_MULTIPLIER = 1.01;

    @Override
    public StopLossAction trailingAction(double ltp, double buyPrice,
                                         boolean hasNoExitOrder, boolean marketClosing) {
        boolean reachedProfitThreshold = ltp > buyPrice * PROFIT_ACTIVATION_MULTIPLIER;

        if (reachedProfitThreshold && marketClosing) {
            return StopLossAction.SQUARE_OFF;
        }

        if (hasNoExitOrder && ltp >= buyPrice * STOP_LOSS_TRIGGER_MULTIPLIER) {
            return StopLossAction.PLACE_STOP_LOSS;
        }

        return StopLossAction.NONE;
    }

    @Override
    public double stopLossPrice(double buyPrice) {
        return PriceUtil.fixToTick(buyPrice * PROFIT_ACTIVATION_MULTIPLIER);
    }

    public enum StopLossAction {NONE, SQUARE_OFF, PLACE_STOP_LOSS}
}
