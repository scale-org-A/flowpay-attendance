package com.flowpay.flowpay.atendimento.dto.agent;

import jakarta.validation.constraints.NotNull;

public record UpdateAgentStatusRequest(
        @NotNull(message = "active is required")
        Boolean active
) {
}
