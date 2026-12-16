package com.javanibble.module_06.section_06;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.protobuf.TextFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.SchemaDiff;
import com.javanibble.customers.SchemaDiff.Change;
import com.javanibble.customers.SchemaDiff.Kind;
import com.javanibble.customers.v2.Customer;
import com.javanibble.module_06.support.SampleCustomers;

/**
 * Module 6.6 lab – changes that break, and catching them before they ship.
 * <ul>
 *   <li>{@code int32} → {@code sint32}: same wire type, different encoding, so every value is misread.</li>
 *   <li>{@code string} → {@code int64}: different wire type, so the new reader never sees the old value.</li>
 *   <li>A rename is safe for binary but breaks the text format and JSON, which use names.</li>
 *   <li>None of these throws: the data is just wrong. A schema check in the build is the only safety net.</li>
 * </ul>
 * {@code SchemaDiff} compares descriptors the way {@code buf breaking} does; run such a check on every schema change.
 */
class BreakingChangesTest {

    @Test
    void int32ToSint32MisreadsEveryValue() throws Exception {
        Customer v2 = Customer.parseFrom(SampleCustomers.v1Anna().toByteArray());   // v1 wrote risk_score = 10

        assertEquals(5, v2.getRiskScore());                                         // ZigZag-decoded: 10 -> 5
    }

    @Test
    void aNewWireTypeHidesTheOldValue() throws Exception {
        Customer v2 = Customer.parseFrom(SampleCustomers.v1Anna().toByteArray());   // v1 wrote legacy_code = "ABC"

        assertEquals(0, v2.getLegacyCode());                                        // never seen ...
        assertTrue(v2.getUnknownFields().hasField(9));                              // ... parked as unknown (Module 5.7)
    }

    @Test
    void aRenameBreaksTheTextFormat() {
        String writtenByV1 = SampleCustomers.v1Anna().toBuilder().clear().setFullName("Anna").build().toString();

        var e = assertThrows(TextFormat.ParseException.class, () -> TextFormat.parse(writtenByV1, Customer.class));

        assertTrue(e.getMessage().contains("javanibble.customers.v2.Customer.full_name"));
    }

    @Test
    void theDiffListsEveryChange() {
        List<Change> changes = SchemaDiff.compare(
                com.javanibble.customers.v1.Customer.getDescriptor(), Customer.getDescriptor());

        assertEquals(List.of(
                new Change(2, Kind.RENAMED, true, "full_name -> display_name (breaks JSON and text format)"),
                new Change(3, Kind.TYPE_CHANGED, true, "loyalty_points: int32 -> int64"),
                new Change(5, Kind.RENAMED, true, "email -> emails (breaks JSON and text format)"),
                new Change(5, Kind.CARDINALITY_CHANGED, true, "emails: singular -> repeated"),
                new Change(6, Kind.TYPE_CHANGED, true, "branch: int32 -> uint32"),
                new Change(7, Kind.REMOVED_AND_RESERVED, true, "fax_number removed, number reserved"),
                new Change(8, Kind.TYPE_CHANGED, false, "risk_score: int32 -> sint32"),
                new Change(9, Kind.TYPE_CHANGED, false, "legacy_code: string -> int64"),
                new Change(10, Kind.ADDED, true, "preferred_language added"),
                new Change(11, Kind.ADDED, true, "address added"),
                new Change(12, Kind.TYPE_CHANGED, true, "tax_id: string -> bytes"),
                new Change(14, Kind.ADDED, true, "mobile added"),
                new Change(15, Kind.REMOVED_NOT_RESERVED, false, "nickname removed, number NOT reserved")),
                changes);
    }

    @Test
    void onlyTheBreakingOnes() {
        List<Integer> breaking = SchemaDiff.breaking(
                        com.javanibble.customers.v1.Customer.getDescriptor(), Customer.getDescriptor())
                .stream().map(Change::number).toList();

        assertEquals(List.of(8, 9, 15), breaking);
    }

    @Test
    void comparingASchemaWithItselfFindsNothing() {
        assertEquals(List.of(), SchemaDiff.compare(Customer.getDescriptor(), Customer.getDescriptor()));
    }
}
