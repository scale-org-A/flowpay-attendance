package com.flowpay.flowpay.atendimento.dto.dashboard;

import java.time.OffsetDateTime;
import java.util.List;

public record DashboardSummaryResponse(
        long totalAttendances,
        long waiting,
        long inProgress,
        long completed,
        long cancelled,
        long activeAgents,
        long totalCapacity,
        double occupancyRate,
        Long averageWaitingTimeSeconds,
        Long averageHandlingTimeSeconds,
        List<TeamDashboardResponse> teams,
        List<AgentDashboardResponse> agents,
        OffsetDateTime generatedAt
) {
}
