package com.app.shahbaztrades.components.angelone;

import jakarta.websocket.CloseReason;
import lombok.extern.slf4j.Slf4j;
import org.glassfish.tyrus.client.ClientManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class SmartStreamReconnectPolicy extends ClientManager.ReconnectHandler {

    private final long maxDelaySeconds;
    private final AtomicBoolean intentionalDisconnect = new AtomicBoolean(false);
    private final AtomicInteger reconnectAttempts = new AtomicInteger(0);

    public SmartStreamReconnectPolicy(
            @Value("${angelone.ws.reconnect-max-delay-seconds:30}") long maxDelaySeconds
    ) {
        this.maxDelaySeconds = maxDelaySeconds;
    }

    public void markConnecting() {
        intentionalDisconnect.set(false);
        reconnectAttempts.set(0);
    }

    public void markIntentionalDisconnect() {
        intentionalDisconnect.set(true);
    }

    public int getAttempts() {
        return reconnectAttempts.get();
    }

    public void resetAttempts() {
        reconnectAttempts.set(0);
    }

    @Override
    public boolean onDisconnect(CloseReason closeReason) {
        if (intentionalDisconnect.get()) {
            log.info("Smart Stream closed intentionally; not reconnecting");
            return false;
        }
        int attempt = reconnectAttempts.incrementAndGet();
        log.warn("Smart Stream disconnected ({}). Scheduling reconnect attempt {}", closeReason, attempt);
        return true;
    }

    @Override
    public boolean onConnectFailure(Exception exception) {
        if (intentionalDisconnect.get()) return false;
        int attempt = reconnectAttempts.incrementAndGet();
        log.warn("Smart Stream reconnect attempt {} failed: {}", attempt, exception.getMessage());
        return true;
    }

    @Override
    public long getDelay() {
        int attempt = Math.max(1, reconnectAttempts.get());
        // 1s, 2s, 4s, 8s, 16s, then capped at maxDelaySeconds.
        long delay = 1L << Math.min(attempt - 1, 5);
        return Math.min(delay, maxDelaySeconds);
    }
}
