package com.javanibble.module_05.support;

import com.javanibble.transfers.v1.Reference;
import com.javanibble.transfers.v1.Transfer;

/** Ready-made transfers, so tests only spell out what they change. */
public final class SampleTransfers {

    public static final String FROM_IBAN = "NL91ABNA0417164300";
    public static final String TO_IBAN = "DE89370400440532013000";

    private SampleTransfers() {
    }

    /** Transfer {@code id} of 25.00 from Anna to Jan, with a reference and two fee codes. */
    public static Transfer transfer(long id) {
        return Transfer.newBuilder()
                .setId(id)
                .setFromIban(FROM_IBAN)
                .setToIban(TO_IBAN)
                .setAmountCents(2_500)
                .setBalanceDeltaCents(-2_500)
                .addFeeCodes(1)
                .addFeeCodes(2)
                .setReference(Reference.newBuilder().setEndToEndId("E2E-" + id).setRemittance("Rent"))
                .build();
    }
}
