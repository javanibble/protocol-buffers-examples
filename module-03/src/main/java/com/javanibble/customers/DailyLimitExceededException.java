package com.javanibble.customers;

/** Thrown when a transfer is above the customer's effective daily limit. */
public final class DailyLimitExceededException extends RuntimeException {

    private final String customerId;
    private final long limitCents;
    private final long amountCents;

    public DailyLimitExceededException(String customerId, long limitCents, long amountCents) {
        super("customer " + customerId + " may transfer " + limitCents + " cents a day, not " + amountCents);
        this.customerId = customerId;
        this.limitCents = limitCents;
        this.amountCents = amountCents;
    }

    public String customerId() {
        return customerId;
    }

    public long limitCents() {
        return limitCents;
    }

    public long amountCents() {
        return amountCents;
    }
}
