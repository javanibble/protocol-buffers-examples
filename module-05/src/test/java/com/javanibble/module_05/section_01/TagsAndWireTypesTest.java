package com.javanibble.module_05.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.WireFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.module_05.support.SampleTransfers;
import com.javanibble.transfers.Hex;
import com.javanibble.transfers.WireInspector;
import com.javanibble.transfers.WireInspector.WireField;
import com.javanibble.transfers.WireInspector.WireType;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.1 lab – a message is a list of tag/value pairs.
 * <ul>
 *   <li>Each field starts with a tag: {@code (field_number << 3) | wire_type}, written as a varint.</li>
 *   <li>There are four wire types in proto3: VARINT (0), I64 (1), LEN (2) and I32 (5).</li>
 *   <li>Field names never travel; field numbers do. That is why numbers, not names, must never change.</li>
 *   <li>Fields 1 to 15 have a one-byte tag, so give them to the fields you send most.</li>
 * </ul>
 * Run any test and print {@code Hex.of(bytes)} to read the bytes yourself.
 */
class TagsAndWireTypesTest {

    @Test
    void theClassicExample() {
        Transfer transfer = Transfer.newBuilder().setId(150).build();

        // 08 = field 1, wire type 0 (VARINT); 96 01 = 150 as a varint (Section 2)
        assertEquals("08 96 01", Hex.of(transfer.toByteArray()));
    }

    @Test
    void aTagIsTheNumberShiftedPlusTheWireType() {
        assertEquals(0x08, 1 << 3 | WireFormat.WIRETYPE_VARINT);                // id:          field 1, VARINT
        assertEquals(0x12, 2 << 3 | WireFormat.WIRETYPE_LENGTH_DELIMITED);      // from_iban:   field 2, LEN
        assertEquals(0x31, 6 << 3 | WireFormat.WIRETYPE_FIXED64);               // sequence:    field 6, I64
        assertEquals(0x4D, 9 << 3 | WireFormat.WIRETYPE_FIXED32);               // branch_code: field 9, I32

        // and back again
        assertEquals(2, WireFormat.getTagFieldNumber(0x12));
        assertEquals(WireFormat.WIRETYPE_LENGTH_DELIMITED, WireFormat.getTagWireType(0x12));
    }

    @Test
    void eachFieldTypeMapsToAWireType() throws Exception {
        Transfer transfer = Transfer.newBuilder()
                .setId(7)                                        // int64   -> VARINT
                .setFromIban("NL91ABNA0417164300")               // string  -> LEN
                .setSequence(42)                                 // fixed64 -> I64
                .setBranchCode(1234)                             // fixed32 -> I32
                .build();

        List<WireField> fields = WireInspector.inspect(transfer.toByteArray());

        assertEquals(List.of(
                new WireField(1, WireType.VARINT, 7L),
                new WireField(2, WireType.LEN, transfer.getFromIbanBytes()),
                new WireField(6, WireType.I64, 42L),
                new WireField(9, WireType.I32, 1234L)), fields);
    }

    @Test
    void noNamesOnTheWire() throws Exception {
        byte[] bytes = SampleTransfers.transfer(1).toByteArray();

        // every field is known by its number alone
        assertEquals(List.of(1, 2, 3, 4, 5, 7, 8),
                WireInspector.inspect(bytes).stream().map(WireField::number).toList());
    }

    @Test
    void tagSizeGrowsWithTheFieldNumber() {
        assertEquals(1, CodedOutputStream.computeTagSize(15));
        assertEquals(2, CodedOutputStream.computeTagSize(16));
        assertEquals(5, CodedOutputStream.computeTagSize(536_870_911));     // 2^29 - 1, the highest field number
    }

    @Test
    void fieldsMayArriveInAnyOrder() throws Exception {
        byte[] reversed = Hex.parse("20 64 08 07");             // field 4 = 100, then field 1 = 7

        Transfer transfer = Transfer.parseFrom(reversed);

        assertEquals(7, transfer.getId());
        assertEquals(100, transfer.getAmountCents());
        assertEquals("08 07 20 64", Hex.of(transfer.toByteArray()));   // Java writes them in number order
    }
}
