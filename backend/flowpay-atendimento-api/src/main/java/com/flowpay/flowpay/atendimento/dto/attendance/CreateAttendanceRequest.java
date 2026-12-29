package com.flowpay.flowpay.atendimento.dto.attendance;

import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceSubject;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAttendanceRequest(
        @NotBlank(message = "customerName is required")
        @Size(max = 150, message = "customerName must have at most 150 characters")
        String customerName,

        @NotNull(message = "subject is required")
        AttendanceSubject subject,

        @Size(max = 3000, message = "description must have at most 3000 characters")
        String description
) {
}
