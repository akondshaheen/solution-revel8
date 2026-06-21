package com.reckless.bank.recklessbank.service;

import com.reckless.bank.recklessbank.exception.AccountNotFoundException;
import com.reckless.bank.recklessbank.exception.InsufficientFundsException;
import com.reckless.bank.recklessbank.exception.InvalidAmountException;
import com.reckless.bank.recklessbank.domain.Account;
import com.reckless.bank.recklessbank.repository.AccountRepository;
import com.reckless.bank.recklessbank.repository.InMemoryAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AccountServiceTest {

    private AccountService service;

    @BeforeEach
    void setUp() {
        AccountRepository repository = new InMemoryAccountRepository();
        service = new AccountService(repository, 50);
    }

    @Test
    void createAccount_storesAndReturnsAccountWithInitialBalance() {
        Account account = service.createAccount("Alice", new BigDecimal("100.00"));

        assertNotNull(account.getId());
        assertEquals("Alice", account.getOwnerName());
        assertEquals(0, new BigDecimal("100.00").compareTo(account.getBalance()));
    }

    @Test
    void getAccount_throwsWhenAccountDoesNotExist() {
        assertThrows(AccountNotFoundException.class, () -> service.getAccount("does-not-exist"));
    }

    @Test
    void deposit_increasesBalance() {
        Account account = service.createAccount("Bob", new BigDecimal("50.00"));

        service.deposit(account.getId(), new BigDecimal("25.00"));

        assertEquals(0, new BigDecimal("75.00").compareTo(service.getAccount(account.getId()).getBalance()));
    }

    @Test
    void deposit_rejectsZeroOrNegativeAmount() {
        Account account = service.createAccount("Bob", new BigDecimal("50.00"));

        assertThrows(InvalidAmountException.class, () -> service.deposit(account.getId(), BigDecimal.ZERO));
        assertThrows(InvalidAmountException.class, () -> service.deposit(account.getId(), new BigDecimal("-5.00")));
    }

    @Test
    void withdraw_decreasesBalanceWhenSufficientFunds() {
        Account account = service.createAccount("Carol", new BigDecimal("100.00"));

        service.withdraw(account.getId(), new BigDecimal("40.00"));

        assertEquals(0, new BigDecimal("60.00").compareTo(service.getAccount(account.getId()).getBalance()));
    }

    @Test
    void withdraw_throwsWhenInsufficientFunds() {
        Account account = service.createAccount("Carol", new BigDecimal("10.00"));

        assertThrows(InsufficientFundsException.class,
                () -> service.withdraw(account.getId(), new BigDecimal("11.00")));
        // balance must be unchanged after a rejected withdrawal
        assertEquals(0, new BigDecimal("10.00").compareTo(service.getAccount(account.getId()).getBalance()));
    }

    @Test
    void transfer_movesMoneyBetweenAccountsAndRecordsHistory() {
        Account from = service.createAccount("Dave", new BigDecimal("100.00"));
        Account to = service.createAccount("Erin", new BigDecimal("0.00"));

        service.transfer(from.getId(), to.getId(), new BigDecimal("30.00"));

        assertEquals(0, new BigDecimal("70.00").compareTo(service.getAccount(from.getId()).getBalance()));
        assertEquals(0, new BigDecimal("30.00").compareTo(service.getAccount(to.getId()).getBalance()));
        assertEquals(1, service.getOutgoingTransfers(from.getId()).size());
        assertEquals(0, service.getOutgoingTransfers(to.getId()).size());
    }

    @Test
    void transfer_rejectsSelfTransfer() {
        Account account = service.createAccount("Frank", new BigDecimal("100.00"));

        assertThrows(InvalidAmountException.class,
                () -> service.transfer(account.getId(), account.getId(), new BigDecimal("10.00")));
    }

    @Test
    void transfer_rejectsWhenInsufficientFunds() {
        Account from = service.createAccount("Gina", new BigDecimal("5.00"));
        Account to = service.createAccount("Hank", new BigDecimal("0.00"));

        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(from.getId(), to.getId(), new BigDecimal("10.00")));
    }

    @Test
    void transferHistory_keepsOnlyLastFiftyEntries() {
        AccountRepository repository = new InMemoryAccountRepository();
        // use a tiny capacity to make the boundary easy to test
        AccountService smallHistoryService = new AccountService(repository, 3);

        Account from = smallHistoryService.createAccount("Ivy", new BigDecimal("1000.00"));
        Account to = smallHistoryService.createAccount("Jack", new BigDecimal("0.00"));

        for (int i = 0; i < 5; i++) {
            smallHistoryService.transfer(from.getId(), to.getId(), new BigDecimal("1.00"));
        }

        assertEquals(3, smallHistoryService.getOutgoingTransfers(from.getId()).size());
    }

    @Test
    void concurrentWithdrawals_neverOverdrawTheAccount() throws InterruptedException {
        Account account = service.createAccount("Kim", new BigDecimal("100.00"));
        int threads = 50;
        BigDecimal withdrawAmount = new BigDecimal("10.00"); // 50 attempts x 10 >> balance of 100

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);
        AtomicInteger successCount = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    startGate.await();
                    try {
                        service.withdraw(account.getId(), withdrawAmount);
                        successCount.incrementAndGet();
                    } catch (InsufficientFundsException expected) {
                        // expected for the attempts that lose the race fairly
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startGate.countDown();
        doneLatch.await();
        pool.shutdown();

        BigDecimal finalBalance = service.getAccount(account.getId()).getBalance();
        assertTrue(finalBalance.compareTo(BigDecimal.ZERO) >= 0, "balance must never go negative");
        // exactly 10 of the 50 attempts should have succeeded (100 / 10 = 10)
        assertEquals(10, successCount.get());
        assertEquals(0, BigDecimal.ZERO.compareTo(finalBalance));
    }
}