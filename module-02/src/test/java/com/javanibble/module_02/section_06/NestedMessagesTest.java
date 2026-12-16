package com.javanibble.module_02.section_06;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.javanibble.module_02.support.SamplePayments;
import com.javanibble.payments.PaymentBatches;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.PaymentBatch;

/**
 * Module 2.6 lab – message fields and nested message types.
 * <ul>
 *   <li>A message declared inside another becomes a nested class: {@code Payment.Party.Address}.</li>
 *   <li>Message fields have presence: {@code hasDebtor()} tells "not set" from "set but empty".</li>
 *   <li>An unset message field still returns a value: the type's default instance, never {@code null}.</li>
 *   <li>{@code getDebtorBuilder()} edits the nested message in place; {@code mergeDebtor()} merges into it.</li>
 * </ul>
 * Nest a type when it only makes sense inside its parent; give it its own top level when others reuse it.
 */
class NestedMessagesTest {

    @Test
    void nestedTypesAreNestedClasses() {
        assertEquals("javanibble.payments.v1.Payment.Party.Address", Payment.Party.Address.getDescriptor().getFullName());
        assertSame(Payment.Party.class, Payment.Party.Address.class.getEnclosingClass());
    }

    @Test
    void messageFieldsKnowIfTheyAreSet() {
        Payment unset = Payment.newBuilder().setId("pay-1").build();
        Payment setButEmpty = Payment.newBuilder().setDebtor(Payment.Party.getDefaultInstance()).build();

        assertFalse(unset.hasDebtor());
        assertTrue(setButEmpty.hasDebtor());                                       // unlike a string or a number
        assertEquals(Payment.Party.getDefaultInstance(), unset.getDebtor());      // still not null
    }

    @Test
    void setterAcceptsABuilder() {
        Payment payment = Payment.newBuilder()
                .setDebtor(Payment.Party.newBuilder().setName("Anna"))             // no .build() needed
                .build();

        assertEquals("Anna", payment.getDebtor().getName());
    }

    @Test
    void editANestedMessageInPlace() {
        Payment.Builder builder = SamplePayments.eur("pay-1", "10.00").toBuilder();

        builder.getDebtorBuilder().getAddressBuilder().setCity("Utrecht");         // creates the address on the way

        Payment payment = builder.build();
        assertEquals("Utrecht", payment.getDebtor().getAddress().getCity());
        assertEquals("Anna de Vries", payment.getDebtor().getName());             // the rest is untouched
    }

    @Test
    void mergeIntoANestedMessage() {
        Payment payment = SamplePayments.eur("pay-1", "10.00").toBuilder()
                .mergeCreditor(Payment.Party.newBuilder().setName("Jan de Boer").build())
                .build();

        assertEquals("Jan de Boer", payment.getCreditor().getName());
        assertEquals(SamplePayments.CREDITOR_IBAN, payment.getCreditor().getIban()); // kept: merge, not replace
    }

    @Test
    void clearRemovesTheWholeNestedMessage() {
        Payment payment = SamplePayments.eur("pay-1", "10.00").toBuilder().clearDebtor().build();

        assertFalse(payment.hasDebtor());
    }

    @Test
    void theBatchRuleUsesPresence() {
        Payment noAmount = SamplePayments.eur("pay-1", "10.00").toBuilder().clearAmount().build();

        var e = assertThrows(IllegalArgumentException.class,
                () -> PaymentBatches.add(PaymentBatch.getDefaultInstance(), noAmount));

        assertEquals("payment pay-1 has no amount", e.getMessage());
    }
}
