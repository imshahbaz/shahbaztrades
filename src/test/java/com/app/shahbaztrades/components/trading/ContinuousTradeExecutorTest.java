package com.app.shahbaztrades.components.trading;

import com.app.shahbaztrades.components.observer.ActiveTradeWatcher;
import com.app.shahbaztrades.components.orderrouting.OrderRouterProvider;
import com.app.shahbaztrades.components.orderrouting.OrderRoutingStrategy;
import com.app.shahbaztrades.model.dto.order.TradeOrderRequest;
import com.app.shahbaztrades.model.dto.order.TradeOrderResponse;
import com.app.shahbaztrades.model.dto.strategy.ActiveTrade;
import com.app.shahbaztrades.model.dto.strategy.TradeCompletionEvent;
import com.app.shahbaztrades.model.entity.Margin;
import com.app.shahbaztrades.model.entity.StrategyOrder;
import com.app.shahbaztrades.model.enums.BrokerType;
import com.app.shahbaztrades.util.Constants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContinuousTradeExecutorTest {

    @Mock
    private OrderRouterProvider orderRouterProvider;
    @Mock
    private OrderRoutingStrategy orderRouter;
    @Mock
    private ActiveTradeWatcher activeTradeWatcher;
    @Mock
    private ContinuousTradeNotifier tradeNotifier;
    @Mock
    private ContinuousTargetPricePolicy targetPricePolicy;

    private ContinuousTradeExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new ContinuousTradeExecutor(
                orderRouterProvider, activeTradeWatcher, tradeNotifier, targetPricePolicy) {
            @Override
            protected void waitForEntryFill() {
                // Skip sleep in unit tests.
            }
        };
        when(orderRouterProvider.getRouter(BrokerType.ZERODHA)).thenReturn(orderRouter);
    }

    private StrategyOrder order() {
        return StrategyOrder.builder()
                .id("s1").userId(7L).broker(BrokerType.ZERODHA)
                .amount(new BigDecimal("10000"))
                .build();
    }

    private Margin margin() {
        return Margin.builder().symbol("TCS").token("11536").build();
    }

    @Test
    void openTrade_placesMarketBuyLimitSellWatchesAndNotifies() {
        when(orderRouter.placeMTFOrder(eq(7L), any(TradeOrderRequest.class)))
                .thenReturn(TradeOrderResponse.builder().orderId("E1").build())
                .thenReturn(TradeOrderResponse.builder().orderId("X1").build());
        when(orderRouter.getOrderDetails(7L, "E1"))
                .thenReturn(TradeOrderResponse.builder().averagePrice(new BigDecimal("500.00")).build());
        when(targetPricePolicy.targetFor(new BigDecimal("10000"), new BigDecimal("500.00"), 10))
                .thenReturn(506.0);

        boolean opened = executor.openTrade(order(), margin(), 10);

        assertTrue(opened);

        ArgumentCaptor<TradeOrderRequest> requests = ArgumentCaptor.forClass(TradeOrderRequest.class);
        verify(orderRouter, times(2)).placeMTFOrder(eq(7L), requests.capture());
        List<TradeOrderRequest> sent = requests.getAllValues();
        assertEquals(Constants.TRANSACTION_TYPE_BUY, sent.get(0).getTransactionType());
        assertEquals(Constants.ORDER_TYPE_MARKET, sent.get(0).getOrderType());
        assertEquals(Constants.TRANSACTION_TYPE_SELL, sent.get(1).getTransactionType());
        assertEquals(Constants.ORDER_TYPE_LIMIT, sent.get(1).getOrderType());
        assertEquals(506.0, sent.get(1).getPrice());

        ArgumentCaptor<ActiveTrade> watched = ArgumentCaptor.forClass(ActiveTrade.class);
        verify(activeTradeWatcher).watch(watched.capture());
        assertEquals("X1", watched.getValue().getExitOrderId());
        assertEquals(500.0, watched.getValue().getEntryPrice());
        assertEquals(506.0, watched.getValue().getTargetPrice());

        verify(tradeNotifier).buyExecuted(7L, 10, "TCS", 500.0);
    }

    @Test
    void openTrade_returnsFalseWithoutOrphanNotificationWhenEntryFails() {
        when(orderRouter.placeMTFOrder(eq(7L), any(TradeOrderRequest.class)))
                .thenThrow(new IllegalStateException("broker down"));

        boolean opened = executor.openTrade(order(), margin(), 10);

        assertFalse(opened);
        verify(activeTradeWatcher, never()).watch(any());
        verify(tradeNotifier, never()).orphanedPosition(anyLong(), anyInt(), anyString());
    }

    @Test
    void openTrade_notifiesOrphanedPositionAndReturnsTrueWhenExitPlacementFails() {
        when(orderRouter.placeMTFOrder(eq(7L), any(TradeOrderRequest.class)))
                .thenReturn(TradeOrderResponse.builder().orderId("E1").build())
                .thenThrow(new IllegalStateException("exit rejected"));
        when(orderRouter.getOrderDetails(7L, "E1"))
                .thenReturn(TradeOrderResponse.builder().averagePrice(new BigDecimal("500.00")).build());
        when(targetPricePolicy.targetFor(any(), any(), eq(10))).thenReturn(506.0);

        boolean opened = executor.openTrade(order(), margin(), 10);

        assertTrue(opened);
        verify(activeTradeWatcher, never()).watch(any());
        verify(tradeNotifier).orphanedPosition(7L, 10, "TCS");
    }

    @Test
    void closeIfFilled_unwatchesAndNotifiesWhenPendingQuantityIsZero() {
        var trade = ActiveTrade.builder()
                .strategyOrderId("s1").userId(7L).symbol("TCS").token("11536")
                .quantity(10).targetPrice(506.0).exitOrderId("X1").broker(BrokerType.ZERODHA)
                .build();
        when(orderRouter.getOrderDetails(7L, "X1"))
                .thenReturn(TradeOrderResponse.builder().pendingQuantity(0).build());

        assertTrue(executor.closeIfFilled(new TradeCompletionEvent(7L, trade)));

        verify(activeTradeWatcher).unwatch(trade);
        verify(tradeNotifier).sellExecuted(7L, 10, "TCS", 506.0);
    }

    @Test
    void closeIfFilled_returnsFalseAndKeepsWatchingWhenExitIsPartiallyFilled() {
        var trade = ActiveTrade.builder()
                .strategyOrderId("s1").userId(7L).symbol("TCS").token("11536")
                .quantity(10).targetPrice(506.0).exitOrderId("X1").broker(BrokerType.ZERODHA)
                .build();
        when(orderRouter.getOrderDetails(7L, "X1"))
                .thenReturn(TradeOrderResponse.builder().pendingQuantity(4).build());

        assertFalse(executor.closeIfFilled(new TradeCompletionEvent(7L, trade)));

        verify(activeTradeWatcher, never()).unwatch(any());
        verify(tradeNotifier, never()).sellExecuted(anyLong(), anyInt(), anyString(), anyDouble());
    }
}
