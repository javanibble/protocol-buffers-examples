package com.javanibble.module_10.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.javanibble.events.InvalidEventException;
import com.javanibble.events.PaymentInitiation;
import com.javanibble.events.PaymentMapper;
import com.javanibble.events.v1.PaymentInitiated;
import com.javanibble.module_10.support.SampleEvents;

/**
 * Module 10.1 lab – keep generated classes at the edge and map them to domain types.
 * <ul>
 *   <li>The domain uses a record with its own rules; the generated message is only for the wire.</li>
 *   <li>Outgoing mapping cannot fail: a valid record always makes a valid message.</li>
 *   <li>Incoming mapping is the boundary: proto3 accepts anything, so the mapper validates.</li>
 *   <li>A proto3 default ({@code ""}, {@code 0}) means "not sent", and must be treated as such.</li>
 *   <li>Report every violation at once, so a client can fix them all in one go.</li>
 * </ul>
 * Validate once, at the boundary; after that, the type system carries the proof.
 */
class DomainMappingTest {

    @Test
    void aRecordBecomesAMessage() {
        PaymentInitiated message = PaymentMapper.toProto(SampleEvents.payment());

        assertEquals("P-1", message.getPaymentId());
        assertEquals(12_500, message.getAmountCents());
        assertEquals("EUR", message.getCurrency());                    // Currency travels as its ISO code
    }

    @Test
    void andBackAgain() {
        PaymentInitiation payment = SampleEvents.payment();

        assertEquals(payment, PaymentMapper.fromProto(PaymentMapper.toProto(payment)));
    }

    @Test
    void anEmptyMessageBreaksEveryRule() {
        var e = assertThrows(InvalidEventException.class,
                () -> PaymentMapper.fromProto(PaymentInitiated.getDefaultInstance()));

        assertEquals(List.of(
                "payment_id is required",
                "debtor_iban is required",
                "creditor_iban is required",
                "amount_cents must be positive",
                "currency is not an ISO 4217 code: ''"), e.violations());
    }

    @Test
    void oneBrokenRule() {
        PaymentInitiated message = PaymentMapper.toProto(SampleEvents.payment()).toBuilder().setCurrency("EURO").build();

        var e = assertThrows(InvalidEventException.class, () -> PaymentMapper.fromProto(message));

        assertEquals("invalid event: currency is not an ISO 4217 code: 'EURO'", e.getMessage());
    }

    @Test
    void crossFieldRules() {
        PaymentInitiated message = PaymentMapper.toProto(SampleEvents.payment()).toBuilder()
                .setCreditorIban("NL91ABNA0417164300")                      // the debtor's own IBAN
                .build();

        var e = assertThrows(InvalidEventException.class, () -> PaymentMapper.fromProto(message));

        assertEquals(List.of("debtor_iban and creditor_iban must differ"), e.violations());
    }

    @Test
    void theRecordGuardsItsOwnRules() {
        var e = assertThrows(IllegalArgumentException.class, () -> new PaymentInitiation(
                "P-2", "NL91ABNA0417164300", "DE89370400440532013000", -1, Currency.getInstance("EUR")));

        assertEquals("amountCents must be positive: -1", e.getMessage());
    }

    @Test
    void theDomainTypeHasNoProtobufInIt() {
        List<String> types = Arrays.stream(PaymentInitiation.class.getRecordComponents())
                .map(RecordComponent::getType)
                .map(Class::getName)
                .toList();

        assertFalse(types.stream().anyMatch(name -> name.startsWith("com.google.protobuf")));
        assertEquals(List.of("java.lang.String", "java.lang.String", "java.lang.String", "long", "java.util.Currency"), types);
    }
}
