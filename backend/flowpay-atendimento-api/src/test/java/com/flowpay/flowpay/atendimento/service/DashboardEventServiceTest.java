package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.dto.dashboard.DashboardSummaryResponse;
import com.flowpay.flowpay.atendimento.event.DashboardChangeReason;
import com.flowpay.flowpay.atendimento.event.DashboardChangedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardEventServiceTest {

    @Test
    void shouldSendInitialSnapshotWhenClientSubscribes() {
        StubDashboardService dashboardService = new StubDashboardService(summary());
        RecordingSseEmitter emitter = new RecordingSseEmitter();
        DashboardEventService service = new DashboardEventService(
                dashboardService,
                () -> emitter
        );

        SseEmitter result = service.subscribe();

        assertSame(emitter, result);
        assertEquals(1, service.subscriberCount());
        assertEquals(1, dashboardService.getSummaryCalls());
        assertEquals(1, emitter.sendCount());
        assertNotNull(emitter.completionCallback());
        assertNotNull(emitter.timeoutCallback());
        assertNotNull(emitter.errorCallback());
    }

    @Test
    void shouldBroadcastUpdateToConnectedClient() {
        StubDashboardService dashboardService = new StubDashboardService(summary());
        RecordingSseEmitter emitter = new RecordingSseEmitter();
        DashboardEventService service = new DashboardEventService(
                dashboardService,
                () -> emitter
        );
        service.subscribe();

        service.onDashboardChanged(new DashboardChangedEvent(
                DashboardChangeReason.ATTENDANCE_CREATED
        ));

        assertEquals(2, dashboardService.getSummaryCalls());
        assertEquals(2, emitter.sendCount());
        assertEquals(1, service.subscriberCount());
    }

    @Test
    void shouldRemoveClientWhenSendingUpdateFails() {
        StubDashboardService dashboardService = new StubDashboardService(summary());
        RecordingSseEmitter emitter = new RecordingSseEmitter();
        DashboardEventService service = new DashboardEventService(
                dashboardService,
                () -> emitter
        );
        service.subscribe();
        emitter.failNextSend();

        service.onDashboardChanged(new DashboardChangedEvent(
                DashboardChangeReason.ATTENDANCE_COMPLETED
        ));

        assertEquals(0, service.subscriberCount());
        assertTrue(emitter.completionError() instanceof IOException);
    }

    @Test
    void shouldRemoveClientOnCompletion() {
        StubDashboardService dashboardService = new StubDashboardService(summary());
        RecordingSseEmitter emitter = new RecordingSseEmitter();
        DashboardEventService service = new DashboardEventService(
                dashboardService,
                () -> emitter
        );

        service.subscribe();
        emitter.completionCallback().run();

        assertEquals(0, service.subscriberCount());
    }

    @Test
    void shouldNotBuildUpdateWhenThereAreNoSubscribers() {
        StubDashboardService dashboardService = new StubDashboardService(summary());
        DashboardEventService service = new DashboardEventService(
                dashboardService,
                RecordingSseEmitter::new
        );

        service.onDashboardChanged(new DashboardChangedEvent(
                DashboardChangeReason.AGENT_STATUS_UPDATED
        ));

        assertEquals(0, dashboardService.getSummaryCalls());
    }

    private static DashboardSummaryResponse summary() {
        return new DashboardSummaryResponse(
                4,
                1,
                2,
                1,
                0,
                1,
                3,
                66.67,
                10L,
                120L,
                List.of(),
                List.of(),
                OffsetDateTime.parse("2026-06-27T21:00:00Z")
        );
    }

    private static final class StubDashboardService extends DashboardService {

        private final DashboardSummaryResponse summary;
        private int getSummaryCalls;

        private StubDashboardService(DashboardSummaryResponse summary) {
            super(null, null, null, Clock.systemUTC());
            this.summary = summary;
        }

        @Override
        public DashboardSummaryResponse getSummary() {
            getSummaryCalls++;
            return summary;
        }

        private int getSummaryCalls() {
            return getSummaryCalls;
        }
    }

    private static final class RecordingSseEmitter extends SseEmitter {

        private int sendCount;
        private boolean failNextSend;
        private Throwable completionError;
        private Runnable completionCallback;
        private Runnable timeoutCallback;
        private Consumer<Throwable> errorCallback;

        private RecordingSseEmitter() {
            super(0L);
        }

        @Override
        public void send(SseEventBuilder builder) throws IOException {
            if (failNextSend) {
                failNextSend = false;
                throw new IOException("client disconnected");
            }
            sendCount++;
        }

        @Override
        public void completeWithError(Throwable throwable) {
            completionError = throwable;
        }

        @Override
        public void onCompletion(Runnable callback) {
            completionCallback = callback;
        }

        @Override
        public void onTimeout(Runnable callback) {
            timeoutCallback = callback;
        }

        @Override
        public void onError(Consumer<Throwable> callback) {
            errorCallback = callback;
        }

        private void failNextSend() {
            failNextSend = true;
        }

        private int sendCount() {
            return sendCount;
        }

        private Throwable completionError() {
            return completionError;
        }

        private Runnable completionCallback() {
            return completionCallback;
        }

        private Runnable timeoutCallback() {
            return timeoutCallback;
        }

        private Consumer<Throwable> errorCallback() {
            return errorCallback;
        }
    }
}
