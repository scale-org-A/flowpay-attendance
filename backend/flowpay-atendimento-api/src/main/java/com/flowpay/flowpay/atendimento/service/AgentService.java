package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;
import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.dto.agent.AgentResponse;
import com.flowpay.flowpay.atendimento.dto.agent.CreateAgentRequest;
import com.flowpay.flowpay.atendimento.dto.agent.UpdateAgentStatusRequest;
import com.flowpay.flowpay.atendimento.exception.AgentNotFoundException;
import com.flowpay.flowpay.atendimento.exception.TeamNotFoundException;
import com.flowpay.flowpay.atendimento.event.DashboardChangePublisher;
import com.flowpay.flowpay.atendimento.event.DashboardChangeReason;
import com.flowpay.flowpay.atendimento.repository.AgentRepository;
import com.flowpay.flowpay.atendimento.repository.TeamRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AgentService {

    private final AgentRepository agentRepository;
    private final TeamRepository teamRepository;
    private final AttendanceDistributionService distributionService;
    private final DashboardChangePublisher dashboardChangePublisher;
    private final Clock clock;

    public AgentService(
            AgentRepository agentRepository,
            TeamRepository teamRepository,
            AttendanceDistributionService distributionService,
            DashboardChangePublisher dashboardChangePublisher,
            Clock clock
    ) {
        this.agentRepository = agentRepository;
        this.teamRepository = teamRepository;
        this.distributionService = distributionService;
        this.dashboardChangePublisher = dashboardChangePublisher;
        this.clock = clock;
    }

    @Transactional
    public AgentResponse create(CreateAgentRequest request) {
        Team team = teamRepository.findByCode(request.teamCode())
                .orElseThrow(() -> new TeamNotFoundException(request.teamCode()));

        Agent agent = new Agent(request.name(), team);
        Agent savedAgent = agentRepository.save(agent);
        distributionService.distributeWaitingAttendances(team, OffsetDateTime.now(clock));
        dashboardChangePublisher.publish(DashboardChangeReason.AGENT_CREATED);

        return AgentResponse.from(savedAgent);
    }

    public List<AgentResponse> findAll() {
        Sort sort = Sort.by(
                Sort.Order.asc("name").ignoreCase(),
                Sort.Order.asc("id")
        );

        return agentRepository.findAll(sort)
                .stream()
                .map(AgentResponse::from)
                .toList();
    }

    public AgentResponse findById(Long id) {
        return AgentResponse.from(findAgent(id));
    }

    @Transactional
    public AgentResponse updateStatus(Long id, UpdateAgentStatusRequest request) {
        Agent agent = findAgent(id);

        if (request.active()) {
            agent.activate();
            distributionService.distributeWaitingAttendances(
                    agent.getTeam(),
                    OffsetDateTime.now(clock)
            );
        } else {
            agent.deactivate();
        }

        dashboardChangePublisher.publish(DashboardChangeReason.AGENT_STATUS_UPDATED);
        return AgentResponse.from(agent);
    }

    private Agent findAgent(Long id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new AgentNotFoundException(id));
    }
}
