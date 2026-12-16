package com.javanibble.module_09.section_01;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.UninitializedMessageException;

import com.javanibble.ledger.IncompleteEntryException;
import com.javanibble.ledger.LedgerCodec;
import com.javanibble.ledger.proto2.EntrySide;
import com.javanibble.ledger.proto2.LedgerEntry;
import com.javanibble.module_09.support.SampleEntries;

/**
 * Module 9.1 lab – proto2, the syntax that came before proto3.
 * <ul>
 *   <li>{@code required} fields are checked by {@code build()} and by every parser.</li>
 *   <li>{@code [default = ...]} gives a field its own default value.</li>
 *   <li>Every singular field has presence, so {@code hasX()} exists for all of them.</li>
 *   <li>Enums are closed: an unknown number is moved to the unknown fields.</li>
 *   <li>Repeated scalars are not packed: one tag per value.</li>
 * </ul>
 * Google's own advice is never to add a new {@code required} field: once a field is required, it can never be removed.
 */
class Proto2SyntaxTest {

    @Test
    void requiredFieldsMustBeSet() {
        var e = assertThrows(UninitializedMessageException.class, () -> LedgerEntry.newBuilder().setMemo("x").build());

        assertEquals("Message missing required fields: id, amount_cents", e.getMessage());
    }

    @Test
    void buildPartialSkipsTheCheck() {
        LedgerEntry partial = LedgerEntry.newBuilder().setMemo("x").buildPartial();

        assertFalse(partial.isInitialized());
        assertEquals(List.of("id", "amount_cents"), partial.findInitializationErrors());
    }

    @Test
    void parsersCheckRequiredFieldsToo() {
        byte[] bytes = LedgerEntry.newBuilder().setId("E-1").buildPartial().toByteArray();   // amount_cents missing

        var e = assertThrows(InvalidProtocolBufferException.class, () -> LedgerEntry.parseFrom(bytes));
        assertEquals("Message missing required fields: amount_cents", e.getMessage());

        var missing = assertThrows(IncompleteEntryException.class, () -> LedgerCodec.parse(bytes));
        assertEquals(List.of("amount_cents"), missing.missingFields());                  // the codec says which
    }

    @Test
    void customDefaults() {
        LedgerEntry entry = SampleEntries.minimal();

        assertEquals("EUR", entry.getCurrency());                         // [default = "EUR"] ...
        assertFalse(entry.hasCurrency());                                 // ... but not set
        assertEquals(EntrySide.DEBIT, entry.getSide());                   // [default = DEBIT], not the zero value
        assertEquals("", entry.getMemo());                                // no default given: the type's default
    }

    @Test
    void everySingularFieldHasPresence() {
        LedgerEntry zero = SampleEntries.minimal().toBuilder().setBatch(0).build();

        assertTrue(zero.hasBatch());                                       // 0 set on purpose is not "unset"
        assertTrue(zero.getSerializedSize() > SampleEntries.minimal().getSerializedSize());   // and it is written
    }

    @Test
    void closedEnumsMoveUnknownNumbersAside() throws Exception {
        byte[] bytes = withSide(SampleEntries.minimal().toByteArray(), 7);   // a side added in a newer schema

        LedgerEntry entry = LedgerEntry.parseFrom(bytes);

        assertFalse(entry.hasSide());
        assertEquals(EntrySide.DEBIT, entry.getSide());                      // the default, not "7"
        assertTrue(entry.getUnknownFields().hasField(4));                    // the 7 is kept here ...
        assertArrayEquals(bytes, entry.toByteArray());                       // ... and written back out
    }

    @Test
    void repeatedScalarsAreNotPacked() {
        LedgerEntry entry = LedgerEntry.newBuilder().addAllCodes(List.of(10, 20, 30)).buildPartial();

        // tag 0x38 (field 7, varint) before every value
        assertArrayEquals(new byte[] {0x38, 10, 0x38, 20, 0x38, 30}, entry.toByteArray());
    }

    private static byte[] withSide(byte[] bytes, int side) {
        byte[] out = new byte[bytes.length + 2];
        System.arraycopy(bytes, 0, out, 0, bytes.length);
        out[bytes.length] = 0x20;                                            // field 4, varint
        out[bytes.length + 1] = (byte) side;
        return out;
    }
}
