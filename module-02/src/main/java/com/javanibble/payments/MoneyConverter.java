package com.javanibble.payments;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import com.javanibble.payments.v1.Money;

/**
 * Converts between {@link BigDecimal} and the protobuf {@link Money} message (units + nanos).
 * <p>
 * Protobuf has no decimal type, and {@code double} cannot hold 0.10 exactly. Splitting an amount into an
 * {@code int64} of whole units and an {@code int32} of nanos keeps it exact, which is what Module 2.1 contrasts with
 * {@code double}. The rules are strict on purpose, so the tests can show each one being enforced.
 */
public final class MoneyConverter {

    private static final BigDecimal NANOS_PER_UNIT = BigDecimal.valueOf(1_000_000_000L);
    private static final int MAX_NANOS = 999_999_999;

    private MoneyConverter() {
    }

    /** {@code 125.50 EUR} becomes {@code units: 125, nanos: 500000000}; {@code -1.25} becomes {@code -1, -250000000}. */
    public static Money toProto(BigDecimal amount, String currencyCode) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyCode, "currencyCode");
        if (amount.stripTrailingZeros().scale() > 9) {
            throw new IllegalArgumentException("more than 9 decimal places: " + amount);
        }
        BigDecimal units = amount.setScale(0, RoundingMode.DOWN);              // towards zero, so signs match
        BigDecimal nanos = amount.subtract(units).multiply(NANOS_PER_UNIT);
        return Money.newBuilder()
                .setCurrencyCode(currencyCode)
                .setUnits(units.longValueExact())
                .setNanos(nanos.intValueExact())
                .build();
    }

    /** The exact amount, at the smallest scale that holds it (at least 2). */
    public static BigDecimal toBigDecimal(Money money) {
        Objects.requireNonNull(money, "money");
        int nanos = money.getNanos();
        if (nanos < -MAX_NANOS || nanos > MAX_NANOS) {
            throw new IllegalArgumentException("nanos out of range: " + nanos);
        }
        if ((money.getUnits() > 0 && nanos < 0) || (money.getUnits() < 0 && nanos > 0)) {
            throw new IllegalArgumentException("units and nanos have different signs: " + money.getUnits() + ", " + nanos);
        }
        BigDecimal amount = BigDecimal.valueOf(money.getUnits())
                .add(BigDecimal.valueOf(nanos).divide(NANOS_PER_UNIT))
                .stripTrailingZeros();
        return amount.scale() < 2 ? amount.setScale(2) : amount;
    }
}
