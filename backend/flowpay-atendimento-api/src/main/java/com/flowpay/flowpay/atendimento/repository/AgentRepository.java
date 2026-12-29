package com.flowpay.flowpay.atendimento.repository;

import com.flowpay.flowpay.atendimento.domain.agent.Agent;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.projection.AgentLoadProjection;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    long countByActiveTrue();

    long countByTeamIdAndActiveTrue(Long teamId);

    @Query("""
            SELECT agent.id AS id,
                   agent.name AS name,
                   agent.active AS active,
                   team.code AS teamCode,
                   COUNT(attendance.id) AS activeAttendances
            FROM Agent agent
            JOIN agent.team team
            LEFT JOIN Attendance attendance
                   ON attendance.agent = agent
                  AND attendance.status = :status
            GROUP BY agent.id, agent.name, agent.active, team.code
            ORDER BY team.code ASC, agent.name ASC, agent.id ASC
            """)
    List<AgentLoadProjection> findAgentLoads(@Param("status") AttendanceStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT agent
            FROM Agent agent
            WHERE agent.team.id = :teamId
              AND agent.active = true
            ORDER BY agent.id ASC
            """)
    List<Agent> findActiveByTeamIdForUpdate(@Param("teamId") Long teamId);
}
