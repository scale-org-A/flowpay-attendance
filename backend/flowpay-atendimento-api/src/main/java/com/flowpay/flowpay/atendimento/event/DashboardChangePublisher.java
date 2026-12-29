package com.flowpay.flowpay.atendimento.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class DashboardChangePublisher {

    private final ApplicationEventPublisher eventPublisher;

    public DashboardChangePublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(DashboardChangeReason reason) {
        eventPublisher.publishEvent(new DashboardChangedEvent(reason));
    }
}
