package com.flowpay.flowpay.atendimento.dto.dashboard;

import com.flowpay.flowpay.atendimento.domain.team.TeamCode;

public record TeamDashboardResponse(
        TeamCode code,
        String name,
        long activeAgents,
        long capacity,
        long waiting,
        long inProgress,
        long completed,
        long cancelled,
        double occupancyRate,
        Long averageWaitingTimeSeconds,
        Long averageHandlingTimeSeconds
) {
}
