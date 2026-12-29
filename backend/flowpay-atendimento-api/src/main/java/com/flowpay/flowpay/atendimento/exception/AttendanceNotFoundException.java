package com.flowpay.flowpay.atendimento.exception;

public class AttendanceNotFoundException extends RuntimeException {

    public AttendanceNotFoundException(Long id) {
        super("Attendance with id %d was not found".formatted(id));
    }
}
