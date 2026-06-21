package com.reckless.bank.recklessbank.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(

        @NotBlank(message = "must not be blank")
        String toAccountId,

        @NotNull(message = "must not be null")
        @DecimalMin(value = "0.01", message = "must be greater than zero")
        BigDecimal amount

) {
}
