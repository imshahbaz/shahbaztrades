package com.app.shahbaztrades.components.trading;

import com.app.shahbaztrades.components.observer.ActiveTradeWatcher;
import com.app.shahbaztrades.components.orderrouting.OrderRouterProvider;
import com.app.shahbaztrades.components.orderrouting.OrderRoutingStrategy;
import com.app.shahbaztrades.model.dto.order.TradeOrderRequest;
import com.app.shahbaztrades.model.dto.strategy.ActiveTrade;
import com.app.shahbaztrades.model.dto.strategy.TradeCompletionEvent;
import com.app.shahbaztrades.model.entity.Margin;
import com.app.shahbaztrades.model.entity.StrategyOrder;
import com.app.shahbaztrades.util.Constants;
import com.app.shahbaztrades.util.ThreadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Places and settles a single continuous trade: market entry, target exit, and handing the position
 * to the watchdog.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContinuousTradeExecutor {

    /**
     * Gives the broker time to report a fill price before the exit is sized against it.
     */
    private static final long ENTRY_FILL_WAIT_MS = 1000;

    private final OrderRouterProvider orderRouterProvider;
    private final ActiveTradeWatcher activeTradeWatcher;
    private final ContinuousTradeNotifier tradeNotifier;
    private final ContinuousTargetPricePolicy targetPricePolicy;

    /**
     * Buys at market, then places the limit exit and starts watching the position.
     *
     * @return true if the entry order reached the broker. A true return with a logged orphan means
     * the position is open but unprotected, so the caller must not release its in-flight guard.
     */
    public boolean openTrade(StrategyOrder order, Margin targetStock, int qty) {
        long userId = order.getUserId();
        String symbol = targetStock.getSymbol();
        log.info("Initiating trade for User: {} | Symbol: {} | Qty: {}", userId, symbol, qty);

        boolean entryPlaced = false;
        try {
            var orderRouter = orderRouterProvider.getRouter(order.getBroker());

            String entryOrderId = placeMarketEntryOrder(orderRouter, userId, symbol, qty);
            entryPlaced = true;

            BigDecimal entryAveragePrice = awaitEntryFillPrice(orderRouter, userId, entryOrderId);
            double entryPrice = entryAveragePrice.doubleValue();
            double targetPrice = targetPricePolicy.targetFor(order.getAmount(), entryAveragePrice, qty);

            log.info("Entry Executed at: {} | Target Set at: {}", entryPrice, targetPrice);

            String exitOrderId = placeLimitExitOrder(orderRouter, userId, symbol, qty, targetPrice);

            activeTradeWatcher.watch(buildActiveTrade(order, targetStock, qty, entryPrice, targetPrice, exitOrderId));
            tradeNotifier.buyExecuted(userId, qty, symbol, entryPrice);
            return true;

        } catch (Exception e) {
            handleOpenTradeFailure(userId, symbol, qty, entryPlaced, e);
            return entryPlaced;
        }
    }

    /**
     * Checks whether the target exit actually filled, and if so stops watching the position.
     *
     * @return true once the exit is fully filled, so the caller can release the order.
     */
    public boolean closeIfFilled(TradeCompletionEvent event) {
        var trade = event.trade();
        var orderRouter = orderRouterProvider.getRouter(trade.getBroker());
        var details = orderRouter.getOrderDetails(event.userId(), trade.getExitOrderId());
        if (details.getPendingQuantity() != 0) {
            return false;
        }

        log.info("Exit order filled for {}", trade.getSymbol());
        activeTradeWatcher.unwatch(trade);
        tradeNotifier.sellExecuted(event.userId(), trade.getQuantity(), trade.getSymbol(), trade.getTargetPrice());
        return true;
    }

    private String placeMarketEntryOrder(OrderRoutingStrategy orderRouter, long userId, String symbol, int qty) {
        var entryReq = TradeOrderRequest.builder()
                .symbol(symbol)
                .quantity(qty)
                .transactionType(Constants.TRANSACTION_TYPE_BUY)
                .orderType(Constants.ORDER_TYPE_MARKET)
                .build();
        return orderRouter.placeMTFOrder(userId, entryReq).getOrderId();
    }

    private BigDecimal awaitEntryFillPrice(OrderRoutingStrategy orderRouter, long userId, String entryOrderId) {
        waitForEntryFill();
        return orderRouter.getOrderDetails(userId, entryOrderId).getAveragePrice();
    }

    protected void waitForEntryFill() {
        ThreadUtil.pollWait(ENTRY_FILL_WAIT_MS);
    }

    private String placeLimitExitOrder(OrderRoutingStrategy orderRouter, long userId, String symbol,
                                       int qty, double targetPrice) {
        var exitReq = TradeOrderRequest.builder()
                .symbol(symbol)
                .quantity(qty)
                .price(targetPrice)
                .transactionType(Constants.TRANSACTION_TYPE_SELL)
                .orderType(Constants.ORDER_TYPE_LIMIT)
                .build();
        return orderRouter.placeMTFOrder(userId, exitReq).getOrderId();
    }

    private ActiveTrade buildActiveTrade(StrategyOrder order, Margin targetStock, int qty,
                                         double entryPrice, double targetPrice, String exitOrderId) {
        return ActiveTrade.builder()
                .userId(order.getUserId())
                .strategyOrderId(order.getId())
                .symbol(targetStock.getSymbol())
                .token(targetStock.getToken())
                .quantity(qty)
                .entryPrice(entryPrice)
                .targetPrice(targetPrice)
                .exitOrderId(exitOrderId)
                .broker(order.getBroker())
                .build();
    }

    private void handleOpenTradeFailure(long userId, String symbol, int qty, boolean entryPlaced, Exception e) {
        log.error("Error in punchSingleTrade for {}", symbol, e);
        if (entryPlaced) {
            log.error("ORPHANED POSITION: entry placed for user {} symbol {} qty {} but exit/monitoring setup failed",
                    userId, symbol, qty);
            tradeNotifier.orphanedPosition(userId, qty, symbol);
        }
    }
}
