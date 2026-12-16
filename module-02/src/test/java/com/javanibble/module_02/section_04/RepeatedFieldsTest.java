package com.javanibble.module_02.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.javanibble.module_02.support.SamplePayments;
import com.javanibble.payments.DuplicatePaymentException;
import com.javanibble.payments.PaymentBatches;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.PaymentBatch;

/**
 * Module 2.4 lab – repeated fields are ordered lists.
 * <ul>
 *   <li>The builder has {@code addX}, {@code addAllX}, {@code setX(index, ...)}, {@code removeX(index)} and {@code clearX}.</li>
 *   <li>The message has {@code getXList()}, {@code getXCount()} and {@code getX(index)}; the list is read-only.</li>
 *   <li>{@code addXBuilder()} appends an element and returns its builder, to fill it in place.</li>
 * </ul>
 * Order is kept on the wire, so a repeated field is a list. For a set or a lookup table use a map (Module 2.5).
 */
class RepeatedFieldsTest {

    @Test
    void addAndRead() {
        PaymentBatch batch = PaymentBatch.newBuilder()
                .setBatchId("batch-1")
                .addPayments(SamplePayments.eur("pay-1", "10.00"))
                .addAllPayments(List.of(SamplePayments.eur("pay-2", "20.00"), SamplePayments.eur("pay-3", "30.00")))
                .build();

        assertEquals(3, batch.getPaymentsCount());
        assertEquals("pay-2", batch.getPayments(1).getId());
        assertEquals(List.of("pay-1", "pay-2", "pay-3"),
                batch.getPaymentsList().stream().map(Payment::getId).toList());     // order is kept
    }

    @Test
    void theListIsReadOnly() {
        PaymentBatch batch = PaymentBatch.newBuilder().addPayments(SamplePayments.eur("pay-1", "10.00")).build();

        assertThrows(UnsupportedOperationException.class, () -> batch.getPaymentsList().clear());
    }

    @Test
    void replaceAndRemoveByIndex() {
        PaymentBatch.Builder builder = PaymentBatch.newBuilder()
                .addPayments(SamplePayments.eur("pay-1", "10.00"))
                .addPayments(SamplePayments.eur("pay-2", "20.00"));

        builder.setPayments(0, SamplePayments.eur("pay-9", "90.00"));
        builder.removePayments(1);

        assertEquals(List.of("pay-9"), builder.getPaymentsList().stream().map(Payment::getId).toList());
    }

    @Test
    void addAnElementAndFillItIn() {
        PaymentBatch.Builder builder = PaymentBatch.newBuilder();

        builder.addPaymentsBuilder().setId("pay-1");                  // appended first, filled in afterwards

        assertEquals("pay-1", builder.build().getPayments(0).getId());
    }

    @Test
    void addingToABatchReturnsANewBatch() {
        PaymentBatch empty = PaymentBatch.newBuilder().setBatchId("batch-1").build();

        PaymentBatch one = PaymentBatches.add(empty, SamplePayments.eur("pay-1", "10.00"));

        assertEquals(1, one.getPaymentsCount());
        assertEquals(0, empty.getPaymentsCount());
    }

    @Test
    void aDuplicateIdIsRejectedAndTheBatchStaysTheSame() {
        PaymentBatch batch = PaymentBatches.add(PaymentBatch.getDefaultInstance(), SamplePayments.eur("pay-1", "10.00"));

        var e = assertThrows(DuplicatePaymentException.class,
                () -> PaymentBatches.add(batch, SamplePayments.eur("pay-1", "99.00")));

        assertEquals("pay-1", e.paymentId());
        assertEquals(1, batch.getPaymentsCount());
    }

    @Test
    void totalsPerCurrency() {
        PaymentBatch batch = PaymentBatch.newBuilder()
                .addPayments(SamplePayments.eur("pay-1", "10.10"))
                .addPayments(SamplePayments.eur("pay-2", "0.20"))
                .addPayments(SamplePayments.payment("pay-3", "5.00", "GBP"))
                .build();

        assertEquals(Map.of("EUR", new BigDecimal("10.30"), "GBP", new BigDecimal("5.00")),
                PaymentBatches.totalsByCurrency(batch));
    }
}
