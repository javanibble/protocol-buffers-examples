package com.javanibble.accounts;

import com.javanibble.accounts.v1.AccountStatus;

/** Thrown when money is moved on an account that is not ACTIVE. */
public final class AccountNotActiveException extends RuntimeException {

    private final String id;
    private final AccountStatus status;

    public AccountNotActiveException(String id, AccountStatus status) {
        super("account " + id + " is " + status);
        this.id = id;
        this.status = status;
    }

    public String id() {
        return id;
    }

    public AccountStatus status() {
        return status;
    }
}
