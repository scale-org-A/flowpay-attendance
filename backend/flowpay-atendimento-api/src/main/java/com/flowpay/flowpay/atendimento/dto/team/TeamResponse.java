package com.flowpay.flowpay.atendimento.dto.team;

import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;

public record TeamResponse(
        Long id,
        TeamCode code,
        String name
) {
    public static TeamResponse from(Team team) {
        return new TeamResponse(
                team.getId(),
                team.getCode(),
                team.getName()
        );
    }
}
