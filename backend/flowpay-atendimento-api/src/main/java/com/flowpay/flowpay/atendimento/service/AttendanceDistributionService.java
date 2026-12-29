package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;
import com.flowpay.flowpay.atendimento.domain.attendance.Attendance;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.repository.AgentRepository;
import com.flowpay.flowpay.atendimento.repository.AttendanceRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AttendanceDistributionService {

    static final int MAX_ACTIVE_ATTENDANCES_PER_AGENT = 3;

    private final AgentRepository agentRepository;
    private final AttendanceRepository attendanceRepository;

    public AttendanceDistributionService(
            AgentRepository agentRepository,
            AttendanceRepository attendanceRepository
    ) {
        this.agentRepository = agentRepository;
        this.attendanceRepository = attendanceRepository;
    }

    public int distributeWaitingAttendances(Team team, OffsetDateTime assignedAt) {
        int distributedCount = 0;

        while (true) {
            Optional<Agent> availableAgent = findAvailableAgent(team.getId());
            if (availableAgent.isEmpty()) {
                return distributedCount;
            }

            Optional<Attendance> nextAttendance = attendanceRepository
                    .findFirstByTeamIdAndStatusOrderByCreatedAtAscIdAsc(
                            team.getId(),
                            AttendanceStatus.WAITING
                    );

            if (nextAttendance.isEmpty()) {
                return distributedCount;
            }

            nextAttendance.get().assignTo(availableAgent.get(), assignedAt);
            distributedCount++;
        }
    }

    private Optional<Agent> findAvailableAgent(Long teamId) {
        List<AgentLoad> availableAgents = agentRepository.findActiveByTeamIdForUpdate(teamId)
                .stream()
                .map(agent -> new AgentLoad(
                        agent,
                        attendanceRepository.countByAgentIdAndStatus(
                                agent.getId(),
                                AttendanceStatus.IN_PROGRESS
                        )
                ))
                .filter(agentLoad -> agentLoad.activeAttendances() < MAX_ACTIVE_ATTENDANCES_PER_AGENT)
                .toList();

        return availableAgents.stream()
                .min(Comparator
                        .comparingLong(AgentLoad::activeAttendances)
                        .thenComparing(
                                agentLoad -> agentLoad.agent().getLastAssignedAt(),
                                Comparator.nullsFirst(Comparator.naturalOrder())
                        )
                        .thenComparing(agentLoad -> agentLoad.agent().getId())
                )
                .map(AgentLoad::agent);
    }

    private record AgentLoad(Agent agent, long activeAttendances) {
    }
}
