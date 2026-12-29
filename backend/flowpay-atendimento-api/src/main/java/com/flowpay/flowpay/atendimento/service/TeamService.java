package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.dto.team.TeamResponse;
import com.flowpay.flowpay.atendimento.repository.TeamRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TeamService {

    private final TeamRepository teamRepository;

    public TeamService(TeamRepository teamRepository) {
        this.teamRepository = teamRepository;
    }

    public List<TeamResponse> findAll() {
        return teamRepository.findAll(Sort.by(Sort.Order.asc("id")))
                .stream()
                .map(TeamResponse::from)
                .toList();
    }
}
