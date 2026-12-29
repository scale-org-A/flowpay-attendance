package com.flowpay.flowpay.atendimento.dto.dashboard;

import com.flowpay.flowpay.atendimento.domain.team.TeamCode;

public record AgentDashboardResponse(
        Long id,
        String name,
        TeamCode teamCode,
        boolean active,
        long activeAttendances,
        int capacity,
        double occupancyRate
) {
}
