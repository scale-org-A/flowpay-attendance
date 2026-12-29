package com.flowpay.flowpay.atendimento.exception;

import com.flowpay.flowpay.atendimento.domain.team.TeamCode;

public class TeamNotFoundException extends RuntimeException {

    public TeamNotFoundException(TeamCode code) {
        super("Team with code %s was not found".formatted(code));
    }
}
