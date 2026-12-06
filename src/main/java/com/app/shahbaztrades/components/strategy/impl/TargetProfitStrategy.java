package com.app.shahbaztrades.components.strategy.impl;

import com.app.shahbaztrades.components.orderrouting.OrderRouterFactory;
import com.app.shahbaztrades.components.strategy.AbstractDailyTradingStrategy;
import com.app.shahbaztrades.components.trading.DailyTargetPricePolicy;
import com.app.shahbaztrades.components.trading.TradeNotifier;
import com.app.shahbaztrades.model.dto.order.TradeOrderRequest;
import com.app.shahbaztrades.model.entity.Order;
import com.app.shahbaztrades.model.enums.OrderStatus;
import com.app.shahbaztrades.repo.OrderProgressRepository;
import com.app.shahbaztrades.service.MarketFeed;
import com.zerodhatech.kiteconnect.utils.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TargetProfitStrategy extends AbstractDailyTradingStrategy {

    private static final String NAME = "TARGET PROFIT";
    private final DailyTargetPricePolicy targetPricePolicy;

    public TargetProfitStrategy(OrderProgressRepository orderProgressRepository, TradeNotifier tradeNotifier,
                                OrderRouterFactory orderRouterFactory, MarketFeed marketFeed,
                                DailyTargetPricePolicy targetPricePolicy) {
        super(orderProgressRepository, tradeNotifier, orderRouterFactory, marketFeed);
        this.targetPricePolicy = targetPricePolicy;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public void startTrading(Order order) {
        if (!order.hasEntryPrice()) {
            log.info("Order {} doesn't have entry price for user {} symbol {}", order.getId(), order.getUserId(), order.getSymbol());
            return;
        }

        try {
            var targetPrice = targetPricePolicy.targetFor(order.getTargetPercentage(), order.getEntry().getAveragePrice());
            var orderRouter = orderRouterFactory.getRouter(order.getBroker());
            var req = TradeOrderRequest.builder().symbol(order.getSymbol()).quantity(order.getQuantity()).price(targetPrice)
                    .transactionType(Constants.TRANSACTION_TYPE_SELL).orderType(Constants.ORDER_TYPE_LIMIT).build();
            var exitResp = orderRouter.placeMTFOrder(order.getUserId(), req);
            order.setExit(Order.ExecutionRecord.builder().brokerOrderId(exitResp.getOrderId()).orderStatus(exitResp.getStatus()).build());
            order.setOrderStatus(OrderStatus.COMPLETED);
            orderProgressRepository.saveProgress(order);
            tradeNotifier.limitSellPlaced(order.getUserId(), order.getQuantity(), order.getSymbol(), targetPrice);
        } catch (Exception e) {
            log.error("Error placing exit order for {}", order.getId());
        }
    }

}
