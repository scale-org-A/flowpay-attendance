package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.dto.dashboard.DashboardEventResponse;
import com.flowpay.flowpay.atendimento.dto.dashboard.DashboardSummaryResponse;
import com.flowpay.flowpay.atendimento.event.DashboardChangeReason;
import com.flowpay.flowpay.atendimento.event.DashboardChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

@Service
public class DashboardEventService {

    static final String EVENT_NAME = "dashboard-update";
    private static final long RECONNECT_TIME_MILLIS = 3_000L;
    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardEventService.class);

    private final DashboardService dashboardService;
    private final Supplier<SseEmitter> emitterFactory;
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    private final AtomicLong eventSequence = new AtomicLong();

    @Autowired
    public DashboardEventService(DashboardService dashboardService) {
        this(dashboardService, () -> new SseEmitter(0L));
    }

    DashboardEventService(
            DashboardService dashboardService,
            Supplier<SseEmitter> emitterFactory
    ) {
        this.dashboardService = dashboardService;
        this.emitterFactory = emitterFactory;
    }

    public SseEmitter subscribe() {
        DashboardSummaryResponse summary = dashboardService.getSummary();
        String subscriberId = UUID.randomUUID().toString();
        SseEmitter emitter = emitterFactory.get();

        emitters.put(subscriberId, emitter);
        emitter.onCompletion(() -> remove(subscriberId));
        emitter.onTimeout(() -> removeAndComplete(subscriberId));
        emitter.onError(error -> remove(subscriberId));

        sendEvent(
                subscriberId,
                emitter,
                new DashboardEventResponse(
                        DashboardChangeReason.INITIAL_SNAPSHOT,
                        summary
                )
        );

        return emitter;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void onDashboardChanged(DashboardChangedEvent event) {
        if (emitters.isEmpty()) {
            return;
        }

        try {
            DashboardEventResponse response = new DashboardEventResponse(
                    event.reason(),
                    dashboardService.getSummary()
            );
            emitters.forEach((subscriberId, emitter) ->
                    sendEvent(subscriberId, emitter, response)
            );
        } catch (RuntimeException exception) {
            LOGGER.error("Could not build the dashboard SSE update", exception);
        }
    }

    int subscriberCount() {
        return emitters.size();
    }

    private void sendEvent(
            String subscriberId,
            SseEmitter emitter,
            DashboardEventResponse response
    ) {
        try {
            emitter.send(SseEmitter.event()
                    .id(Long.toString(eventSequence.incrementAndGet()))
                    .name(EVENT_NAME)
                    .reconnectTime(RECONNECT_TIME_MILLIS)
                    .data(response));
        } catch (IOException | IllegalStateException exception) {
            LOGGER.debug("Removing disconnected dashboard SSE subscriber {}", subscriberId);
            remove(subscriberId);
            completeWithError(emitter, exception);
        }
    }

    private void removeAndComplete(String subscriberId) {
        SseEmitter emitter = emitters.remove(subscriberId);
        if (emitter == null) {
            return;
        }

        try {
            emitter.complete();
        } catch (IllegalStateException exception) {
            LOGGER.debug("Dashboard SSE emitter was already closed", exception);
        }
    }

    private void remove(String subscriberId) {
        emitters.remove(subscriberId);
    }

    private static void completeWithError(
            SseEmitter emitter,
            Exception exception
    ) {
        try {
            emitter.completeWithError(exception);
        } catch (RuntimeException completionException) {
            LOGGER.debug("Dashboard SSE emitter was already closed", completionException);
        }
    }
}
