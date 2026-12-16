package com.javanibble.customers;

/** Thrown when a profile has no contact channel: its {@code contact} oneof is not set. */
public final class NoContactException extends RuntimeException {

    private final String customerId;

    public NoContactException(String customerId) {
        super("customer " + customerId + " has no contact channel");
        this.customerId = customerId;
    }

    public String customerId() {
        return customerId;
    }
}
