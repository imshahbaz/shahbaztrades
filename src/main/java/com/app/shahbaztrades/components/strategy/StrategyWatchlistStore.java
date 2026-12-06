package com.app.shahbaztrades.components.strategy;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Holds the mutable runtime mapping between continuous trading strategies, active instrument
 * tokens, and their trading symbols for the current session.
 */
@Component
public class StrategyWatchlistStore {

    private final Map<String, List<String>> strategyTokenMap = new ConcurrentHashMap<>();
    private final Map<String, String> tokenSymbolMap = new ConcurrentHashMap<>();

    public void assignToken(String strategyName, String token, String symbol) {
        var tokens = strategyTokenMap.computeIfAbsent(strategyName, _ -> new CopyOnWriteArrayList<>());
        if (!tokens.contains(token)) {
            tokens.add(token);
        }
        tokenSymbolMap.put(token, symbol);
    }

    public List<String> getTokensForStrategy(String strategyName) {
        return strategyTokenMap.getOrDefault(strategyName, List.of());
    }

    public List<String> getAllActiveTokens() {
        return strategyTokenMap.values().stream()
                .flatMap(List::stream)
                .distinct()
                .toList();
    }

    public Map<String, String> getTokenSymbolMap() {
        return Collections.unmodifiableMap(tokenSymbolMap);
    }

    public void clear() {
        strategyTokenMap.clear();
        tokenSymbolMap.clear();
    }
}
