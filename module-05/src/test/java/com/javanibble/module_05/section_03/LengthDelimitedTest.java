package com.javanibble.module_05.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.javanibble.transfers.Hex;
import com.javanibble.transfers.WireInspector;
import com.javanibble.transfers.WireInspector.WireField;
import com.javanibble.transfers.WireInspector.WireType;
import com.javanibble.transfers.v1.Reference;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.3 lab – LEN: strings, bytes, nested messages and packed lists.
 * <ul>
 *   <li>A LEN field is a tag, a varint length, then that many bytes.</li>
 *   <li>Strings, bytes, nested messages and packed repeated scalars all use LEN; only the schema tells them apart.</li>
 *   <li>A nested message's bytes are exactly that message serialized on its own.</li>
 *   <li>proto3 packs repeated scalars: one tag, one length, all the values. {@code [packed = false]} turns it off.</li>
 * </ul>
 * Parsers accept both packed and unpacked forms, so switching between them is a compatible change.
 */
class LengthDelimitedTest {

    @Test
    void aStringIsTagLengthBytes() {
        Transfer transfer = Transfer.newBuilder().setFromIban("NL91").build();

        // 12 = field 2, LEN; 04 = four bytes; 4e 4c 39 31 = "NL91" in UTF-8
        assertEquals("12 04 4e 4c 39 31", Hex.of(transfer.toByteArray()));
    }

    @Test
    void aNestedMessageIsItsOwnBytesInsideALen() throws Exception {
        Reference reference = Reference.newBuilder().setEndToEndId("E2E-1").build();
        Transfer transfer = Transfer.newBuilder().setReference(reference).build();

        WireField field = WireInspector.inspect(transfer.toByteArray()).getFirst();

        assertEquals(8, field.number());
        assertEquals(WireType.LEN, field.type());
        assertEquals(reference.toByteString(), field.asBytes());              // exactly Reference's own bytes
        assertEquals("42 07 0a 05 45 32 45 2d 31", Hex.of(transfer.toByteArray()));
    }

    @Test
    void repeatedScalarsArePacked() {
        Transfer transfer = Transfer.newBuilder().addAllFeeCodes(List.of(1, 2, 3)).build();

        // 3a = field 7, LEN; 03 = three bytes; 01 02 03 = the values
        assertEquals("3a 03 01 02 03", Hex.of(transfer.toByteArray()));
    }

    @Test
    void unpackedRepeatsTheTag() {
        Transfer transfer = Transfer.newBuilder().addAllLegacyCodes(List.of(1, 2, 3)).build();

        // 50 = field 10, VARINT, once per element
        assertEquals("50 01 50 02 50 03", Hex.of(transfer.toByteArray()));
    }

    @Test
    void aParserAcceptsBothForms() throws Exception {
        byte[] unpackedFeeCodes = Hex.parse("38 01 38 02 38 03");            // field 7 sent unpacked

        Transfer transfer = Transfer.parseFrom(unpackedFeeCodes);

        assertEquals(List.of(1, 2, 3), transfer.getFeeCodesList());
    }

    @Test
    void anEmptyListWritesNothing() {
        assertEquals(0, Transfer.newBuilder().addAllFeeCodes(List.of()).build().getSerializedSize());
    }

    @Test
    void theSameLenBytesFitSeveralSchemas() throws Exception {
        // A Reference with end_to_end_id "AB" is 0a 02 41 42; inside a Transfer as field 2 it reads as a string
        byte[] bytes = Hex.parse("12 04 0a 02 41 42");

        Transfer asTransfer = Transfer.parseFrom(bytes);

        assertEquals(4, asTransfer.getFromIban().length());                  // "\n\u0002AB": valid UTF-8, but not text
        assertEquals("AB", Reference.parseFrom(asTransfer.getFromIbanBytes()).getEndToEndId());
    }
}
