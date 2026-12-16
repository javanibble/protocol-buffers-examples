package com.javanibble.module_09.section_02;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.TextFormat;

import com.javanibble.ledger.LedgerCodec;
import com.javanibble.ledger.proto2.ComplianceCheck;
import com.javanibble.ledger.proto2.LedgerEntry;
import com.javanibble.ledger.proto2.RegulatoryProto;
import com.javanibble.module_09.support.SampleEntries;

/**
 * Module 9.2 lab – extensions: fields that another file adds to a message.
 * <ul>
 *   <li>{@code extensions 100 to 199;} reserves numbers; {@code extend LedgerEntry} in another file uses them.</li>
 *   <li>Extensions are read and written with {@code getExtension} / {@code setExtension}, not with getters.</li>
 *   <li>A parser only sees an extension that its {@code ExtensionRegistry} knows; otherwise it is an unknown field.</li>
 *   <li>An extension declared inside a message is scoped to it ({@code ComplianceCheck.compliance}).</li>
 * </ul>
 * proto3 allows extensions only for custom options (Module 8.3); for new data, {@code Any} (Module 4.3) is the usual choice.
 */
class ExtensionsTest {

    private static final LedgerEntry TAXED = SampleEntries.minimal().toBuilder()
            .setExtension(RegulatoryProto.taxCode, "VAT-20")
            .build();

    @Test
    void setAndGetAnExtension() {
        assertTrue(TAXED.hasExtension(RegulatoryProto.taxCode));
        assertEquals("VAT-20", TAXED.getExtension(RegulatoryProto.taxCode));
        assertFalse(SampleEntries.minimal().hasExtension(RegulatoryProto.taxCode));
    }

    @Test
    void repeatedExtensions() {
        LedgerEntry entry = SampleEntries.minimal().toBuilder()
                .addExtension(RegulatoryProto.sanctionChecks, "OFAC")
                .addExtension(RegulatoryProto.sanctionChecks, "EU")
                .build();

        assertEquals(2, entry.getExtensionCount(RegulatoryProto.sanctionChecks));
        assertEquals("EU", entry.getExtension(RegulatoryProto.sanctionChecks, 1));
    }

    @Test
    void anExtensionCanBeAMessage() {
        LedgerEntry entry = SampleEntries.minimal().toBuilder()
                .setExtension(ComplianceCheck.compliance, ComplianceCheck.newBuilder().setCheckedBy("ops").setPassed(true).build())
                .build();

        assertEquals("ops", entry.getExtension(ComplianceCheck.compliance).getCheckedBy());   // scoped to ComplianceCheck
    }

    @Test
    void withoutARegistryExtensionsAreUnknownFields() throws Exception {
        LedgerEntry parsed = LedgerEntry.parseFrom(TAXED.toByteArray());           // no registry

        assertFalse(parsed.hasExtension(RegulatoryProto.taxCode));
        assertTrue(parsed.getUnknownFields().hasField(100));
        assertArrayEquals(TAXED.toByteArray(), parsed.toByteArray());               // still nothing is lost
    }

    @Test
    void theCodecParsesWithItsRegistry() throws Exception {
        LedgerEntry parsed = LedgerCodec.parse(TAXED.toByteArray());

        assertEquals(Optional.of("VAT-20"), LedgerCodec.taxCode(parsed));
        assertEquals(TAXED, parsed);
    }

    @Test
    void extensionsAreFieldsInTheDescriptor() {
        FieldDescriptor taxCode = RegulatoryProto.taxCode.getDescriptor();

        assertTrue(taxCode.isExtension());
        assertEquals(100, taxCode.getNumber());
        assertSame(LedgerEntry.getDescriptor(), taxCode.getContainingType());
        assertTrue(LedgerEntry.getDescriptor().isExtensionNumber(150));
        assertFalse(LedgerEntry.getDescriptor().isExtensionNumber(99));            // 99 could be a plain field
    }

    @Test
    void textFormatShowsExtensionsInBrackets() {
        String text = TextFormat.printer().emittingSingleLine(true).printToString(TAXED);

        assertEquals("id: \"E-1\" amount_cents: 100 [javanibble.ledger.proto2.tax_code]: \"VAT-20\"", text.trim());
    }
}
