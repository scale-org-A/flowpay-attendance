package com.flowpay.flowpay.atendimento.event;

import java.util.Objects;

public record DashboardChangedEvent(DashboardChangeReason reason) {

    public DashboardChangedEvent {
        Objects.requireNonNull(reason, "reason must not be null");
    }
}
