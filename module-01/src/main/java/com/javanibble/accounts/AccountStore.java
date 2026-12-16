package com.javanibble.accounts;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.google.protobuf.InvalidProtocolBufferException;

import com.javanibble.accounts.v1.Account;
import com.javanibble.accounts.v1.AccountStatus;

/**
 * An in-memory account store that keeps every account as protobuf <em>bytes</em>, never as objects.
 * <p>
 * Storing bytes makes each test a real round trip: {@link #save} serializes with {@code toByteArray()} and
 * {@link #find} parses with {@code Account.parseFrom()} (Module 1.1). Because messages are immutable, {@link #deposit}
 * has to read, copy with {@code toBuilder()}, and save again (Module 1.2). A failed deposit throws before anything is
 * written, so the stored bytes stay as they were.
 */
public final class AccountStore {

    private final Map<String, byte[]> rows = new LinkedHashMap<>();

    /** Stores the account under its id and returns the number of bytes written. */
    public int save(Account account) {
        Objects.requireNonNull(account, "account");
        if (account.getId().isEmpty()) {
            throw new IllegalArgumentException("account id must not be empty");
        }
        byte[] bytes = account.toByteArray();
        rows.put(account.getId(), bytes);
        return bytes.length;
    }

    public Optional<Account> find(String id) {
        byte[] bytes = rows.get(id);
        if (bytes == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Account.parseFrom(bytes));
        } catch (InvalidProtocolBufferException e) {
            throw new IllegalStateException("stored bytes for " + id + " are not an Account", e);
        }
    }

    /** A copy of the stored bytes, so tests can look at the wire format. */
    public byte[] rawBytes(String id) {
        byte[] bytes = rows.get(id);
        if (bytes == null) {
            throw new AccountNotFoundException(id);
        }
        return bytes.clone();
    }

    /** Adds {@code cents} to the balance of an ACTIVE account and returns the new account. */
    public Account deposit(String id, long cents) {
        if (cents <= 0) {
            throw new IllegalArgumentException("deposit must be positive, was " + cents);
        }
        Account current = find(id).orElseThrow(() -> new AccountNotFoundException(id));
        if (current.getStatus() != AccountStatus.ACCOUNT_STATUS_ACTIVE) {
            throw new AccountNotActiveException(id, current.getStatus());
        }
        Account updated = current.toBuilder()
                .setBalanceCents(Math.addExact(current.getBalanceCents(), cents))
                .build();
        save(updated);
        return updated;
    }

    public int size() {
        return rows.size();
    }
}
