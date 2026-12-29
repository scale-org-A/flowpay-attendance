package com.flowpay.flowpay.atendimento.domain.attendance;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;
import com.flowpay.flowpay.atendimento.domain.team.Team;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "attendances")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject", nullable = false, length = 30)
    private AttendanceSubject subject;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AttendanceStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private Agent agent;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "assigned_at")
    private OffsetDateTime assignedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    protected Attendance() {
        // Required by JPA.
    }

    private Attendance(
            String customerName,
            AttendanceSubject subject,
            String description,
            Team team,
            OffsetDateTime createdAt
    ) {
        this.customerName = requireText(customerName, "customerName");
        this.subject = Objects.requireNonNull(subject, "subject must not be null");
        this.description = normalizeDescription(description);
        this.team = Objects.requireNonNull(team, "team must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.status = AttendanceStatus.WAITING;
    }

    public static Attendance waiting(
            String customerName,
            AttendanceSubject subject,
            String description,
            Team team,
            OffsetDateTime createdAt
    ) {
        if (subject.getTeamCode() != team.getCode()) {
            throw new IllegalArgumentException("subject does not belong to the informed team");
        }
        return new Attendance(customerName, subject, description, team, createdAt);
    }

    public Long getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public AttendanceSubject getSubject() {
        return subject;
    }

    public String getDescription() {
        return description;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public Team getTeam() {
        return team;
    }

    public Agent getAgent() {
        return agent;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getAssignedAt() {
        return assignedAt;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }

    public void assignTo(Agent agent, OffsetDateTime assignedAt) {
        if (status != AttendanceStatus.WAITING) {
            throw new IllegalStateException("only waiting attendances can be assigned");
        }

        Agent requiredAgent = Objects.requireNonNull(agent, "agent must not be null");
        if (!requiredAgent.isActive()) {
            throw new IllegalArgumentException("attendance cannot be assigned to an inactive agent");
        }
        if (requiredAgent.getTeam().getCode() != team.getCode()) {
            throw new IllegalArgumentException("agent does not belong to the attendance team");
        }

        OffsetDateTime assignmentTime = Objects.requireNonNull(assignedAt, "assignedAt must not be null");
        if (assignmentTime.isBefore(createdAt)) {
            throw new IllegalArgumentException("assignedAt cannot be before createdAt");
        }

        this.agent = requiredAgent;
        this.assignedAt = assignmentTime;
        this.status = AttendanceStatus.IN_PROGRESS;
        requiredAgent.registerAssignmentAt(assignmentTime);
    }

    public void completeAt(OffsetDateTime completedAt) {
        if (status != AttendanceStatus.IN_PROGRESS) {
            throw new IllegalStateException("only in-progress attendances can be completed");
        }

        OffsetDateTime completionTime = Objects.requireNonNull(completedAt, "completedAt must not be null");
        if (completionTime.isBefore(assignedAt)) {
            throw new IllegalArgumentException("completedAt cannot be before assignedAt");
        }

        this.completedAt = completionTime;
        this.status = AttendanceStatus.COMPLETED;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
