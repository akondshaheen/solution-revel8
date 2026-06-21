package com.reckless.bank.recklessbank.service;

import com.reckless.bank.recklessbank.exception.AccountNotFoundException;
import com.reckless.bank.recklessbank.exception.InsufficientFundsException;
import com.reckless.bank.recklessbank.exception.InvalidAmountException;
import com.reckless.bank.recklessbank.domain.Account;
import com.reckless.bank.recklessbank.domain.Transfer;
import com.reckless.bank.recklessbank.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * All business rules and concurrency control live here. Controllers stay
 * thin (HTTP concerns only); the repository stays dumb (storage only).
 *
 * CONCURRENCY STRATEGY - read this before touching debit/credit/transfer:
 *
 * Each Account instance is itself the lock object for operations on that
 * account (`synchronized (account) { ... }`). This gives per-account
 * granularity: two threads operating on two DIFFERENT accounts never block
 * each other, only operations on the SAME account serialize.
 *
 * For single-account operations (deposit, withdraw) this is straightforward:
 * lock the one account, check-then-act, unlock.
 *
 * For transfer(), TWO accounts are touched (debit source, credit target).
 * Locking them in an arbitrary order (e.g. always "from" first, "to" second)
 * creates a classic deadlock: Thread A transfers X->Y (locks X, waits for Y)
 * while Thread B simultaneously transfers Y->X (locks Y, waits for X) - both
 * threads wait forever. The fix is a GLOBAL CONSISTENT LOCK ORDER: always
 * acquire the lock on the account with the lower ID first, regardless of
 * which one is "from" and which is "to". That makes the deadlock cycle above
 * impossible, since both threads would now try to lock X first.
 */
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final int transferHistoryCapacity;

    public AccountService(
            AccountRepository accountRepository,
            @Value("${bank.transfer-history.max-size:50}") int transferHistoryCapacity
    ) {
        this.accountRepository = accountRepository;
        this.transferHistoryCapacity = transferHistoryCapacity;
    }

    public Account createAccount(String ownerName, BigDecimal initialBalance) {
        validateOwnerName(ownerName);
        validateInitialBalance(initialBalance);
        Account account = new Account(ownerName, initialBalance, transferHistoryCapacity);
        return accountRepository.save(account);
    }

    public Account getAccount(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    public Collection<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    public List<Transfer> getOutgoingTransfers(String accountId) {
        return getAccount(accountId).getLastOutgoingTransfers();
    }

    public Account deposit(String accountId, BigDecimal amount) {
        validatePositive(amount);
        Account account = getAccount(accountId);
        synchronized (account) {
            account.credit(amount);
        }
        return account;
    }

    public Account withdraw(String accountId, BigDecimal amount) {
        validatePositive(amount);
        Account account = getAccount(accountId);
        synchronized (account) {
            // Check-then-act MUST happen inside the same synchronized block as
            // the debit, otherwise two concurrent withdrawals could both pass
            // the balance check before either has debited - a classic
            // time-of-check-to-time-of-use (TOCTOU) race that overdraws the
            // account.
            requireSufficientFunds(account, amount);
            account.debit(amount);
        }
        return account;
    }

    public Account transfer(String fromAccountId, String toAccountId, BigDecimal amount) {
        validatePositive(amount);
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidAmountException("Cannot transfer to the same account");
        }

        Account from = getAccount(fromAccountId);
        Account to = getAccount(toAccountId);

        // Deadlock-avoidance: always lock in a consistent order, independent
        // of which account is "from" and which is "to".
        Account first = fromAccountId.compareTo(toAccountId) < 0 ? from : to;
        Account second = fromAccountId.compareTo(toAccountId) < 0 ? to : from;

        synchronized (first) {
            synchronized (second) {
                requireSufficientFunds(from, amount);
                from.debit(amount);
                to.credit(amount);
                from.recordOutgoingTransfer(new Transfer(
                        UUID.randomUUID().toString(),
                        fromAccountId,
                        toAccountId,
                        amount,
                        java.time.Instant.now()
                ));
            }
        }
        return from;
    }

    private void validatePositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero");
        }
    }

    private void validateInitialBalance(BigDecimal initialBalance) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidAmountException("Initial balance must be zero or greater");
        }
    }

    private void validateOwnerName(String ownerName) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidAmountException("Owner name must not be blank");
        }
    }

    private void requireSufficientFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(account.getId(), amount, account.getBalance());
        }
    }
}