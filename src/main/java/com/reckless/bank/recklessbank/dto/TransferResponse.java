package com.reckless.bank.recklessbank.dto;

import com.reckless.bank.recklessbank.domain.Transfer;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferResponse(
        String id,
        String fromAccountId,
        String toAccountId,
        BigDecimal amount,
        Instant timestamp
) {
    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(
                transfer.id(),
                transfer.fromAccountId(),
                transfer.toAccountId(),
                transfer.amount(),
                transfer.timestamp()
        );
    }
}