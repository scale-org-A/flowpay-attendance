package com.flowpay.flowpay.atendimento.integration;

import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceSubject;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import com.flowpay.flowpay.atendimento.dto.agent.AgentResponse;
import com.flowpay.flowpay.atendimento.dto.agent.CreateAgentRequest;
import com.flowpay.flowpay.atendimento.dto.agent.UpdateAgentStatusRequest;
import com.flowpay.flowpay.atendimento.dto.attendance.AttendanceResponse;
import com.flowpay.flowpay.atendimento.dto.attendance.CreateAttendanceRequest;
import com.flowpay.flowpay.atendimento.dto.common.PageResponse;
import com.flowpay.flowpay.atendimento.dto.dashboard.DashboardSummaryResponse;
import com.flowpay.flowpay.atendimento.dto.dashboard.TeamDashboardResponse;
import com.flowpay.flowpay.atendimento.repository.AgentRepository;
import com.flowpay.flowpay.atendimento.repository.AttendanceRepository;
import com.flowpay.flowpay.atendimento.service.AgentService;
import com.flowpay.flowpay.atendimento.service.AttendanceService;
import com.flowpay.flowpay.atendimento.service.DashboardService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest
class AttendanceFlowIntegrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:17-alpine")
                    .withDatabaseName("flowpay_test")
                    .withUsername("flowpay_test")
                    .withPassword("flowpay_test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private AgentService agentService;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private AgentRepository agentRepository;

    @Autowired
    private DashboardService dashboardService;

    private ExecutorService executorService;

    @BeforeEach
    void cleanDatabase() {
        attendanceRepository.deleteAllInBatch();
        agentRepository.deleteAllInBatch();
    }

    @AfterEach
    void stopExecutor() {
        if (executorService != null) {
            executorService.shutdownNow();
        }
    }

    @Test
    void shouldAssignAttendanceImmediatelyWhenAgentIsAvailable() {
        AgentResponse agent = createAgent("Ana Souza", TeamCode.CARDS);

        AttendanceResponse attendance = createAttendance(
                "Maria Silva",
                AttendanceSubject.CARD_PROBLEM
        );

        assertEquals(AttendanceStatus.IN_PROGRESS, attendance.status());
        assertNotNull(attendance.agent());
        assertEquals(agent.id(), attendance.agent().id());
        assertNotNull(attendance.assignedAt());
    }

    @Test
    void shouldKeepFourthAttendanceWaitingWhenSingleAgentReachesCapacity() {
        createAgent("João Silva", TeamCode.LOANS);

        createAttendance("Cliente 1", AttendanceSubject.LOAN_APPLICATION);
        createAttendance("Cliente 2", AttendanceSubject.LOAN_APPLICATION);
        createAttendance("Cliente 3", AttendanceSubject.LOAN_APPLICATION);
        AttendanceResponse fourth = createAttendance(
                "Cliente 4",
                AttendanceSubject.LOAN_APPLICATION
        );

        assertEquals(AttendanceStatus.WAITING, fourth.status());
        assertNull(fourth.agent());
        assertEquals(3, countByStatus(AttendanceStatus.IN_PROGRESS));
        assertEquals(1, countByStatus(AttendanceStatus.WAITING));
    }

    @Test
    void shouldNotShareAgentsBetweenTeams() {
        createAgent("Ana Souza", TeamCode.CARDS);

        AttendanceResponse loanAttendance = createAttendance(
                "Cliente Empréstimo",
                AttendanceSubject.LOAN_APPLICATION
        );

        assertEquals(AttendanceStatus.WAITING, loanAttendance.status());
        assertNull(loanAttendance.agent());
    }

    @Test
    void shouldRedistributeOldestWaitingAttendanceAfterCompletion() {
        createAgent("João Silva", TeamCode.LOANS);

        AttendanceResponse first = createAttendance(
                "Cliente 1",
                AttendanceSubject.LOAN_APPLICATION
        );
        createAttendance("Cliente 2", AttendanceSubject.LOAN_APPLICATION);
        createAttendance("Cliente 3", AttendanceSubject.LOAN_APPLICATION);
        AttendanceResponse fourth = createAttendance(
                "Cliente 4",
                AttendanceSubject.LOAN_APPLICATION
        );
        AttendanceResponse fifth = createAttendance(
                "Cliente 5",
                AttendanceSubject.LOAN_APPLICATION
        );

        AttendanceResponse completed = attendanceService.complete(first.id());
        AttendanceResponse redistributed = attendanceService.findById(fourth.id());
        AttendanceResponse stillWaiting = attendanceService.findById(fifth.id());

        assertEquals(AttendanceStatus.COMPLETED, completed.status());
        assertNotNull(completed.completedAt());
        assertEquals(AttendanceStatus.IN_PROGRESS, redistributed.status());
        assertNotNull(redistributed.agent());
        assertEquals(AttendanceStatus.WAITING, stillWaiting.status());
        assertNull(stillWaiting.agent());
    }

    @Test
    void shouldNotAssignAttendanceToInactiveAgent() {
        AgentResponse agent = createAgent("Carlos Lima", TeamCode.OTHERS);
        agentService.updateStatus(agent.id(), new UpdateAgentStatusRequest(false));

        AttendanceResponse attendance = createAttendance(
                "Cliente Outros",
                AttendanceSubject.OTHER
        );

        assertEquals(AttendanceStatus.WAITING, attendance.status());
        assertNull(attendance.agent());
    }

    @Test
    void shouldDistributeWaitingAttendanceWhenAgentIsReactivated() {
        AgentResponse agent = createAgent("Carlos Lima", TeamCode.OTHERS);
        agentService.updateStatus(agent.id(), new UpdateAgentStatusRequest(false));
        AttendanceResponse waiting = createAttendance(
                "Cliente Outros",
                AttendanceSubject.OTHER
        );

        agentService.updateStatus(agent.id(), new UpdateAgentStatusRequest(true));
        AttendanceResponse redistributed = attendanceService.findById(waiting.id());

        assertEquals(AttendanceStatus.IN_PROGRESS, redistributed.status());
        assertNotNull(redistributed.agent());
        assertEquals(agent.id(), redistributed.agent().id());
    }

    @Test
    void shouldBalanceLoadBetweenAvailableAgents() {
        AgentResponse firstAgent = createAgent("Ana Souza", TeamCode.CARDS);
        AgentResponse secondAgent = createAgent("Bruno Lima", TeamCode.CARDS);

        createAttendance("Cliente 1", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente 2", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente 3", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente 4", AttendanceSubject.CARD_PROBLEM);

        List<AttendanceResponse> attendances = attendanceService.findAll();
        long firstAgentLoad = attendances.stream()
                .filter(attendance -> attendance.agent() != null)
                .filter(attendance -> attendance.agent().id().equals(firstAgent.id()))
                .count();
        long secondAgentLoad = attendances.stream()
                .filter(attendance -> attendance.agent() != null)
                .filter(attendance -> attendance.agent().id().equals(secondAgent.id()))
                .count();

        assertEquals(2, firstAgentLoad);
        assertEquals(2, secondAgentLoad);
    }

    @Test
    void shouldRespectCapacityDuringConcurrentCreation() throws Exception {
        AgentResponse agent = createAgent("Ana Souza", TeamCode.CARDS);
        int requestCount = 12;
        executorService = Executors.newFixedThreadPool(requestCount);
        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<AttendanceResponse>> futures = new ArrayList<>();

        for (int index = 1; index <= requestCount; index++) {
            int customerNumber = index;
            Callable<AttendanceResponse> task = () -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent test did not start in time");
                }
                return createAttendance(
                        "Cliente concorrente " + customerNumber,
                        AttendanceSubject.CARD_PROBLEM
                );
            };
            futures.add(executorService.submit(task));
        }

        assertTrue(ready.await(10, TimeUnit.SECONDS));
        start.countDown();

        for (Future<AttendanceResponse> future : futures) {
            future.get(Duration.ofSeconds(30).toMillis(), TimeUnit.MILLISECONDS);
        }

        List<AttendanceResponse> attendances = attendanceService.findAll();
        long inProgress = attendances.stream()
                .filter(attendance -> attendance.status() == AttendanceStatus.IN_PROGRESS)
                .count();
        long waiting = attendances.stream()
                .filter(attendance -> attendance.status() == AttendanceStatus.WAITING)
                .count();
        boolean allActiveBelongToExpectedAgent = attendances.stream()
                .filter(attendance -> attendance.status() == AttendanceStatus.IN_PROGRESS)
                .allMatch(attendance -> attendance.agent() != null
                        && attendance.agent().id().equals(agent.id()));

        assertEquals(3, inProgress);
        assertEquals(requestCount - 3, waiting);
        assertTrue(allActiveBelongToExpectedAgent);
    }


    @Test
    void shouldFilterAttendancesByStatusAndTeamWithPagination() {
        createAgent("Ana Souza", TeamCode.CARDS);
        createAgent("João Silva", TeamCode.LOANS);

        createAttendance("Cliente Cartão 1", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente Cartão 2", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente Empréstimo", AttendanceSubject.LOAN_APPLICATION);
        createAttendance("Cliente Outros", AttendanceSubject.OTHER);

        PageResponse<AttendanceResponse> result = attendanceService.search(
                AttendanceStatus.IN_PROGRESS,
                TeamCode.CARDS,
                null,
                null,
                null,
                null,
                0,
                1,
                Sort.Direction.DESC
        );

        assertEquals(1, result.content().size());
        assertEquals(2, result.totalElements());
        assertEquals(2, result.totalPages());
        assertTrue(result.first());
        assertTrue(!result.last());
        assertEquals(TeamCode.CARDS, result.content().getFirst().team().code());
        assertEquals(AttendanceStatus.IN_PROGRESS, result.content().getFirst().status());
    }

    @Test
    void shouldFilterAttendancesBySubjectAgentAndCreationPeriod() {
        AgentResponse agent = createAgent("Ana Souza", TeamCode.CARDS);
        OffsetDateTime beforeCreation = OffsetDateTime.now().minusMinutes(1);

        createAttendance("Cliente Cartão", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente Empréstimo", AttendanceSubject.LOAN_APPLICATION);

        OffsetDateTime afterCreation = OffsetDateTime.now().plusMinutes(1);

        PageResponse<AttendanceResponse> result = attendanceService.search(
                null,
                null,
                AttendanceSubject.CARD_PROBLEM,
                agent.id(),
                beforeCreation,
                afterCreation,
                0,
                20,
                Sort.Direction.ASC
        );

        assertEquals(1, result.totalElements());
        assertEquals(AttendanceSubject.CARD_PROBLEM, result.content().getFirst().subject());
        assertEquals(agent.id(), result.content().getFirst().agent().id());
    }

    @Test
    void shouldBuildDashboardSummaryByTeamAndAgent() {
        AgentResponse firstCardAgent = createAgent("Ana Souza", TeamCode.CARDS);
        createAgent("Bruno Lima", TeamCode.CARDS);
        AgentResponse inactiveLoanAgent = createAgent("João Silva", TeamCode.LOANS);
        agentService.updateStatus(
                inactiveLoanAgent.id(),
                new UpdateAgentStatusRequest(false)
        );

        AttendanceResponse first = createAttendance(
                "Cliente Cartão 1",
                AttendanceSubject.CARD_PROBLEM
        );
        createAttendance("Cliente Cartão 2", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente Cartão 3", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente Cartão 4", AttendanceSubject.CARD_PROBLEM);
        createAttendance("Cliente Empréstimo", AttendanceSubject.LOAN_APPLICATION);
        attendanceService.complete(first.id());

        DashboardSummaryResponse summary = dashboardService.getSummary();
        TeamDashboardResponse cards = summary.teams().stream()
                .filter(team -> team.code() == TeamCode.CARDS)
                .findFirst()
                .orElseThrow();
        TeamDashboardResponse loans = summary.teams().stream()
                .filter(team -> team.code() == TeamCode.LOANS)
                .findFirst()
                .orElseThrow();

        assertEquals(5, summary.totalAttendances());
        assertEquals(1, summary.waiting());
        assertEquals(3, summary.inProgress());
        assertEquals(1, summary.completed());
        assertEquals(2, summary.activeAgents());
        assertEquals(6, summary.totalCapacity());
        assertEquals(50.0, summary.occupancyRate());
        assertNotNull(summary.averageWaitingTimeSeconds());
        assertNotNull(summary.averageHandlingTimeSeconds());

        assertEquals(2, cards.activeAgents());
        assertEquals(6, cards.capacity());
        assertEquals(3, cards.inProgress());
        assertEquals(1, cards.completed());
        assertEquals(50.0, cards.occupancyRate());

        assertEquals(0, loans.activeAgents());
        assertEquals(0, loans.capacity());
        assertEquals(1, loans.waiting());
        assertEquals(0.0, loans.occupancyRate());

        assertTrue(summary.agents().stream()
                .anyMatch(agent -> agent.id().equals(firstCardAgent.id())
                        && agent.active()
                        && agent.capacity() == 3));
        assertTrue(summary.occupancyRate() <= 100.0);
    }

    private AgentResponse createAgent(String name, TeamCode teamCode) {
        return agentService.create(new CreateAgentRequest(name, teamCode));
    }

    private AttendanceResponse createAttendance(
            String customerName,
            AttendanceSubject subject
    ) {
        return attendanceService.create(new CreateAttendanceRequest(
                customerName,
                subject,
                "Descrição de teste"
        ));
    }

    private long countByStatus(AttendanceStatus status) {
        return attendanceService.findAll()
                .stream()
                .filter(attendance -> attendance.status() == status)
                .count();
    }
}
