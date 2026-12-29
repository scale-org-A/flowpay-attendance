package com.flowpay.flowpay.atendimento.dto.attendance;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;

public record AttendanceAgentResponse(
        Long id,
        String name
) {
    public static AttendanceAgentResponse from(Agent agent) {
        return new AttendanceAgentResponse(agent.getId(), agent.getName());
    }
}
