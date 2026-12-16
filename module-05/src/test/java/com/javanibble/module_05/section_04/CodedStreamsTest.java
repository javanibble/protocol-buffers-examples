package com.javanibble.module_05.section_04;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;

import com.google.protobuf.CodedOutputStream;
import org.junit.jupiter.api.Test;

import com.javanibble.module_05.support.SampleTransfers;
import com.javanibble.transfers.ManualTransferCodec;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.4 lab – {@code CodedOutputStream} and {@code CodedInputStream}, the layer under generated code.
 * <ul>
 *   <li>{@code writeInt64(number, value)}, {@code writeString(...)}, {@code writeSInt64(...)} write a tag and a value.</li>
 *   <li>{@code computeXSize} tells you the size before you write, which is how {@code getSerializedSize} works.</li>
 *   <li>A reader loops over {@code readTag()}, switches on the tag and calls {@code skipField} for anything else.</li>
 * </ul>
 * You rarely need these directly; reading {@link ManualTransferCodec} once makes generated code much less magical.
 */
class CodedStreamsTest {

    private static final Transfer SIMPLE = Transfer.newBuilder()
            .setId(42)
            .setFromIban(SampleTransfers.FROM_IBAN)
            .setAmountCents(2_500)
            .setBalanceDeltaCents(-2_500)
            .build();

    @Test
    void byHandGivesTheSameBytesAsGeneratedCode() {
        assertArrayEquals(SIMPLE.toByteArray(), ManualTransferCodec.encode(SIMPLE));
    }

    @Test
    void computeTheSizeBeforeWriting() {
        assertEquals(SIMPLE.getSerializedSize(), ManualTransferCodec.sizeOf(SIMPLE));
        assertEquals(2, CodedOutputStream.computeInt64Size(1, 42));            // tag + one varint byte
    }

    @Test
    void readByHand() throws Exception {
        assertEquals(SIMPLE, ManualTransferCodec.decode(SIMPLE.toByteArray()));
    }

    @Test
    void theHandReaderSkipsWhatItDoesNotKnow() throws Exception {
        Transfer full = SampleTransfers.transfer(42);                           // also has to_iban, fees, reference

        Transfer decoded = ManualTransferCodec.decode(full.toByteArray());

        assertEquals(42, decoded.getId());
        assertEquals("", decoded.getToIban());                                  // skipped, as an old reader would
        assertEquals(0, decoded.getFeeCodesCount());
    }

    @Test
    void writeToAnOutputStream() throws Exception {
        var out = new ByteArrayOutputStream();

        SIMPLE.writeTo(out);                                                    // no intermediate array

        assertArrayEquals(SIMPLE.toByteArray(), out.toByteArray());
        assertEquals(SIMPLE.toByteString().size(), out.size());
    }
}
