package com.flowpay.flowpay.atendimento.dto.dashboard;

import com.flowpay.flowpay.atendimento.event.DashboardChangeReason;

import java.util.Objects;

public record DashboardEventResponse(
        DashboardChangeReason reason,
        DashboardSummaryResponse summary
) {

    public DashboardEventResponse {
        Objects.requireNonNull(reason, "reason must not be null");
        Objects.requireNonNull(summary, "summary must not be null");
    }
}
