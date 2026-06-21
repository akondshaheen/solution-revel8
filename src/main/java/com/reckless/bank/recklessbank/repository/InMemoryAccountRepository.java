package com.reckless.bank.recklessbank.repository;

import com.reckless.bank.recklessbank.domain.Account;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure-JDK in-memory store. Uses ConcurrentHashMap, which is part of
 * java.util.concurrent (the JDK itself, not a third-party library), so this
 * satisfies "no third party library should be used" for storage.
 *
 * Why ConcurrentHashMap and not a synchronized HashMap / Collections.synchronizedMap:
 *  - ConcurrentHashMap uses lock striping internally (splits the map into
 *    segments/bins, each independently lockable), so concurrent reads and
 *    writes to DIFFERENT keys don't block each other.
 *  - Collections.synchronizedMap wraps every single operation in one global
 *    lock - every account operation would serialize against every other
 *    account's operation, which kills throughput under concurrent load.
 *  - Since the bank explicitly cares about performance, ConcurrentHashMap is
 *    the correct default choice here, not a synchronized wrapper.
 */
@Repository
public class InMemoryAccountRepository implements AccountRepository {

    private final Map<String, Account> store = new ConcurrentHashMap<>();

    @Override
    public Account save(Account account) {
        store.put(account.getId(), account);
        return account;
    }

    @Override
    public Optional<Account> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Collection<Account> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public boolean existsById(String id) {
        return store.containsKey(id);
    }
}