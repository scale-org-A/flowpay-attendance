package com.flowpay.flowpay.atendimento.dto.agent;

import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAgentRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must have at most 150 characters")
        String name,

        @NotNull(message = "teamCode is required")
        TeamCode teamCode
) {
}
