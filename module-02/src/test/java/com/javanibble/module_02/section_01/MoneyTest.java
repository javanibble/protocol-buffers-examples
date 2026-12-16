package com.javanibble.module_02.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.javanibble.payments.MoneyConverter;
import com.javanibble.payments.v1.Money;

/**
 * Module 2.1 – exact money with two integers: {@code int64 units} and {@code int32 nanos}.
 * <ul>
 *   <li>Protobuf has no decimal type; {@code Money} is the pattern Google uses in {@code google.type.Money}.</li>
 *   <li>{@code 125.50} is {@code units: 125, nanos: 500000000}; for negatives both parts are negative.</li>
 *   <li>The schema cannot enforce the rules (range, matching signs), so {@code MoneyConverter} does.</li>
 * </ul>
 * Convert at the edge: {@code BigDecimal} in your code, {@code Money} on the wire.
 */
class MoneyTest {

    @ParameterizedTest
    @CsvSource({
        "125.50,     125,  500000000",
        "0.01,         0,   10000000",
        "-1.25,       -1, -250000000",
        "1000000,  1000000,          0"
    })
    void toProtoSplitsUnitsAndNanos(String amount, long units, int nanos) {
        Money money = MoneyConverter.toProto(new BigDecimal(amount), "EUR");

        assertEquals(units, money.getUnits());
        assertEquals(nanos, money.getNanos());
    }

    @Test
    void theRoundTripIsExact() {
        BigDecimal amount = new BigDecimal("0.30");

        Money money = MoneyConverter.toProto(amount, "EUR");

        assertEquals(amount, MoneyConverter.toBigDecimal(money));           // 0.30, not 0.30000000000000004
    }

    @Test
    void moreThanNineDecimalsIsRejected() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> MoneyConverter.toProto(new BigDecimal("0.0000000001"), "EUR"));

        assertEquals("more than 9 decimal places: 1E-10", e.getMessage());
    }

    @Test
    void theSchemaAcceptsMoneyThatMakesNoSense() {
        Money nonsense = Money.newBuilder().setCurrencyCode("EUR").setUnits(1).setNanos(-500_000_000).build();

        // protobuf built it without complaint; the converter refuses it
        var e = assertThrows(IllegalArgumentException.class, () -> MoneyConverter.toBigDecimal(nonsense));
        assertEquals("units and nanos have different signs: 1, -500000000", e.getMessage());
    }
}
