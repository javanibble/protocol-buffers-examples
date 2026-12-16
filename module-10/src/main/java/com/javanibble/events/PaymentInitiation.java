package com.javanibble.events;

import java.util.Currency;
import java.util.Objects;

/**
 * A payment as the payments service thinks of it: plain Java, with no protobuf types (Module 10.1).
 * <p>
 * The record guards its own invariants, so a value that exists is valid. The generated {@code PaymentInitiated}
 * message stays at the edge, in {@link PaymentMapper}, and can change without touching the code that uses this type.
 */
public record PaymentInitiation(String paymentId, String debtorIban, String creditorIban, long amountCents,
                                Currency currency) {

    public PaymentInitiation {
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(debtorIban, "debtorIban");
        Objects.requireNonNull(creditorIban, "creditorIban");
        Objects.requireNonNull(currency, "currency");
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive: " + amountCents);
        }
        if (debtorIban.equals(creditorIban)) {
            throw new IllegalArgumentException("debtor and creditor must differ");
        }
    }
}
