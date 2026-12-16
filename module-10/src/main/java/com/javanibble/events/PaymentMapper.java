package com.javanibble.events;

import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

import com.javanibble.events.v1.PaymentInitiated;

/**
 * Maps between the domain record {@link PaymentInitiation} and the wire message {@code PaymentInitiated} (Module 10.1).
 * <p>
 * Going out is easy: a valid record always makes a valid message. Coming in is where the work is, because a proto3
 * message accepts anything. A missing string is {@code ""} and a missing number is {@code 0}, so the mapper treats
 * those defaults as "not sent", checks every rule, and reports all violations at once.
 */
public final class PaymentMapper {

    private PaymentMapper() {
    }

    public static PaymentInitiated toProto(PaymentInitiation payment) {
        Objects.requireNonNull(payment, "payment");
        return PaymentInitiated.newBuilder()
                .setPaymentId(payment.paymentId())
                .setDebtorIban(payment.debtorIban())
                .setCreditorIban(payment.creditorIban())
                .setAmountCents(payment.amountCents())
                .setCurrency(payment.currency().getCurrencyCode())
                .build();
    }

    /** The domain record, or {@link InvalidEventException} listing every broken rule. */
    public static PaymentInitiation fromProto(PaymentInitiated message) {
        Objects.requireNonNull(message, "message");
        List<String> violations = new ArrayList<>();
        if (message.getPaymentId().isBlank()) {
            violations.add("payment_id is required");
        }
        if (message.getDebtorIban().isBlank()) {
            violations.add("debtor_iban is required");
        }
        if (message.getCreditorIban().isBlank()) {
            violations.add("creditor_iban is required");
        }
        if (!message.getDebtorIban().isBlank() && message.getDebtorIban().equals(message.getCreditorIban())) {
            violations.add("debtor_iban and creditor_iban must differ");
        }
        if (message.getAmountCents() <= 0) {
            violations.add("amount_cents must be positive");
        }
        Currency currency = currency(message.getCurrency(), violations);
        if (!violations.isEmpty()) {
            throw new InvalidEventException(violations);
        }
        return new PaymentInitiation(message.getPaymentId(), message.getDebtorIban(), message.getCreditorIban(),
                message.getAmountCents(), currency);
    }

    private static Currency currency(String code, List<String> violations) {
        try {
            return Currency.getInstance(code);
        } catch (IllegalArgumentException e) {
            violations.add("currency is not an ISO 4217 code: '" + code + "'");
            return null;
        }
    }
}
