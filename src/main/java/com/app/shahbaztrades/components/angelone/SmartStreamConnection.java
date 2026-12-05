package com.app.shahbaztrades.components.angelone;

import com.app.shahbaztrades.exceptions.BadRequestException;
import com.app.shahbaztrades.service.BrokerSession;
import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.annotation.PreDestroy;
import jakarta.websocket.*;
import lombok.extern.slf4j.Slf4j;
import org.glassfish.tyrus.client.ClientManager;
import org.glassfish.tyrus.client.ClientProperties;
import org.glassfish.tyrus.container.jdk.client.JdkClientContainer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Owns the AngelOne Smart Stream websocket lifecycle and heartbeat. Knows nothing about what
 * ticks mean — decoded frames go to the {@link Listener}.
 */
@Slf4j
@Component
public class SmartStreamConnection {

    private static final String PING = "ping";
    private static final String PONG = "pong";

    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final ReentrantLock wsLock = new ReentrantLock();
    private final JsonMapper jsonMapper;
    private final BrokerSession brokerSession;
    private final SmartStreamReconnectPolicy reconnectPolicy;
    private final SmartStreamAuthConfigurator authConfigurator;
    private final String wsUrl;
    private final int heartbeatIntervalSeconds;

    private volatile Session session;
    private volatile ScheduledFuture<?> heartbeatTask;
    private volatile Listener listener;

    public SmartStreamConnection(
            JsonMapper jsonMapper,
            BrokerSession brokerSession,
            SmartStreamReconnectPolicy reconnectPolicy,
            SmartStreamAuthConfigurator authConfigurator,
            @Value("${angelone.ws.url:wss://smartapisocket.angelone.in/smart-stream}") String wsUrl,
            @Value("${angelone.ws.heartbeat-interval-seconds:20}") int heartbeatIntervalSeconds
    ) {
        this.jsonMapper = jsonMapper;
        this.brokerSession = brokerSession;
        this.reconnectPolicy = reconnectPolicy;
        this.authConfigurator = authConfigurator;
        this.wsUrl = wsUrl;
        this.heartbeatIntervalSeconds = heartbeatIntervalSeconds;
    }

    public boolean isConnected() {
        return connected.get();
    }

    public int getReconnectAttempts() {
        return reconnectPolicy.getAttempts();
    }

    /**
     * No-op if already connected or the broker session has no JWT yet.
     */
    public void connect(Listener tickListener) {
        if (connected.get() || brokerSession.jwtToken() == null) return;

        this.listener = tickListener;
        reconnectPolicy.markConnecting();

        ClientManager client = ClientManager.createClient(JdkClientContainer.class.getName());
        client.getProperties().put(ClientProperties.RECONNECT_HANDLER, reconnectPolicy);

        ClientEndpointConfig config = ClientEndpointConfig.Builder.create()
                .configurator(authConfigurator)
                .build();

        try {
            client.connectToServer(new SmartStreamEndpoint(), config, URI.create(wsUrl));
        } catch (Exception e) {
            log.error("WebSocket Connection Error", e);
        }
    }

    public void send(Object payload) {
        Session local = session;
        if (local == null || !local.isOpen()) {
            throw new BadRequestException("Websocket is closed");
        }
        wsLock.lock();
        try {
            String json = jsonMapper.writeValueAsString(payload);
            log.info("Sending Subscription Request: {}", json);
            local.getBasicRemote().sendText(json);
        } catch (IOException e) {
            log.error("WebSocket Write Error", e);
        } finally {
            wsLock.unlock();
        }
    }

    public void disconnect() {
        reconnectPolicy.markIntentionalDisconnect();
        connected.set(false);

        wsLock.lock();
        try {
            if (heartbeatTask != null) {
                heartbeatTask.cancel(false);
                heartbeatTask = null;
            }

            Session local = session;
            if (local != null && local.isOpen()) {
                try {
                    local.close(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "client disconnect"));
                    log.info("AngelOne WebSocket connection closed gracefully");
                } catch (IOException e) {
                    log.error("Error while closing WebSocket session", e);
                } finally {
                    session = null;
                }
            }
        } finally {
            wsLock.unlock();
        }
    }

    @PreDestroy
    public void tearDown() {
        disconnect();
        scheduler.shutdownNow();
    }

    private void startHeartbeat() {
        if (heartbeatTask != null) {
            heartbeatTask.cancel(false);
        }
        heartbeatTask = scheduler.scheduleAtFixedRate(
                this::sendHeartbeat, heartbeatIntervalSeconds, heartbeatIntervalSeconds, TimeUnit.SECONDS);
    }

    private void sendHeartbeat() {
        Session local = session;
        if (connected.get() && local != null && local.isOpen()) {
            wsLock.lock();
            try {
                local.getBasicRemote().sendText(PING);
            } catch (IOException e) {
                log.error("Heartbeat failed", e);
            } finally {
                wsLock.unlock();
            }
        }
    }

    private void dispatch(ByteBuffer frame) {
        Listener local = listener;
        if (local == null) return;
        SmartStreamTickDecoder.decode(frame).ifPresent(local::onTick);
    }

    /**
     * Callbacks into whatever is consuming the stream.
     */
    public interface Listener {

        void onTick(SmartStreamTickDecoder.Tick tick);

        /**
         * Fired after a reconnect only, so subscriptions lost with the old session can be replayed.
         */
        void onReconnected();
    }

    private class SmartStreamEndpoint extends Endpoint {
        @Override
        public void onOpen(Session sess, EndpointConfig config) {
            session = sess;
            connected.set(true);

            sess.addMessageHandler(ByteBuffer.class, SmartStreamConnection.this::dispatch);
            sess.addMessageHandler(String.class, msg -> {
                if (PONG.equals(msg)) {
                    log.trace("Received keep-alive pong");
                }
            });

            startHeartbeat();
            Listener local = listener;
            if (reconnectPolicy.getAttempts() > 0 && local != null) {
                local.onReconnected();
            }
            reconnectPolicy.resetAttempts();
            log.info("Smart Stream Connected and Heartbeat started");
        }

        @Override
        public void onClose(Session sess, CloseReason closeReason) {
            connected.set(false);
            log.warn("Smart Stream Connection Closed: {}", closeReason);
        }

        @Override
        public void onError(Session sess, Throwable thr) {
            connected.set(false);
            log.error("Transport Error", thr);
        }
    }
}
