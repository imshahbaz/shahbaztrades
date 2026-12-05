package com.app.shahbaztrades.components.helper;

import com.app.shahbaztrades.model.entity.Order;
import com.app.shahbaztrades.repo.OrderRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderPersistenceListener {

    private final OrderRepo orderRepo;

    @EventListener
    @Async("taskExecutor")
    public void handleOrder(Order order) {
        orderRepo.save(order);
    }
}
