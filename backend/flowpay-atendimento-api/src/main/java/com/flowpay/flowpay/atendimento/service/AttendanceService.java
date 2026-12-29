package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.domain.attendance.Attendance;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceSubject;
import com.flowpay.flowpay.atendimento.domain.team.Team;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import com.flowpay.flowpay.atendimento.dto.attendance.AttendanceResponse;
import com.flowpay.flowpay.atendimento.dto.attendance.CreateAttendanceRequest;
import com.flowpay.flowpay.atendimento.dto.common.PageResponse;
import com.flowpay.flowpay.atendimento.exception.AttendanceNotFoundException;
import com.flowpay.flowpay.atendimento.exception.TeamNotFoundException;
import com.flowpay.flowpay.atendimento.event.DashboardChangePublisher;
import com.flowpay.flowpay.atendimento.event.DashboardChangeReason;
import com.flowpay.flowpay.atendimento.repository.AttendanceRepository;
import com.flowpay.flowpay.atendimento.repository.TeamRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final TeamRepository teamRepository;
    private final AttendanceDistributionService distributionService;
    private final DashboardChangePublisher dashboardChangePublisher;
    private final Clock clock;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            TeamRepository teamRepository,
            AttendanceDistributionService distributionService,
            DashboardChangePublisher dashboardChangePublisher,
            Clock clock
    ) {
        this.attendanceRepository = attendanceRepository;
        this.teamRepository = teamRepository;
        this.distributionService = distributionService;
        this.dashboardChangePublisher = dashboardChangePublisher;
        this.clock = clock;
    }

    @Transactional
    public AttendanceResponse create(CreateAttendanceRequest request) {
        Team team = teamRepository.findByCode(request.subject().getTeamCode())
                .orElseThrow(() -> new TeamNotFoundException(request.subject().getTeamCode()));

        OffsetDateTime now = OffsetDateTime.now(clock);
        Attendance attendance = Attendance.waiting(
                request.customerName(),
                request.subject(),
                request.description(),
                team,
                now
        );

        Attendance savedAttendance = attendanceRepository.save(attendance);
        distributionService.distributeWaitingAttendances(team, now);
        dashboardChangePublisher.publish(DashboardChangeReason.ATTENDANCE_CREATED);

        return AttendanceResponse.from(savedAttendance);
    }

    public PageResponse<AttendanceResponse> search(
            AttendanceStatus status,
            TeamCode teamCode,
            AttendanceSubject subject,
            Long agentId,
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo,
            int page,
            int size,
            Sort.Direction direction
    ) {
        validatePeriod(createdFrom, createdTo);

        Sort sort = Sort.by(
                new Sort.Order(direction, "createdAt"),
                new Sort.Order(direction, "id")
        );
        PageRequest pageRequest = PageRequest.of(page, size, sort);
        Page<Attendance> result = attendanceRepository.findAll(
                AttendanceSpecifications.withFilters(
                        status,
                        teamCode,
                        subject,
                        agentId,
                        createdFrom,
                        createdTo
                ),
                pageRequest
        );

        return PageResponse.from(result, AttendanceResponse::from);
    }

    public List<AttendanceResponse> findAll() {
        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id")
        );

        return attendanceRepository.findAll(sort)
                .stream()
                .map(AttendanceResponse::from)
                .toList();
    }

    public AttendanceResponse findById(Long id) {
        return AttendanceResponse.from(findAttendance(id));
    }

    @Transactional
    public AttendanceResponse complete(Long id) {
        Attendance attendance = attendanceRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AttendanceNotFoundException(id));
        OffsetDateTime now = OffsetDateTime.now(clock);

        attendance.completeAt(now);
        distributionService.distributeWaitingAttendances(attendance.getTeam(), now);
        dashboardChangePublisher.publish(DashboardChangeReason.ATTENDANCE_COMPLETED);

        return AttendanceResponse.from(attendance);
    }

    private Attendance findAttendance(Long id) {
        return attendanceRepository.findById(id)
                .orElseThrow(() -> new AttendanceNotFoundException(id));
    }

    private static void validatePeriod(
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo
    ) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new IllegalArgumentException("createdFrom must be before or equal to createdTo");
        }
    }
}
