package com.javanibble.module_02.support;

import java.math.BigDecimal;

import com.javanibble.payments.MoneyConverter;
import com.javanibble.payments.v1.Payment;
import com.javanibble.payments.v1.PaymentStatus;
import com.javanibble.payments.v1.Scheme;

/** Valid payments, so tests only spell out what they change. */
public final class SamplePayments {

    public static final String DEBTOR_IBAN = "NL91ABNA0417164300";
    public static final String CREDITOR_IBAN = "DE89370400440532013000";

    private SamplePayments() {
    }

    /** A PENDING SEPA payment from Anna to Jan, for the given amount. */
    public static Payment payment(String id, String amount, String currency) {
        return Payment.newBuilder()
                .setId(id)
                .setAmount(MoneyConverter.toProto(new BigDecimal(amount), currency))
                .setDebtor(Payment.Party.newBuilder().setName("Anna de Vries").setIban(DEBTOR_IBAN))
                .setCreditor(Payment.Party.newBuilder().setName("Jan Jansen").setIban(CREDITOR_IBAN))
                .setStatus(PaymentStatus.PAYMENT_STATUS_PENDING)
                .setScheme(Scheme.SCHEME_SEPA_CREDIT_TRANSFER)
                .setRemittanceInfo("Invoice 2026-001")
                .build();
    }

    /** {@code payment(id, amount, "EUR")}. */
    public static Payment eur(String id, String amount) {
        return payment(id, amount, "EUR");
    }
}
