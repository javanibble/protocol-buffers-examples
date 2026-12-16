package com.javanibble.module_02.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.javanibble.payments.v1.Scalars;

/**
 * Module 2.1 lab – the numeric scalar types and how they map to Java.
 * <ul>
 *   <li>{@code int32/sint32/sfixed32} → {@code int}; {@code int64/sint64/sfixed64} → {@code long}.</li>
 *   <li>{@code uint32/fixed32} and {@code uint64/fixed64} also map to {@code int}/{@code long}: Java has no unsigned types,
 *       so the top bit shows up as a minus sign.</li>
 *   <li>{@code float}/{@code double} are IEEE 754, so they cannot hold most decimal fractions exactly.</li>
 *   <li>The types differ in how they are encoded, which changes the size on the wire.</li>
 * </ul>
 * Rule of thumb: {@code int64} for ids and counters, {@code sint64} if values are often negative, never {@code double} for money.
 */
class NumericTypesTest {

    @Test
    void signedTypesHoldTheFullJavaRange() {
        Scalars scalars = Scalars.newBuilder()
                .setInt32Value(Integer.MIN_VALUE)
                .setInt64Value(Long.MAX_VALUE)
                .build();

        assertEquals(Integer.MIN_VALUE, scalars.getInt32Value());
        assertEquals(Long.MAX_VALUE, scalars.getInt64Value());
    }

    @Test
    void unsignedTypesUseJavaSignedTypes() {
        Scalars scalars = Scalars.newBuilder()
                .setUint32Value(-1)                                  // all 32 bits set
                .setUint64Value(-1L)                                 // all 64 bits set
                .build();

        assertEquals(-1, scalars.getUint32Value());                                       // how Java sees it
        assertEquals("4294967295", Integer.toUnsignedString(scalars.getUint32Value()));    // what it means
        assertEquals("18446744073709551615", Long.toUnsignedString(scalars.getUint64Value()));
    }

    @Test
    void floatIsLessPreciseThanDouble() {
        Scalars scalars = Scalars.newBuilder().setFloatValue(0.1f).setDoubleValue(0.1).build();

        assertNotEquals(0.1, scalars.getFloatValue());                   // 0.1f widened to double is 0.10000000149...
        assertEquals(0.1, scalars.getDoubleValue());
    }

    @Test
    void doubleIsWrongForMoney() {
        Scalars scalars = Scalars.newBuilder().setDoubleValue(0.1 + 0.2).build();

        assertNotEquals(0.3, scalars.getDoubleValue());                  // 0.30000000000000004
        // MoneyTest shows the exact alternative: units + nanos
    }

    @Test
    void boolDefaultsToFalse() {
        assertFalse(Scalars.getDefaultInstance().getBoolValue());
    }

    @Test
    void negativeNumbersAreExpensiveAsInt32() {
        int int32Size = Scalars.newBuilder().setInt32Value(-1).build().getSerializedSize();
        int sint32Size = Scalars.newBuilder().setSint32Value(-1).build().getSerializedSize();
        int sfixed32Size = Scalars.newBuilder().setSfixed32Value(-1).build().getSerializedSize();

        assertEquals(11, int32Size);         // 1 tag byte + 10 bytes: a negative int32 is sign-extended to 64 bits
        assertEquals(2, sint32Size);         // 1 tag byte + 1 byte: ZigZag maps -1 to 1 (Module 5.2)
        assertEquals(5, sfixed32Size);       // 1 tag byte + always exactly 4 bytes
    }

    @Test
    void smallNumbersAreCheapAsVarints() {
        int int64Size = Scalars.newBuilder().setInt64Value(1).build().getSerializedSize();
        int fixed64Size = Scalars.newBuilder().setFixed64Value(1).build().getSerializedSize();

        assertEquals(2, int64Size);          // a varint uses as few bytes as the value needs
        assertEquals(9, fixed64Size);        // fixed64 always uses 8; it wins only for values above 2^56
    }
}
