package com.javanibble.module_09.section_03;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.protobuf.DescriptorProtos.Edition;
import com.google.protobuf.UninitializedMessageException;

import com.javanibble.ledger.FeatureReport;
import com.javanibble.ledger.FieldFeatures;
import com.javanibble.ledger.editions.Channel;
import com.javanibble.ledger.editions.EntrySide;
import com.javanibble.ledger.editions.LedgerEntry;

/**
 * Module 9.3 lab – Edition 2023: one syntax, with features in place of proto2 and proto3 rules.
 * <ul>
 *   <li>{@code edition = "2023"} replaces {@code syntax}; each behaviour is a feature you can set per file, message, field or enum.</li>
 *   <li>{@code field_presence}: EXPLICIT (the default), IMPLICIT (proto3 style) or LEGACY_REQUIRED (proto2 {@code required}).</li>
 *   <li>{@code enum_type}: OPEN (the default) or CLOSED (proto2 style).</li>
 *   <li>{@code repeated_field_encoding}: PACKED (the default) or EXPANDED (proto2 style).</li>
 *   <li>Features resolve to the same descriptor answers as before: {@code isRequired}, {@code hasPresence}, {@code isPacked}, {@code isClosed}.</li>
 * </ul>
 * Set a feature only where you need a behaviour that differs from the edition's default.
 */
class Edition2023Test {

    private static final LedgerEntry MINIMAL = LedgerEntry.newBuilder().setId("E-1").setAmountCents(100).build();

    @Test
    void legacyRequiredActsLikeRequired() {
        var e = assertThrows(UninitializedMessageException.class, () -> LedgerEntry.newBuilder().build());

        assertEquals("Message missing required fields: id, amount_cents", e.getMessage());
    }

    @Test
    void explicitPresenceIsTheDefault() {
        LedgerEntry entry = MINIMAL.toBuilder().setBatch(0).build();

        assertTrue(entry.hasBatch());                                     // no "optional" keyword needed
        assertFalse(entry.hasMemo());
        assertEquals("EUR", entry.getCurrency());                         // [default = ...] works too
    }

    @Test
    void implicitPresenceDropsTheHasMethod() throws Exception {
        LedgerEntry entry = MINIMAL.toBuilder().setChannel(Channel.CHANNEL_UNSPECIFIED).build();

        assertThrows(NoSuchMethodException.class, () -> LedgerEntry.class.getMethod("hasChannel"));
        assertArrayEquals(MINIMAL.toByteArray(), entry.toByteArray());     // the zero value is not written
    }

    @Test
    void closedAndOpenEnums() throws Exception {
        byte[] bytes = append(MINIMAL.toByteArray(), 0x20, 7, 0x50, 7);   // side = 7 and channel = 7

        LedgerEntry entry = LedgerEntry.parseFrom(bytes);

        assertEquals(EntrySide.DEBIT, entry.getSide());                    // CLOSED: the default ...
        assertTrue(entry.getUnknownFields().hasField(4));                  // ... and 7 goes to unknown fields
        assertEquals(Channel.UNRECOGNIZED, entry.getChannel());            // OPEN: the field keeps 7
        assertEquals(7, entry.getChannelValue());
    }

    @Test
    void expandedKeepsTheProto2Encoding() {
        LedgerEntry entry = LedgerEntry.newBuilder().addAllCodes(List.of(10, 20, 30)).buildPartial();

        assertArrayEquals(new byte[] {0x38, 10, 0x38, 20, 0x38, 30}, entry.toByteArray());   // as in Module 9.1
    }

    @Test
    void featuresResolveToFieldBehaviour() {
        var features = FeatureReport.of(LedgerEntry.getDescriptor());

        assertEquals(new FieldFeatures(1, "id", true, true, false, false), features.get(1));
        assertEquals(new FieldFeatures(4, "side", false, true, false, true), features.get(4));
        assertEquals(new FieldFeatures(7, "codes", false, false, false, false), features.get(7));
        assertEquals(new FieldFeatures(10, "channel", false, false, false, false), features.get(10));
    }

    @Test
    void theFileRecordsItsEdition() {
        assertEquals(Edition.EDITION_2023, LedgerEntry.getDescriptor().getFile().toProto().getEdition());
        assertEquals("editions", LedgerEntry.getDescriptor().getFile().toProto().getSyntax());
    }

    private static byte[] append(byte[] bytes, int... extra) {
        byte[] out = new byte[bytes.length + extra.length];
        System.arraycopy(bytes, 0, out, 0, bytes.length);
        for (int i = 0; i < extra.length; i++) {
            out[bytes.length + i] = (byte) extra[i];
        }
        return out;
    }
}
