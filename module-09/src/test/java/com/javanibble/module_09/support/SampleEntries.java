package com.javanibble.module_09.support;

import java.util.List;

import com.javanibble.ledger.proto2.EntrySide;
import com.javanibble.ledger.proto2.LedgerEntry;

/** proto2 ledger entries from the core-banking system. */
public final class SampleEntries {

    private SampleEntries() {
    }

    /** Only the two required fields: id "E-1" and 100 cents. */
    public static LedgerEntry minimal() {
        return LedgerEntry.newBuilder().setId("E-1").setAmountCents(100).build();
    }

    /** A salary credit with every field set, including codes 10, 20 and 30. */
    public static LedgerEntry salary() {
        return LedgerEntry.newBuilder()
                .setId("E-1001")
                .setAmountCents(250_000)
                .setCurrency("GBP")
                .setSide(EntrySide.CREDIT)
                .setMemo("Salary")
                .addTags("payroll")
                .addAllCodes(List.of(10, 20, 30))
                .setBatch(7)
                .build();
    }
}
