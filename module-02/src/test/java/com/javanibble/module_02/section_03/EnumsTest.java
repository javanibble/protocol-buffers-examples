package com.javanibble.module_02.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.javanibble.payments.PaymentBatches;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.PaymentStatus;
import com.javanibble.payments.v1.Scheme;

/**
 * Module 2.3 lab – enums: names, numbers, aliases and values the code does not know.
 * <ul>
 *   <li>On the wire an enum is just its number; {@code getNumber()} and {@code forNumber()} convert.</li>
 *   <li>proto3 enums are <em>open</em>: an unknown number is kept, and reads as {@code UNRECOGNIZED}.</li>
 *   <li>{@code allow_alias} lets two names share a number; the first name wins when reading.</li>
 *   <li>{@code reserved} numbers and names can never be used again in this enum.</li>
 * </ul>
 * Always handle {@code UNRECOGNIZED} in a switch: a newer sender may use a value your code has never seen.
 */
class EnumsTest {

    @Test
    void namesAndNumbers() {
        assertEquals(2, PaymentStatus.PAYMENT_STATUS_SETTLED.getNumber());
        assertEquals(PaymentStatus.PAYMENT_STATUS_SETTLED, PaymentStatus.forNumber(2));
        assertNull(PaymentStatus.forNumber(99));                                   // unknown number: null
        assertEquals(PaymentStatus.PAYMENT_STATUS_SETTLED, PaymentStatus.valueOf("PAYMENT_STATUS_SETTLED"));
    }

    @Test
    void anUnknownNumberIsKept() throws Exception {
        Payment fromNewerSender = Payment.newBuilder().setStatusValue(7).build();   // 7 = a status added later

        Payment parsed = Payment.parseFrom(fromNewerSender.toByteArray());

        assertEquals(PaymentStatus.UNRECOGNIZED, parsed.getStatus());
        assertEquals(7, parsed.getStatusValue());                                  // the number survives
        assertEquals(7, Payment.parseFrom(parsed.toByteArray()).getStatusValue()); // and is sent on unchanged
    }

    @Test
    void unrecognizedCannotBeSet() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> Payment.newBuilder().setStatus(PaymentStatus.UNRECOGNIZED));

        assertEquals("Can't get the number of an unknown enum value.", e.getMessage());
    }

    @Test
    void anAliasIsTheSameConstant() {
        assertSame(Scheme.SCHEME_SEPA_CREDIT_TRANSFER, Scheme.SCHEME_SCT);   // a static field pointing at the same constant
        assertEquals(Scheme.SCHEME_SEPA_CREDIT_TRANSFER, Scheme.forNumber(1));

        Payment payment = Payment.newBuilder().setScheme(Scheme.SCHEME_SCT).build();
        assertEquals("SCHEME_SEPA_CREDIT_TRANSFER", payment.getScheme().name());  // the first name for 1
    }

    @Test
    void reservedNumbersAndNamesAreRecordedInTheSchema() {
        var descriptor = Scheme.getDescriptor();

        assertTrue(descriptor.isReservedNumber(3));
        assertTrue(descriptor.isReservedName("SCHEME_SWIFT"));
        assertNull(descriptor.findValueByNumber(3));
    }

    @Test
    void switchesMustHandleUnrecognized() {
        assertTrue(PaymentBatches.isFinal(PaymentStatus.PAYMENT_STATUS_SETTLED));
        assertFalse(PaymentBatches.isFinal(PaymentStatus.PAYMENT_STATUS_PENDING));
        assertFalse(PaymentBatches.isFinal(PaymentStatus.UNRECOGNIZED));          // without that case, no exhaustive switch
    }
}
