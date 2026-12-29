package com.flowpay.flowpay.atendimento.repository;

import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByCode(TeamCode code);
}
