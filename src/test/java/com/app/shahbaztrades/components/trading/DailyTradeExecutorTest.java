package com.app.shahbaztrades.components.trading;

import com.app.shahbaztrades.components.observer.ActiveMtfTradeWatcher;
import com.app.shahbaztrades.components.orderrouting.OrderRouterProvider;
import com.app.shahbaztrades.components.orderrouting.OrderRoutingStrategy;
import com.app.shahbaztrades.model.dto.order.ActiveMtfTrade;
import com.app.shahbaztrades.model.dto.order.MtfTickEvent;
import com.app.shahbaztrades.model.dto.order.TradeOrderRequest;
import com.app.shahbaztrades.model.dto.order.TradeOrderResponse;
import com.app.shahbaztrades.model.entity.Margin;
import com.app.shahbaztrades.model.entity.Order;
import com.app.shahbaztrades.model.enums.BrokerType;
import com.app.shahbaztrades.model.enums.OrderStatus;
import com.app.shahbaztrades.util.Constants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DailyTradeExecutorTest {

    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private ActiveMtfTradeWatcher activeMtfTradeWatcher;
    @Mock
    private OrderRouterProvider orderRouterProvider;
    @Mock
    private OrderRoutingStrategy orderRouter;
    @Mock
    private TrailingStopDecisionPolicy trailingStopPolicy;
    @Mock
    private DailyTradeNotifier tradeNotifier;

    private boolean marketClosing;
    private DailyTradeExecutor executor;

    @BeforeEach
    void setUp() {
        marketClosing = false;
        executor = new DailyTradeExecutor(
                eventPublisher, activeMtfTradeWatcher, orderRouterProvider, trailingStopPolicy, tradeNotifier) {
            @Override
            protected boolean isMarketClosing() {
                return marketClosing;
            }
        };
        lenient().when(orderRouterProvider.getRouter(BrokerType.ZERODHA)).thenReturn(orderRouter);
    }

    private Order orderWithEntry(String exitOrderId) {
        var builder = Order.builder()
                .id("o1").userId(7L).symbol("TCS").quantity(10)
                .broker(BrokerType.ZERODHA)
                .margin(Margin.builder().symbol("TCS").token("11536").build())
                .entry(Order.ExecutionRecord.builder()
                        .brokerOrderId("E1").averagePrice(new BigDecimal("500.00")).build());
        if (exitOrderId != null) {
            builder.exit(Order.ExecutionRecord.builder().brokerOrderId(exitOrderId).build());
        }
        return builder.build();
    }

    private ActiveMtfTrade trade(Order order) {
        return ActiveMtfTrade.builder().order(order).build();
    }

    @Test
    void handleActiveMtfOrderEvent_unwatchesAndClearsTriggerWhenEntryPriceIsMissing() {
        var order = Order.builder().id("o1").userId(7L).symbol("TCS").build();
        var trade = trade(order);

        executor.handleActiveMtfOrderEvent(new MtfTickEvent(trade, 505.0, 505.0));

        verify(activeMtfTradeWatcher).unwatchMtfTrade(trade);
        verify(activeMtfTradeWatcher).clearMtfTrigger(trade);
        verifyNoInteractions(orderRouterProvider, trailingStopPolicy);
    }

    @Test
    void handleActiveMtfOrderEvent_placesStopLossAndKeepsWatching() {
        var order = orderWithEntry(null);
        var trade = trade(order);
        when(trailingStopPolicy.trailingAction(506.0, 500.0, true, false))
                .thenReturn(TrailingStopPolicy.StopLossAction.PLACE_STOP_LOSS);
        when(trailingStopPolicy.stopLossPrice(500.0)).thenReturn(502.0);
        when(orderRouter.placeMTFStopLossOrder(eq(7L), any(TradeOrderRequest.class)))
                .thenReturn(TradeOrderResponse.builder().orderId("SL1").build());

        executor.handleActiveMtfOrderEvent(new MtfTickEvent(trade, 506.0, 506.0));

        ArgumentCaptor<TradeOrderRequest> req = ArgumentCaptor.forClass(TradeOrderRequest.class);
        verify(orderRouter).placeMTFStopLossOrder(eq(7L), req.capture());
        assertEquals(502.0, req.getValue().getPrice());
        assertEquals(502.0, req.getValue().getTriggerPrice());
        assertEquals(OrderStatus.STOP_LOSS_ACTIVE, order.getOrderStatus());
        assertEquals("SL1", order.getExit().getBrokerOrderId());
        verify(eventPublisher).publishEvent(order);
        verify(tradeNotifier).stopLossPlaced(7L, 10, "TCS", 502.0);
        verify(activeMtfTradeWatcher, never()).unwatchMtfTrade(trade);
        verify(activeMtfTradeWatcher).clearMtfTrigger(trade);
    }

    @Test
    void handleActiveMtfOrderEvent_squaresOffWithMarketSellWhenNoExitExists() {
        marketClosing = true;
        var order = orderWithEntry(null);
        var trade = trade(order);
        when(trailingStopPolicy.trailingAction(503.0, 500.0, true, true))
                .thenReturn(TrailingStopPolicy.StopLossAction.SQUARE_OFF);

        executor.handleActiveMtfOrderEvent(new MtfTickEvent(trade, 503.0, 503.0));

        ArgumentCaptor<TradeOrderRequest> req = ArgumentCaptor.forClass(TradeOrderRequest.class);
        verify(orderRouter).placeMTFOrder(eq(7L), req.capture());
        assertEquals(Constants.TRANSACTION_TYPE_SELL, req.getValue().getTransactionType());
        assertEquals(Constants.ORDER_TYPE_MARKET, req.getValue().getOrderType());
        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        verify(eventPublisher).publishEvent(order);
        verify(tradeNotifier).marketSellPlaced(7L, 10, "TCS");
        verify(activeMtfTradeWatcher).unwatchMtfTrade(trade);
        verify(activeMtfTradeWatcher).clearMtfTrigger(trade);
    }

    @Test
    void handleActiveMtfOrderEvent_convertsPendingStopLossToMarketOnSquareOff() {
        marketClosing = true;
        var order = orderWithEntry("SL1");
        var trade = trade(order);
        when(trailingStopPolicy.trailingAction(503.0, 500.0, false, true))
                .thenReturn(TrailingStopPolicy.StopLossAction.SQUARE_OFF);
        when(orderRouter.getOrderDetails(7L, "SL1"))
                .thenReturn(TradeOrderResponse.builder().status("TRIGGER PENDING").pendingQuantity(6).build());

        executor.handleActiveMtfOrderEvent(new MtfTickEvent(trade, 503.0, 503.0));

        ArgumentCaptor<TradeOrderRequest> req = ArgumentCaptor.forClass(TradeOrderRequest.class);
        verify(orderRouter).convertSLToMarket(eq(7L), req.capture());
        assertEquals("SL1", req.getValue().getOrderId());
        assertEquals(6, req.getValue().getQuantity());
        assertEquals(Constants.TRANSACTION_TYPE_SELL, req.getValue().getTransactionType());
        assertEquals(Constants.ORDER_TYPE_MARKET, req.getValue().getOrderType());
        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        verify(eventPublisher).publishEvent(order);
        verify(tradeNotifier).marketSellPlaced(7L, 6, "TCS");
        verify(activeMtfTradeWatcher).unwatchMtfTrade(trade);
        verify(activeMtfTradeWatcher).clearMtfTrigger(trade);
    }

    @Test
    void handleActiveMtfOrderEvent_unwatchesWithoutConvertingWhenExitIsAlreadyTerminal() {
        marketClosing = true;
        var order = orderWithEntry("SL1");
        var trade = trade(order);
        when(trailingStopPolicy.trailingAction(503.0, 500.0, false, true))
                .thenReturn(TrailingStopPolicy.StopLossAction.SQUARE_OFF);
        when(orderRouter.getOrderDetails(7L, "SL1"))
                .thenReturn(TradeOrderResponse.builder().status(Constants.ORDER_STATUS_EXECUTED).pendingQuantity(0).build());

        executor.handleActiveMtfOrderEvent(new MtfTickEvent(trade, 503.0, 503.0));

        verify(orderRouter, never()).convertSLToMarket(anyLong(), any());
        verify(tradeNotifier, never()).marketSellPlaced(anyLong(), anyInt(), anyString());
        verify(activeMtfTradeWatcher).unwatchMtfTrade(trade);
        verify(activeMtfTradeWatcher).clearMtfTrigger(trade);
    }

    @Test
    void handleActiveMtfOrderEvent_keepsWatchingForRetryWhenSquareOffFails() {
        marketClosing = true;
        var order = orderWithEntry(null);
        var trade = trade(order);
        when(trailingStopPolicy.trailingAction(503.0, 500.0, true, true))
                .thenReturn(TrailingStopPolicy.StopLossAction.SQUARE_OFF);
        when(orderRouter.placeMTFOrder(eq(7L), any(TradeOrderRequest.class)))
                .thenThrow(new IllegalStateException("broker timeout"));

        executor.handleActiveMtfOrderEvent(new MtfTickEvent(trade, 503.0, 503.0));

        verify(activeMtfTradeWatcher, never()).unwatchMtfTrade(trade);
        verify(activeMtfTradeWatcher).clearMtfTrigger(trade);
    }
}
