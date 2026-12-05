package com.app.shahbaztrades.components.helper;

import com.app.shahbaztrades.model.dto.fcm.NotificationRequest;
import com.app.shahbaztrades.service.FcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final FcmService fcmService;

    @EventListener
    @Async("taskExecutor")
    public void handleNotificationRequest(NotificationRequest request) {
        fcmService.sendNotification(request.userId(), request.title(), request.body(), request.data());
    }
}
