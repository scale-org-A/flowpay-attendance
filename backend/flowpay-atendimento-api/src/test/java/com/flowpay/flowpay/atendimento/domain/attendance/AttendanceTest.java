package com.flowpay.flowpay.atendimento.domain.attendance;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;
import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AttendanceTest {

    private static final OffsetDateTime CREATED_AT =
            OffsetDateTime.parse("2026-06-27T10:00:00-03:00");

    private final Team cardsTeam = new Team(TeamCode.CARDS, "Time Cartões");
    private final Team loansTeam = new Team(TeamCode.LOANS, "Time Empréstimos");

    @Test
    void shouldCreateWaitingAttendanceAndNormalizeText() {
        Attendance attendance = Attendance.waiting(
                "  Maria Silva  ",
                AttendanceSubject.CARD_PROBLEM,
                "  Cartão bloqueado  ",
                cardsTeam,
                CREATED_AT
        );

        assertEquals("Maria Silva", attendance.getCustomerName());
        assertEquals("Cartão bloqueado", attendance.getDescription());
        assertEquals(AttendanceStatus.WAITING, attendance.getStatus());
        assertEquals(cardsTeam, attendance.getTeam());
        assertNull(attendance.getAgent());
        assertNull(attendance.getAssignedAt());
        assertNull(attendance.getCompletedAt());
    }

    @Test
    void shouldRejectSubjectThatDoesNotBelongToTeam() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Attendance.waiting(
                        "Maria Silva",
                        AttendanceSubject.LOAN_APPLICATION,
                        "Solicitação de empréstimo",
                        cardsTeam,
                        CREATED_AT
                )
        );
    }

    @Test
    void shouldAssignWaitingAttendanceToActiveAgentFromSameTeam() {
        Attendance attendance = waitingCardAttendance();
        Agent agent = new Agent("Ana Souza", cardsTeam);
        OffsetDateTime assignedAt = CREATED_AT.plusMinutes(5);

        attendance.assignTo(agent, assignedAt);

        assertEquals(AttendanceStatus.IN_PROGRESS, attendance.getStatus());
        assertEquals(agent, attendance.getAgent());
        assertEquals(assignedAt, attendance.getAssignedAt());
        assertEquals(assignedAt, agent.getLastAssignedAt());
    }

    @Test
    void shouldRejectAssignmentToInactiveAgent() {
        Attendance attendance = waitingCardAttendance();
        Agent agent = new Agent("Ana Souza", cardsTeam);
        agent.deactivate();

        assertThrows(
                IllegalArgumentException.class,
                () -> attendance.assignTo(agent, CREATED_AT.plusMinutes(1))
        );
    }

    @Test
    void shouldRejectAssignmentToAgentFromAnotherTeam() {
        Attendance attendance = waitingCardAttendance();
        Agent loansAgent = new Agent("João Silva", loansTeam);

        assertThrows(
                IllegalArgumentException.class,
                () -> attendance.assignTo(loansAgent, CREATED_AT.plusMinutes(1))
        );
    }

    @Test
    void shouldCompleteInProgressAttendance() {
        Attendance attendance = waitingCardAttendance();
        Agent agent = new Agent("Ana Souza", cardsTeam);
        OffsetDateTime assignedAt = CREATED_AT.plusMinutes(1);
        OffsetDateTime completedAt = assignedAt.plusMinutes(10);
        attendance.assignTo(agent, assignedAt);

        attendance.completeAt(completedAt);

        assertEquals(AttendanceStatus.COMPLETED, attendance.getStatus());
        assertEquals(completedAt, attendance.getCompletedAt());
    }

    @Test
    void shouldRejectCompletingWaitingAttendance() {
        Attendance attendance = waitingCardAttendance();

        assertThrows(
                IllegalStateException.class,
                () -> attendance.completeAt(CREATED_AT.plusMinutes(10))
        );
    }

    @Test
    void shouldRejectCompletingAttendanceTwice() {
        Attendance attendance = waitingCardAttendance();
        Agent agent = new Agent("Ana Souza", cardsTeam);
        attendance.assignTo(agent, CREATED_AT.plusMinutes(1));
        attendance.completeAt(CREATED_AT.plusMinutes(10));

        assertThrows(
                IllegalStateException.class,
                () -> attendance.completeAt(CREATED_AT.plusMinutes(20))
        );
    }

    private Attendance waitingCardAttendance() {
        return Attendance.waiting(
                "Maria Silva",
                AttendanceSubject.CARD_PROBLEM,
                "Cartão bloqueado",
                cardsTeam,
                CREATED_AT
        );
    }
}
