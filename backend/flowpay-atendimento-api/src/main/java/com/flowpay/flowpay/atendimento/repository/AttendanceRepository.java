package com.flowpay.flowpay.atendimento.repository;

import com.flowpay.flowpay.atendimento.domain.attendance.Attendance;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AttendanceRepository extends
        JpaRepository<Attendance, Long>,
        JpaSpecificationExecutor<Attendance> {

    long countByAgentIdAndStatus(Long agentId, AttendanceStatus status);

    long countByStatus(AttendanceStatus status);

    long countByTeamIdAndStatus(Long teamId, AttendanceStatus status);

    @Query(value = """
            SELECT AVG(EXTRACT(EPOCH FROM (assigned_at - created_at)))
            FROM attendances
            WHERE assigned_at IS NOT NULL
            """, nativeQuery = true)
    Double findAverageWaitingTimeSeconds();

    @Query(value = """
            SELECT AVG(EXTRACT(EPOCH FROM (completed_at - assigned_at)))
            FROM attendances
            WHERE completed_at IS NOT NULL
              AND assigned_at IS NOT NULL
            """, nativeQuery = true)
    Double findAverageHandlingTimeSeconds();

    @Query(value = """
            SELECT AVG(EXTRACT(EPOCH FROM (assigned_at - created_at)))
            FROM attendances
            WHERE team_id = :teamId
              AND assigned_at IS NOT NULL
            """, nativeQuery = true)
    Double findAverageWaitingTimeSecondsByTeamId(@Param("teamId") Long teamId);

    @Query(value = """
            SELECT AVG(EXTRACT(EPOCH FROM (completed_at - assigned_at)))
            FROM attendances
            WHERE team_id = :teamId
              AND completed_at IS NOT NULL
              AND assigned_at IS NOT NULL
            """, nativeQuery = true)
    Double findAverageHandlingTimeSecondsByTeamId(@Param("teamId") Long teamId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Attendance> findFirstByTeamIdAndStatusOrderByCreatedAtAscIdAsc(
            Long teamId,
            AttendanceStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT attendance
            FROM Attendance attendance
            WHERE attendance.id = :id
            """)
    Optional<Attendance> findByIdForUpdate(@Param("id") Long id);
}
