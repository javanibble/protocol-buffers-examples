package com.javanibble.payments;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import com.javanibble.payments.v1.Money;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.PaymentBatch;
import com.javanibble.payments.v1.PaymentStatus;

/**
 * Rules for payment batches, built on the repeated {@code payments} field and the {@code currency_limits} map.
 * <p>
 * {@link #add} shows the immutable way to grow a repeated field (Module 2.4) and reads a map entry with
 * {@code getCurrencyLimitsOrDefault} (Module 2.5). {@link #isFinal} has to handle {@code UNRECOGNIZED}, the extra
 * enum constant every generated proto3 enum has (Module 2.3).
 */
public final class PaymentBatches {

    private PaymentBatches() {
    }

    /** A copy of the batch with the payment appended; rejects a duplicate id or a total above the currency limit. */
    public static PaymentBatch add(PaymentBatch batch, Payment payment) {
        Objects.requireNonNull(batch, "batch");
        Objects.requireNonNull(payment, "payment");
        if (!payment.hasAmount()) {
            throw new IllegalArgumentException("payment " + payment.getId() + " has no amount");
        }
        for (Payment existing : batch.getPaymentsList()) {
            if (existing.getId().equals(payment.getId())) {
                throw new DuplicatePaymentException(payment.getId());
            }
        }
        String currency = payment.getAmount().getCurrencyCode();
        Money limit = batch.getCurrencyLimitsOrDefault(currency, null);       // no limit for this currency: null
        if (limit != null) {
            BigDecimal newTotal = totalsByCurrency(batch).getOrDefault(currency, BigDecimal.ZERO)
                    .add(MoneyConverter.toBigDecimal(payment.getAmount()));
            BigDecimal max = MoneyConverter.toBigDecimal(limit);
            if (newTotal.compareTo(max) > 0) {
                throw new LimitExceededException(currency, max, newTotal);
            }
        }
        return batch.toBuilder().addPayments(payment).build();
    }

    /** The sum of all payments per currency, sorted by currency code. */
    public static Map<String, BigDecimal> totalsByCurrency(PaymentBatch batch) {
        Map<String, BigDecimal> totals = new TreeMap<>();
        for (Payment payment : batch.getPaymentsList()) {
            totals.merge(payment.getAmount().getCurrencyCode(), MoneyConverter.toBigDecimal(payment.getAmount()),
                    BigDecimal::add);
        }
        return totals;
    }

    /** SETTLED and REJECTED are final; an unknown status from a newer sender is treated as not final. */
    public static boolean isFinal(PaymentStatus status) {
        return switch (status) {
            case PAYMENT_STATUS_SETTLED, PAYMENT_STATUS_REJECTED -> true;
            case PAYMENT_STATUS_UNSPECIFIED, PAYMENT_STATUS_PENDING -> false;
            case UNRECOGNIZED -> false;                         // a number this code was not compiled with
        };
    }
}
