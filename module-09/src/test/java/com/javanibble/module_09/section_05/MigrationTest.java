package com.javanibble.module_09.section_05;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.javanibble.ledger.FeatureReport;
import com.javanibble.ledger.IncompleteEntryException;
import com.javanibble.ledger.LedgerCodec;
import com.javanibble.ledger.LedgerMigration;
import com.javanibble.ledger.proto2.LedgerEntry;
import com.javanibble.ledger.proto2.RegulatoryProto;
import com.javanibble.module_09.support.SampleEntries;

/**
 * Module 9.5 lab – migrating proto2 to Editions, and why not to proto3.
 * <ul>
 *   <li>A proto2 file converted to Edition 2023 with the right features keeps the same bytes and the same API.</li>
 *   <li>{@link FeatureReport} shows the migration changed no behaviour: only the new field appears.</li>
 *   <li>Moving to proto3 instead loses {@code required}, presence, custom defaults and closed enums.</li>
 *   <li>Extensions the new type does not know travel as unknown fields.</li>
 * </ul>
 * {@code protoc}'s Prototiller tool does this conversion for you; check its result with a report like this one.
 */
class MigrationTest {

    @Test
    void proto2BytesReadAsEditions() throws Exception {
        LedgerEntry salary = SampleEntries.salary();

        var migrated = LedgerMigration.convert(salary, com.javanibble.ledger.editions.LedgerEntry.parser());

        assertEquals("E-1001", migrated.getId());
        assertEquals(com.javanibble.ledger.editions.EntrySide.CREDIT, migrated.getSide());
        assertEquals(List.of(10, 20, 30), migrated.getCodesList());
        assertArrayEquals(salary.toByteArray(), migrated.toByteArray());          // byte for byte
    }

    @Test
    void theEditionsSchemaChangesNoBehaviour() {
        assertEquals(List.of("channel: added"), FeatureReport.differences(
                LedgerEntry.getDescriptor(), com.javanibble.ledger.editions.LedgerEntry.getDescriptor()));
    }

    @Test
    void proto3ChangesALot() {
        assertEquals(List.of(
                        "id.required: true -> false",
                        "id.presence: true -> false",
                        "amount_cents.required: true -> false",
                        "amount_cents.presence: true -> false",
                        "currency.presence: true -> false",
                        "side.presence: true -> false",
                        "side.closedEnum: true -> false",
                        "codes.packed: false -> true",
                        "batch.presence: true -> false"),
                FeatureReport.differences(
                        LedgerEntry.getDescriptor(), com.javanibble.ledger.proto3.LedgerEntry.getDescriptor()));
    }

    @Test
    void proto3LosesTheCustomDefault() throws Exception {
        var proto3 = LedgerMigration.convert(SampleEntries.minimal(), com.javanibble.ledger.proto3.LedgerEntry.parser());

        assertEquals("EUR", SampleEntries.minimal().getCurrency());
        assertEquals("", proto3.getCurrency());                                   // the default lived in the schema
        assertEquals(com.javanibble.ledger.proto3.EntrySide.SIDE_UNKNOWN, proto3.getSide());   // not DEBIT
    }

    @Test
    void packedAndUnpackedBytesAreBothAccepted() throws Exception {
        var proto3 = LedgerMigration.convert(SampleEntries.salary(), com.javanibble.ledger.proto3.LedgerEntry.parser());

        assertNotEquals(SampleEntries.salary().getSerializedSize(), proto3.getSerializedSize());   // proto3 packs codes
        assertEquals(SampleEntries.salary(), LedgerMigration.convert(proto3, LedgerEntry.parser()));   // still readable
    }

    @Test
    void proto3CannotEnforceRequiredFields() {
        var empty = com.javanibble.ledger.proto3.LedgerEntry.newBuilder().setMemo("no id").build();   // fine in proto3

        var e = assertThrows(IncompleteEntryException.class, () -> LedgerMigration.convert(empty, LedgerEntry.parser()));

        assertEquals(List.of("id", "amount_cents"), e.missingFields());
    }

    @Test
    void extensionsTravelAsUnknownFields() throws Exception {
        LedgerEntry taxed = SampleEntries.minimal().toBuilder().setExtension(RegulatoryProto.taxCode, "VAT-20").build();

        var migrated = LedgerMigration.convert(taxed, com.javanibble.ledger.editions.LedgerEntry.parser());
        LedgerEntry back = LedgerMigration.convert(migrated, LedgerEntry.parser());

        assertTrue(migrated.getUnknownFields().hasField(100));                    // the editions type has no tax_code
        assertEquals(Optional.of("VAT-20"), LedgerCodec.taxCode(back));
    }
}
