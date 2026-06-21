package com.reckless.bank.recklessbank.controller;

import com.reckless.bank.recklessbank.dto.*;
import com.reckless.bank.recklessbank.domain.Account;
import com.reckless.bank.recklessbank.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Thin controller: parses/validates HTTP input via DTOs, delegates all
 * actual logic to AccountService, maps results back to response DTOs.
 * No business rules or locking here - that all lives in the service layer.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping({"", "/create"})
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@Valid @RequestBody CreateAccountRequest request) {
        Account account = accountService.createAccount(request.ownerName(), request.initialBalance());
        return AccountResponse.from(account);
    }

    @GetMapping
    public List<AccountResponse> getAllAccounts() {
        return accountService.getAllAccounts().stream()
                .map(AccountResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public AccountResponse getAccount(@PathVariable String id) {
        return AccountResponse.from(accountService.getAccount(id));
    }

    @PostMapping("/{id}/deposit")
    public AccountResponse deposit(@PathVariable String id, @Valid @RequestBody AmountRequest request) {
        return AccountResponse.from(accountService.deposit(id, request.amount()));
    }

    @PostMapping("/{id}/withdraw")
    public AccountResponse withdraw(@PathVariable String id, @Valid @RequestBody AmountRequest request) {
        return AccountResponse.from(accountService.withdraw(id, request.amount()));
    }

    @PostMapping("/{id}/transfer")
    public AccountResponse transfer(@PathVariable String id, @Valid @RequestBody TransferRequest request) {
        return AccountResponse.from(accountService.transfer(id, request.toAccountId(), request.amount()));
    }

    @GetMapping("/{id}/transfers")
    public List<TransferResponse> getOutgoingTransfers(@PathVariable String id) {
        return accountService.getOutgoingTransfers(id).stream()
                .map(TransferResponse::from)
                .toList();
    }
}