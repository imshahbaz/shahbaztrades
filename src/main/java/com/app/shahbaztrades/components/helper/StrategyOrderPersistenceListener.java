package com.app.shahbaztrades.components.helper;

import com.app.shahbaztrades.model.entity.StrategyOrder;
import com.app.shahbaztrades.repo.StrategyOrderRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StrategyOrderPersistenceListener {

    private final StrategyOrderRepo strategyOrderRepo;

    @EventListener
    @Async("taskExecutor")
    public void handleStrategyOrder(StrategyOrder order) {
        strategyOrderRepo.save(order);
    }
}
