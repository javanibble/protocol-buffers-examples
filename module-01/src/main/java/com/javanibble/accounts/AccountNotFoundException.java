package com.javanibble.accounts;

/** Thrown when no account is stored under an id. The id is kept so tests can assert on it. */
public final class AccountNotFoundException extends RuntimeException {

    private final String id;

    public AccountNotFoundException(String id) {
        super("no account with id " + id);
        this.id = id;
    }

    public String id() {
        return id;
    }
}
