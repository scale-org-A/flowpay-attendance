package com.flowpay.flowpay.atendimento.domain.attendance;

import com.flowpay.flowpay.atendimento.domain.team.TeamCode;

public enum AttendanceSubject {
    CARD_PROBLEM(TeamCode.CARDS),
    LOAN_APPLICATION(TeamCode.LOANS),
    OTHER(TeamCode.OTHERS);

    private final TeamCode teamCode;

    AttendanceSubject(TeamCode teamCode) {
        this.teamCode = teamCode;
    }

    public TeamCode getTeamCode() {
        return teamCode;
    }
}
