package com.flowpay.flowpay.atendimento.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ApiExceptionHandlerTest {

    @Test
    void shouldReturnSanitizedResponseForUnexpectedException() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-06-28T20:00:00Z"),
                ZoneOffset.UTC
        );
        ApiExceptionHandler handler = new ApiExceptionHandler(clock);
        MockHttpServletRequest request = new MockHttpServletRequest(
                "GET",
                "/api/unexpected"
        );

        var response = handler.handleUnexpectedException(
                new RuntimeException("sensitive internal detail"),
                request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertEquals("An unexpected error occurred", response.getBody().message());
        assertEquals("/api/unexpected", response.getBody().path());
        assertEquals(
                OffsetDateTime.parse("2026-06-28T20:00:00Z"),
                response.getBody().timestamp()
        );
        assertFalse(response.getBody().message().contains("sensitive"));
    }
}
