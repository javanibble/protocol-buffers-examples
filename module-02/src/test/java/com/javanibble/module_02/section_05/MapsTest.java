package com.javanibble.module_02.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Map;

import com.google.protobuf.Descriptors.FieldDescriptor;
import org.junit.jupiter.api.Test;

import com.javanibble.module_02.support.SamplePayments;
import com.javanibble.payments.LimitExceededException;
import com.javanibble.payments.MoneyConverter;
import com.javanibble.payments.PaymentBatches;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.PaymentBatch;

/**
 * Module 2.5 lab – {@code map<K, V>} fields.
 * <ul>
 *   <li>The builder has {@code putX}, {@code putAllX}, {@code removeX} and {@code clearX}.</li>
 *   <li>The message has {@code getXMap()}, {@code containsX}, {@code getXOrDefault} and {@code getXOrThrow}.</li>
 *   <li>Keys are integers, bools or strings; values can be any type, including messages.</li>
 *   <li>On the wire a map is a repeated field of key/value entry messages.</li>
 * </ul>
 * Map order is not part of the contract: never depend on it, and don't compare serialized bytes of maps.
 */
class MapsTest {

    @Test
    void putAndRead() {
        Payment payment = Payment.newBuilder()
                .putMetadata("channel", "mobile")
                .putAllMetadata(Map.of("device", "ios", "app_version", "7.2"))
                .build();

        assertEquals(3, payment.getMetadataCount());
        assertTrue(payment.containsMetadata("channel"));
        assertEquals("mobile", payment.getMetadataOrThrow("channel"));
        assertEquals("unknown", payment.getMetadataOrDefault("country", "unknown"));
    }

    @Test
    void aMissingKeyWithOrThrow() {
        // IllegalArgumentException, not NoSuchElementException as java.util would throw
        assertThrows(IllegalArgumentException.class, () -> Payment.getDefaultInstance().getMetadataOrThrow("channel"));
    }

    @Test
    void theMapIsReadOnlyAndRejectsNull() {
        Payment payment = Payment.newBuilder().putMetadata("channel", "mobile").build();

        assertThrows(UnsupportedOperationException.class, () -> payment.getMetadataMap().put("x", "y"));
        assertThrows(NullPointerException.class, () -> Payment.newBuilder().putMetadata("channel", null));
    }

    @Test
    void putOverwritesAndRemoveDeletes() {
        Payment.Builder builder = Payment.newBuilder().putMetadata("channel", "mobile");

        builder.putMetadata("channel", "web");
        builder.removeMetadata("missing");                              // no error for a missing key

        assertEquals(Map.of("channel", "web"), builder.getMetadataMap());
    }

    @Test
    void insertionOrderDoesNotAffectEquality() {
        Payment a = Payment.newBuilder().putMetadata("a", "1").putMetadata("b", "2").build();
        Payment b = Payment.newBuilder().putMetadata("b", "2").putMetadata("a", "1").build();

        assertEquals(a, b);
    }

    @Test
    void aMapIsARepeatedFieldOfEntries() {
        FieldDescriptor field = Payment.getDescriptor().findFieldByName("metadata");

        assertTrue(field.isMapField());
        assertTrue(field.isRepeated());
        assertEquals("MetadataEntry", field.getMessageType().getName());   // generated: key = 1, value = 2
    }

    @Test
    void messageValuesHoldLimits() {
        PaymentBatch batch = PaymentBatch.newBuilder()
                .putCurrencyLimits("EUR", MoneyConverter.toProto(new BigDecimal("100.00"), "EUR"))
                .build();
        PaymentBatch withOne = PaymentBatches.add(batch, SamplePayments.eur("pay-1", "60.00"));

        var e = assertThrows(LimitExceededException.class,
                () -> PaymentBatches.add(withOne, SamplePayments.eur("pay-2", "50.00")));

        assertEquals(new BigDecimal("100.00"), e.limit());
        assertEquals(new BigDecimal("110.00"), e.attemptedTotal());
        assertEquals(1, withOne.getPaymentsCount());                    // nothing was added
    }

    @Test
    void aCurrencyWithoutALimitIsNotLimited() {
        PaymentBatch batch = PaymentBatch.newBuilder()
                .putCurrencyLimits("EUR", MoneyConverter.toProto(new BigDecimal("100.00"), "EUR"))
                .build();

        PaymentBatch result = PaymentBatches.add(batch, SamplePayments.payment("pay-1", "5000.00", "GBP"));

        assertFalse(result.containsCurrencyLimits("GBP"));
        assertEquals(1, result.getPaymentsCount());
    }
}
