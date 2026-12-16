package com.javanibble.module_05.section_07;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.InvalidProtocolBufferException;
import org.junit.jupiter.api.Test;

import com.javanibble.module_05.support.SampleTransfers;
import com.javanibble.transfers.Hex;
import com.javanibble.transfers.v1.Reference;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.7 lab – what happens to damaged or mismatched bytes.
 * <ul>
 *   <li>Broken structure (bad lengths, endless varints, unknown wire types) throws {@code InvalidProtocolBufferException}.</li>
 *   <li>Well-formed bytes of another type parse without complaint into nonsense or unknown fields.</li>
 *   <li>A known field number with the wrong wire type is kept as an unknown field, not rejected.</li>
 * </ul>
 * Protobuf checks the framing, not the meaning: there is no type tag and no checksum. Add them yourself
 * (an {@code Any}, a version field, a hash) where it matters. {@link WireFormatFailuresDemoTest} shows the reports.
 */
class CorruptDataTest {

    @Test
    void aNegativeLength() {
        byte[] bytes = Hex.parse("12 ff ff ff ff 0f");       // field 2, LEN, length -1

        var e = assertThrows(InvalidProtocolBufferException.class, () -> Transfer.parseFrom(bytes));

        assertEquals("CodedInputStream encountered an embedded string or message which claimed to have "
                + "negative size.", e.getMessage());
    }

    @Test
    void aVarintThatNeverEnds() {
        byte[] bytes = Hex.parse("08 ff ff ff ff ff ff ff ff ff ff ff");   // eleven bytes with the "more" bit

        var e = assertThrows(InvalidProtocolBufferException.class, () -> Transfer.parseFrom(bytes));

        assertEquals("CodedInputStream encountered a malformed varint.", e.getMessage());
    }

    @Test
    void anInvalidWireType() {
        byte[] bytes = Hex.parse("0e 01");                    // field 1, wire type 6: does not exist

        var e = assertThrows(InvalidProtocolBufferException.class, () -> Transfer.parseFrom(bytes));

        assertEquals("Protocol message tag had invalid wire type.", e.getMessage());
    }

    @Test
    void anotherTypesBytesParseSilently() throws Exception {
        byte[] transferBytes = SampleTransfers.transfer(1).toByteArray();

        Reference nonsense = Reference.parseFrom(transferBytes);             // the wrong type, no exception

        assertEquals(SampleTransfers.FROM_IBAN, nonsense.getRemittance());  // field 2 happens to be a string in both
        assertTrue(nonsense.getUnknownFields().hasField(3));                 // the rest is kept as unknown
    }

    @Test
    void theWrongWireTypeForAKnownField() throws Exception {
        byte[] bytes = Hex.parse("0a 01 41");                 // field 1 (int64 id) sent as LEN "A"

        Transfer transfer = Transfer.parseFrom(bytes);

        assertEquals(0, transfer.getId());                    // not read as the id ...
        assertTrue(transfer.getUnknownFields().hasField(1));  // ... but kept as an unknown field
    }
}
