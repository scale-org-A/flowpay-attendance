package com.flowpay.flowpay.atendimento.projection;

import com.flowpay.flowpay.atendimento.domain.team.TeamCode;

public interface AgentLoadProjection {

    Long getId();

    String getName();

    boolean getActive();

    TeamCode getTeamCode();

    long getActiveAttendances();
}
