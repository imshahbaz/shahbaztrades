package com.app.shahbaztrades.service.impl;

import com.app.shahbaztrades.components.trading.BrokerMarginPolicyFactory;
import com.app.shahbaztrades.model.entity.Holdings;
import com.app.shahbaztrades.repo.redis.HoldingsDataRedisRepo;
import com.app.shahbaztrades.service.MarginService;
import com.app.shahbaztrades.service.MarketDataQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PortfolioValuationServiceImplTest {

    @Mock
    private MongoTemplate mongoTemplate;
    @Mock
    private MarginService marginService;
    @Mock
    private MarketDataQuery marketDataQuery;
    @Mock
    private BrokerMarginPolicyFactory brokerMarginPolicyFactory;
    @Mock
    private HoldingsDataRedisRepo<Holdings> holdingsDataRedisRepo;

    private PortfolioValuationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PortfolioValuationServiceImpl(mongoTemplate, marginService, marketDataQuery,
                brokerMarginPolicyFactory, holdingsDataRedisRepo);
    }

    @Test
    void updatePortfolio_isANoOpWhenNobodyHoldsZerodhaPositions() {
        when(mongoTemplate.find(any(Query.class), eq(Holdings.class))).thenReturn(List.of());

        service.updatePortfolio();

        verify(mongoTemplate, never()).bulkOps(any(), eq(Holdings.class));
    }
}
