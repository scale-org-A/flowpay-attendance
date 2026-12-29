package com.flowpay.flowpay.atendimento.dto.attendance;

import com.flowpay.flowpay.atendimento.domain.attendance.Attendance;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceSubject;
import com.flowpay.flowpay.atendimento.dto.team.TeamResponse;

import java.time.OffsetDateTime;

public record AttendanceResponse(
        Long id,
        String customerName,
        AttendanceSubject subject,
        String description,
        AttendanceStatus status,
        TeamResponse team,
        AttendanceAgentResponse agent,
        OffsetDateTime createdAt,
        OffsetDateTime assignedAt,
        OffsetDateTime completedAt
) {
    public static AttendanceResponse from(Attendance attendance) {
        return new AttendanceResponse(
                attendance.getId(),
                attendance.getCustomerName(),
                attendance.getSubject(),
                attendance.getDescription(),
                attendance.getStatus(),
                TeamResponse.from(attendance.getTeam()),
                attendance.getAgent() == null ? null : AttendanceAgentResponse.from(attendance.getAgent()),
                attendance.getCreatedAt(),
                attendance.getAssignedAt(),
                attendance.getCompletedAt()
        );
    }
}
