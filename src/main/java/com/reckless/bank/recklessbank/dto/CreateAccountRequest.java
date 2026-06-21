package com.reckless.bank.recklessbank.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request DTO, separate from the Account domain model on purpose:
 *  - Clients should never be able to set fields like `id` or `balance`
 *    directly on creation in a way that bypasses business rules.
 *  - It lets the API shape evolve independently from the internal model.
 */
public record CreateAccountRequest(

        @NotBlank(message = "must not be blank")
        String ownerName,

        @NotNull(message = "must not be null")
        @DecimalMin(value = "0.0", message = "must not be negative")
        BigDecimal initialBalance

) {
}
