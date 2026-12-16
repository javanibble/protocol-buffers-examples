package com.javanibble.module_05.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.protobuf.CodedOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.javanibble.transfers.Hex;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.2 lab – varints and ZigZag.
 * <ul>
 *   <li>A varint stores 7 bits per byte, least significant group first; the top bit says "more bytes follow".</li>
 *   <li>So 0 to 127 take one byte, up to 16,383 two, and a full 64-bit value ten.</li>
 *   <li>{@code int32}/{@code int64} write a negative number as a huge unsigned one: always ten bytes.</li>
 *   <li>{@code sint32}/{@code sint64} first apply ZigZag: 0→0, -1→1, 1→2, -2→3, so small negatives stay small.</li>
 * </ul>
 * Pick {@code sint64} for fields that are often negative, and {@code int64} for ids and counts that never are.
 */
class VarintsAndZigZagTest {

    @ParameterizedTest
    @CsvSource({
        "0,                    1",
        "127,                  1",
        "128,                  2",
        "16383,                2",
        "16384,                3",
        "9223372036854775807,  9",
        "-1,                  10"
    })
    void varintSize(long value, int bytes) {
        assertEquals(bytes, CodedOutputStream.computeUInt64SizeNoTag(value));
    }

    @Test
    void threeHundredInTwoBytes() {
        Transfer transfer = Transfer.newBuilder().setAmountCents(300).build();

        // 300 = 0b10_0101100 -> low 7 bits 0101100 with the "more" bit: ac, then 0000010: 02
        assertEquals("20 ac 02", Hex.of(transfer.toByteArray()));
    }

    @Test
    void aNegativeInt64TakesTenBytes() {
        Transfer transfer = Transfer.newBuilder().setAmountCents(-1).build();

        assertEquals("20 ff ff ff ff ff ff ff ff ff 01", Hex.of(transfer.toByteArray()));
    }

    @ParameterizedTest
    @CsvSource({
        "0,  0",
        "-1, 1",
        "1,  2",
        "-2, 3",
        "2,  4"
    })
    void zigZagInterleavesSigns(long value, long encoded) {
        assertEquals(encoded, CodedOutputStream.encodeZigZag64(value));
    }

    @Test
    void aNegativeSint64StaysSmall() {
        Transfer transfer = Transfer.newBuilder().setBalanceDeltaCents(-1).build();

        assertEquals("28 01", Hex.of(transfer.toByteArray()));        // field 5, ZigZag(-1) = 1
    }

    @Test
    void theSameRefundInBothTypes() {
        int asInt64 = Transfer.newBuilder().setAmountCents(-2_500).build().getSerializedSize();
        int asSint64 = Transfer.newBuilder().setBalanceDeltaCents(-2_500).build().getSerializedSize();

        assertEquals(11, asInt64);
        assertEquals(3, asSint64);                                    // ZigZag(-2500) = 4999: two bytes
    }

    @Test
    void zigZagCostsAPositiveNumberABit() {
        // ZigZag doubles positive values, so a positive sint64 can need one byte more than int64
        assertEquals(1, CodedOutputStream.computeInt64SizeNoTag(64));
        assertEquals(2, CodedOutputStream.computeSInt64SizeNoTag(64));
    }
}
