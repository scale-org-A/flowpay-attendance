package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.dto.dashboard.AgentDashboardResponse;
import com.flowpay.flowpay.atendimento.dto.dashboard.DashboardSummaryResponse;
import com.flowpay.flowpay.atendimento.dto.dashboard.TeamDashboardResponse;
import com.flowpay.flowpay.atendimento.projection.AgentLoadProjection;
import com.flowpay.flowpay.atendimento.repository.AgentRepository;
import com.flowpay.flowpay.atendimento.repository.AttendanceRepository;
import com.flowpay.flowpay.atendimento.repository.TeamRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AttendanceRepository attendanceRepository;
    private final AgentRepository agentRepository;
    private final TeamRepository teamRepository;
    private final Clock clock;

    public DashboardService(
            AttendanceRepository attendanceRepository,
            AgentRepository agentRepository,
            TeamRepository teamRepository,
            Clock clock
    ) {
        this.attendanceRepository = attendanceRepository;
        this.agentRepository = agentRepository;
        this.teamRepository = teamRepository;
        this.clock = clock;
    }

    public DashboardSummaryResponse getSummary() {
        long totalAttendances = attendanceRepository.count();
        long waiting = attendanceRepository.countByStatus(AttendanceStatus.WAITING);
        long inProgress = attendanceRepository.countByStatus(AttendanceStatus.IN_PROGRESS);
        long completed = attendanceRepository.countByStatus(AttendanceStatus.COMPLETED);
        long cancelled = attendanceRepository.countByStatus(AttendanceStatus.CANCELLED);
        long activeAgents = agentRepository.countByActiveTrue();
        long totalCapacity = activeAgents * AttendanceDistributionService.MAX_ACTIVE_ATTENDANCES_PER_AGENT;

        List<TeamDashboardResponse> teams = teamRepository.findAll(Sort.by("id"))
                .stream()
                .map(this::buildTeamSummary)
                .toList();

        List<AgentDashboardResponse> agents = agentRepository
                .findAgentLoads(AttendanceStatus.IN_PROGRESS)
                .stream()
                .map(this::buildAgentSummary)
                .toList();

        return new DashboardSummaryResponse(
                totalAttendances,
                waiting,
                inProgress,
                completed,
                cancelled,
                activeAgents,
                totalCapacity,
                calculateOccupancyRate(inProgress, totalCapacity),
                roundDuration(attendanceRepository.findAverageWaitingTimeSeconds()),
                roundDuration(attendanceRepository.findAverageHandlingTimeSeconds()),
                teams,
                agents,
                OffsetDateTime.now(clock)
        );
    }

    private TeamDashboardResponse buildTeamSummary(Team team) {
        long activeAgents = agentRepository.countByTeamIdAndActiveTrue(team.getId());
        long capacity = activeAgents * AttendanceDistributionService.MAX_ACTIVE_ATTENDANCES_PER_AGENT;
        long waiting = attendanceRepository.countByTeamIdAndStatus(
                team.getId(),
                AttendanceStatus.WAITING
        );
        long inProgress = attendanceRepository.countByTeamIdAndStatus(
                team.getId(),
                AttendanceStatus.IN_PROGRESS
        );
        long completed = attendanceRepository.countByTeamIdAndStatus(
                team.getId(),
                AttendanceStatus.COMPLETED
        );
        long cancelled = attendanceRepository.countByTeamIdAndStatus(
                team.getId(),
                AttendanceStatus.CANCELLED
        );

        return new TeamDashboardResponse(
                team.getCode(),
                team.getName(),
                activeAgents,
                capacity,
                waiting,
                inProgress,
                completed,
                cancelled,
                calculateOccupancyRate(inProgress, capacity),
                roundDuration(attendanceRepository.findAverageWaitingTimeSecondsByTeamId(team.getId())),
                roundDuration(attendanceRepository.findAverageHandlingTimeSecondsByTeamId(team.getId()))
        );
    }

    private AgentDashboardResponse buildAgentSummary(AgentLoadProjection projection) {
        int capacity = projection.getActive()
                ? AttendanceDistributionService.MAX_ACTIVE_ATTENDANCES_PER_AGENT
                : 0;

        return new AgentDashboardResponse(
                projection.getId(),
                projection.getName(),
                projection.getTeamCode(),
                projection.getActive(),
                projection.getActiveAttendances(),
                capacity,
                calculateOccupancyRate(projection.getActiveAttendances(), capacity)
        );
    }

    private static double calculateOccupancyRate(long occupied, long capacity) {
        if (capacity <= 0) {
            return 0.0;
        }

        double percentage = Math.min(100.0, occupied * 100.0 / capacity);
        return Math.round(percentage * 100.0) / 100.0;
    }

    private static Long roundDuration(Double durationInSeconds) {
        return durationInSeconds == null ? null : Math.round(durationInSeconds);
    }
}
