package com.reckless.bank.recklessbank.dto;

import com.reckless.bank.recklessbank.domain.Account;

import java.math.BigDecimal;

public record AccountResponse(
        String id,
        String ownerName,
        BigDecimal balance
) {
    /** Factory method keeps the Account -> DTO mapping in one obvious place. */
    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getOwnerName(), account.getBalance());
    }
}
