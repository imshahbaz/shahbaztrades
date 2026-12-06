package com.app.shahbaztrades.components.strategy;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class StrategyRegistry {

    private final Map<String, ContinuousTradingStrategy> availableStrategies;
    private final StrategyWatchlistStore watchlistStore;

    public StrategyRegistry(List<ContinuousTradingStrategy> strategies, StrategyWatchlistStore watchlistStore) {
        this.availableStrategies = strategies.stream()
                .collect(Collectors.toMap(
                        ContinuousTradingStrategy::getName,
                        Function.identity()
                ));
        this.watchlistStore = watchlistStore;
    }

    public void assignTokenToStrategy(String strategyName, String token, String symbol) {
        if (!availableStrategies.containsKey(strategyName)) {
            throw new IllegalArgumentException("Strategy not found: " + strategyName);
        }
        watchlistStore.assignToken(strategyName, token, symbol);
    }

    public List<String> getTokensForStrategy(String strategyName) {
        return watchlistStore.getTokensForStrategy(strategyName);
    }

    public List<String> getAllActiveTokens() {
        return watchlistStore.getAllActiveTokens();
    }

    public Map<String, String> getTokenSymbolMap() {
        return watchlistStore.getTokenSymbolMap();
    }

    public ContinuousTradingStrategy getStrategyInstance(String strategyName) {
        return availableStrategies.get(strategyName);
    }

    /**
     * Screener key to the strategies fed by it, in a stable order. Drives warmup, so a new strategy
     * bean joins the rotation without the warmup code knowing it exists.
     */
    public Map<String, List<String>> strategyNamesByWatchlistKey() {
        return availableStrategies.values().stream()
                .collect(Collectors.groupingBy(
                        ContinuousTradingStrategy::watchlistKey,
                        TreeMap::new,
                        Collectors.mapping(ContinuousTradingStrategy::getName, Collectors.toList())
                ));
    }

    public void clearRegistry() {
        watchlistStore.clear();
    }

}