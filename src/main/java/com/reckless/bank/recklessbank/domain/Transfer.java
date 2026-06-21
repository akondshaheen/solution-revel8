package com.reckless.bank.recklessbank.domain;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable record of a single outgoing transfer.
 * Immutable on purpose: once a transfer happened, it's history and must
 * never be mutated - that's also why a simple Java record fits well here.
 */
public record Transfer(String id,
                       String fromAccountId,
                       String toAccountId,
                       BigDecimal amount,
                       Instant timestamp) {
}
