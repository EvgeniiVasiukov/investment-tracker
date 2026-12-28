package com.investmenttracker.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ErrorResponse(
        @Schema(
                description = "Error message describing the failure",
                example = "All market data providers are unavailable"
        )
        String message,
        @Schema(
                description = "Local server timestamp when the error response was created",
                example = "2026-12-28T11:00:00Z"
        )
        LocalDateTime timeStamp
) {
}
