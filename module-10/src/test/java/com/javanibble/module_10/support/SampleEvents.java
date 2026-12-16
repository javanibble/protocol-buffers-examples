package com.javanibble.module_10.support;

import java.time.Instant;
import java.util.Currency;

import com.google.protobuf.Message;

import com.javanibble.events.EventEnvelopes;
import com.javanibble.events.PaymentInitiation;
import com.javanibble.events.v1.EventEnvelope;
import com.javanibble.events.v1.FraudRule;

/** Payments, envelopes and fraud rules for the Module 10 tests. */
public final class SampleEvents {

    public static final Instant NOW = Instant.parse("2026-03-01T09:30:00Z");

    private SampleEvents() {
    }

    /** P-1: 125.00 EUR from a Dutch to a German IBAN. */
    public static PaymentInitiation payment() {
        return new PaymentInitiation("P-1", "NL91ABNA0417164300", "DE89370400440532013000", 12_500,
                Currency.getInstance("EUR"));
    }

    /** The payload wrapped by "payments-service" at {@link #NOW}, with event id "evt-1". */
    public static EventEnvelope envelope(Message payload) {
        return EventEnvelopes.wrap("evt-1", "payments-service", NOW, payload);
    }

    /** A fraud rule with {@code levels} levels of rules nested below it. */
    public static FraudRule nestedRule(int levels) {
        FraudRule rule = FraudRule.newBuilder().setName("leaf").build();
        for (int i = 0; i < levels; i++) {
            rule = FraudRule.newBuilder().setName("level-" + i).addAllOf(rule).build();
        }
        return rule;
    }
}
