package com.javanibble.payments;

/** Thrown when a batch already holds a payment with the same id. */
public final class DuplicatePaymentException extends RuntimeException {

    private final String paymentId;

    public DuplicatePaymentException(String paymentId) {
        super("batch already holds payment " + paymentId);
        this.paymentId = paymentId;
    }

    public String paymentId() {
        return paymentId;
    }
}
