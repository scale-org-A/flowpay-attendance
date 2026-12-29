package com.flowpay.flowpay.atendimento.controller;

import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceStatus;
import com.flowpay.flowpay.atendimento.domain.attendance.AttendanceSubject;
import com.flowpay.flowpay.atendimento.domain.team.TeamCode;
import com.flowpay.flowpay.atendimento.dto.attendance.AttendanceResponse;
import com.flowpay.flowpay.atendimento.dto.attendance.CreateAttendanceRequest;
import com.flowpay.flowpay.atendimento.dto.common.PageResponse;
import com.flowpay.flowpay.atendimento.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/attendances")
@Validated
@Tag(name = "Attendances", description = "Operations for FlowPay customer attendances")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    @Operation(summary = "Create and distribute an attendance")
    public ResponseEntity<AttendanceResponse> create(
            @Valid @RequestBody CreateAttendanceRequest request
    ) {
        AttendanceResponse response = attendanceService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Search attendances with filters and pagination")
    public ResponseEntity<PageResponse<AttendanceResponse>> search(
            @RequestParam(required = false) AttendanceStatus status,
            @RequestParam(required = false) TeamCode teamCode,
            @RequestParam(required = false) AttendanceSubject subject,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime createdFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime createdTo,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {
        return ResponseEntity.ok(attendanceService.search(
                status,
                teamCode,
                subject,
                agentId,
                createdFrom,
                createdTo,
                page,
                size,
                direction
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Find an attendance by id")
    public ResponseEntity<AttendanceResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(attendanceService.findById(id));
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Complete an attendance and redistribute the next waiting item")
    public ResponseEntity<AttendanceResponse> complete(@PathVariable Long id) {
        return ResponseEntity.ok(attendanceService.complete(id));
    }
}
