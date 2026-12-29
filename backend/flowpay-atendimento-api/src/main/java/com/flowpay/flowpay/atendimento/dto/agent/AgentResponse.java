package com.flowpay.flowpay.atendimento.dto.agent;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;
import com.flowpay.flowpay.atendimento.dto.team.TeamResponse;

import java.time.OffsetDateTime;

public record AgentResponse(
        Long id,
        String name,
        boolean active,
        TeamResponse team,
        OffsetDateTime lastAssignedAt
) {
    public static AgentResponse from(Agent agent) {
        return new AgentResponse(
                agent.getId(),
                agent.getName(),
                agent.isActive(),
                TeamResponse.from(agent.getTeam()),
                agent.getLastAssignedAt()
        );
    }
}
