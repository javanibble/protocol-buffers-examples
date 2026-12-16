package com.javanibble.payments;

import java.math.BigDecimal;

/** Thrown when adding a payment would take a batch over its limit for a currency. */
public final class LimitExceededException extends RuntimeException {

    private final String currency;
    private final BigDecimal limit;
    private final BigDecimal attemptedTotal;

    public LimitExceededException(String currency, BigDecimal limit, BigDecimal attemptedTotal) {
        super("limit for " + currency + " is " + limit + ", the batch would hold " + attemptedTotal);
        this.currency = currency;
        this.limit = limit;
        this.attemptedTotal = attemptedTotal;
    }

    public String currency() {
        return currency;
    }

    public BigDecimal limit() {
        return limit;
    }

    public BigDecimal attemptedTotal() {
        return attemptedTotal;
    }
}
