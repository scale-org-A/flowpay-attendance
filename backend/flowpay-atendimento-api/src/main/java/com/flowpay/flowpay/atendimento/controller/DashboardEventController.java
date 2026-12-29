package com.flowpay.flowpay.atendimento.controller;

import com.flowpay.flowpay.atendimento.service.DashboardEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "Consolidated monitoring data for FlowPay attendances")
public class DashboardEventController {

    private final DashboardEventService dashboardEventService;

    public DashboardEventController(DashboardEventService dashboardEventService) {
        this.dashboardEventService = dashboardEventService;
    }

    @GetMapping(path = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream dashboard updates using Server-Sent Events")
    public ResponseEntity<SseEmitter> subscribe() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .header("X-Accel-Buffering", "no")
                .body(dashboardEventService.subscribe());
    }
}
