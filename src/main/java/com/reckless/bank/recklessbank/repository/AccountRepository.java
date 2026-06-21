package com.reckless.bank.recklessbank.repository;

import com.reckless.bank.recklessbank.domain.Account;

import java.util.Collection;
import java.util.Optional;

/**
 * Storage abstraction for accounts.
 *
 * This interface is the one deliberate "seam" in an otherwise simple layered
 * design: the service layer depends on this interface, not on the in-memory
 * implementation directly. That means swapping in a JPA-backed implementation
 * later is a drop-in change (one new @Repository class + a Spring profile),
 * with zero changes to AccountService. It's a small amount of indirection
 * that buys real flexibility, without going all the way to a full
 * hexagonal/ports-and-adapters structure, which would be overkill for an
 * app with a single inbound (REST) and single outbound (storage) adapter.
 */
public interface AccountRepository {

    Account save(Account account);

    Optional<Account> findById(String id);

    Collection<Account> findAll();

    boolean existsById(String id);
}
