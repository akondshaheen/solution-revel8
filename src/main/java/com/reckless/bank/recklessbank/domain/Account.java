package com.reckless.bank.recklessbank.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Core domain entity. Deliberately NOT a Lombok @Data class: balance must
 * only ever change through debit()/credit(), never via a generic setter,
 * so those mutation methods - and their locking - live here, not in the service.
 *
 * Money is represented with BigDecimal, never double/float: binary floating
 * point cannot represent most decimal fractions exactly (e.g. 0.1 + 0.2 !=
 * 0.3 in double), which is unacceptable for currency.
 */
public class Account {

    private final String id;
    private final String ownerName;
    private BigDecimal balance;
    private final CircularBuffer<Transfer> outgoingTransfers;

    public Account(String ownerName, BigDecimal initialBalance, int transferHistoryCapacity) {
        this.id = UUID.randomUUID().toString();
        this.ownerName = ownerName;
        this.balance = initialBalance;
        this.outgoingTransfers = new CircularBuffer<>(transferHistoryCapacity);
    }

    public String getId() {
        return id;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public synchronized BigDecimal getBalance() {
        return balance;
    }

    /**
     * Increases the balance. Synchronized on `this` so it can never interleave
     * with another debit/credit on the SAME account from another thread.
     * I used synchronized to ensure thread safety, because we have concurrent
     * operations modifying the balance. Without it, there's a risk of inconsistent or
     * lost updates if two threads act at once. So, this ensures each operation completes
     * fully before another starts, keeping the account balance accurate and safe.
     */
    public synchronized void credit(BigDecimal amount) {
        this.balance = this.balance.add(amount);
    }

    /**
     * Decreases the balance. Caller (service layer) is responsible for the
     * sufficient-funds check immediately before calling this, inside the
     * same synchronized block, so the check-then-act is atomic.
     */
    public synchronized void debit(BigDecimal amount) {
        this.balance = this.balance.subtract(amount);
    }

    public void recordOutgoingTransfer(Transfer transfer) {
        outgoingTransfers.add(transfer);
    }

    public List<Transfer> getLastOutgoingTransfers() {
        return outgoingTransfers.getAllNewestFirst();
    }
}