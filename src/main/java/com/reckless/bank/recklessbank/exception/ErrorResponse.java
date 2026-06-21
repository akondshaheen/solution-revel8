package com.reckless.bank.recklessbank.exception;

import java.time.Instant;

/**
 * Consistent JSON shape for every error response, so the frontend (or any
 * client) can rely on { timestamp, status, error, message } regardless of
 * which exception was thrown.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message
) {
}
