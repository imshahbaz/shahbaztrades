package com.app.shahbaztrades.components.orderrouting;

import com.app.shahbaztrades.model.enums.BrokerType;

/**
 * Resolves the {@link OrderRoutingStrategy} for a given broker.
 */
public interface OrderRouterProvider {

    OrderRoutingStrategy getRouter(BrokerType brokerType);
}
