package com.javanibble.module_05.section_07;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;

import com.google.protobuf.InvalidProtocolBufferException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.javanibble.module_05.support.SampleTransfers;
import com.javanibble.transfers.Hex;
import com.javanibble.transfers.v1.Reference;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.7 – every test here FAILS on purpose. Read each failure message.
 * <pre>mvn test -pl module-05 -Dtest=WireFormatFailuresDemoTest -DexcludedGroups=none</pre>
 * Each test expects the wire format to protect it from a mistake that it does not catch, or reads bytes that are
 * truly broken. The run ends with {@code BUILD FAILURE} and four failed tests. That is the expected result.
 */
@Tag("expected-failure-tests")
class WireFormatFailuresDemoTest {

    @Test
    void expectingTwoMessagesFromConcatenatedBytes() throws Exception {
        var out = new ByteArrayOutputStream();
        SampleTransfers.transfer(1).writeTo(out);
        SampleTransfers.transfer(2).writeTo(out);

        // expected: <id: 1 ...> but was: <id: 2 ... fee_codes: 1 fee_codes: 2 fee_codes: 1 fee_codes: 2 ...>
        assertEquals(SampleTransfers.transfer(1), Transfer.parseFrom(out.toByteArray()));
    }

    @Test
    void expectingTheWrongTypeToBeRejected() {
        byte[] transferBytes = SampleTransfers.transfer(1).toByteArray();

        // Expected com.google.protobuf.InvalidProtocolBufferException to be thrown, but nothing was thrown.
        assertThrows(InvalidProtocolBufferException.class, () -> Reference.parseFrom(transferBytes));
    }

    @Test
    void parsingANegativeLength() throws Exception {
        // InvalidProtocolBufferException: CodedInputStream encountered an embedded string or message which
        // claimed to have negative size.
        Transfer.parseFrom(Hex.parse("12 ff ff ff ff 0f"));
    }

    @Test
    void comparingSerializedMaps() {
        Transfer ab = Transfer.newBuilder().putLabels("a", "1").putLabels("b", "2").build();
        Transfer ba = Transfer.newBuilder().putLabels("b", "2").putLabels("a", "1").build();

        // array contents differ at index [4], expected: <97> but was: <98> – equal messages, different bytes
        assertArrayEquals(ab.toByteArray(), ba.toByteArray());
    }
}
