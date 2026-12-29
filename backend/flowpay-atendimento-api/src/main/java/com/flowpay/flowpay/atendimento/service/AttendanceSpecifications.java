package com.flowpay.flowpay.atendimento.service;

import com.flowpay.flowpay.atendimento.domain.attendance.Attendance;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceSubject;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;

final class AttendanceSpecifications {

    private AttendanceSpecifications() {
    }

    static Specification<Attendance> withFilters(
            AttendanceStatus status,
            TeamCode teamCode,
            AttendanceSubject subject,
            Long agentId,
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo
    ) {
        Specification<Attendance> specification = (root, query, criteriaBuilder) ->
                criteriaBuilder.conjunction();

        if (status != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.<AttendanceStatus>get("status"), status));
        }
        if (teamCode != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("team").<TeamCode>get("code"), teamCode));
        }
        if (subject != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.<AttendanceSubject>get("subject"), subject));
        }
        if (agentId != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("agent").<Long>get("id"), agentId));
        }
        if (createdFrom != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.greaterThanOrEqualTo(root.<OffsetDateTime>get("createdAt"), createdFrom));
        }
        if (createdTo != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.lessThanOrEqualTo(root.<OffsetDateTime>get("createdAt"), createdTo));
        }

        return specification;
    }
}
