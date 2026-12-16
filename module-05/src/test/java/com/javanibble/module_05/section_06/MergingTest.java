package com.javanibble.module_05.section_06;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;

import com.google.protobuf.CodedOutputStream;
import org.junit.jupiter.api.Test;

import com.javanibble.transfers.v1.Reference;
import com.javanibble.transfers.v1.Transfer;

/**
 * Module 5.6 lab – on the wire, concatenation is merging.
 * <ul>
 *   <li>A scalar that appears twice: the last value wins.</li>
 *   <li>A repeated field that appears twice: the values are appended.</li>
 *   <li>A nested message that appears twice: the two are merged, field by field.</li>
 *   <li>{@code builder.mergeFrom(bytes)} follows the same rules as concatenating bytes.</li>
 * </ul>
 * Serialization is not canonical: equal messages may give different bytes. Never hash or compare serialized bytes
 * unless you turn on deterministic serialization, and even then only within one protobuf version.
 */
class MergingTest {

    private static byte[] concat(Transfer first, Transfer second) throws Exception {
        var out = new ByteArrayOutputStream();
        first.writeTo(out);
        second.writeTo(out);
        return out.toByteArray();
    }

    @Test
    void lastScalarWinsAndListsAppend() throws Exception {
        Transfer first = Transfer.newBuilder().setAmountCents(100).addFeeCodes(1).build();
        Transfer second = Transfer.newBuilder().setAmountCents(200).addFeeCodes(2).build();

        Transfer merged = Transfer.parseFrom(concat(first, second));

        assertEquals(200, merged.getAmountCents());
        assertEquals(List.of(1, 2), merged.getFeeCodesList());
    }

    @Test
    void nestedMessagesMergeFieldByField() throws Exception {
        Transfer first = Transfer.newBuilder()
                .setReference(Reference.newBuilder().setEndToEndId("E2E-1").setRemittance("Rent"))
                .build();
        Transfer second = Transfer.newBuilder()
                .setReference(Reference.newBuilder().setRemittance("Rent March"))
                .build();

        Transfer merged = Transfer.parseFrom(concat(first, second));

        assertEquals("E2E-1", merged.getReference().getEndToEndId());       // kept from the first
        assertEquals("Rent March", merged.getReference().getRemittance());  // overwritten by the second
    }

    @Test
    void mergeFromBytesFollowsTheSameRules() throws Exception {
        Transfer.Builder builder = Transfer.newBuilder().setId(1).addFeeCodes(1);

        builder.mergeFrom(Transfer.newBuilder().addFeeCodes(2).build().toByteArray());

        assertEquals(1, builder.getId());
        assertEquals(List.of(1, 2), builder.getFeeCodesList());
    }

    @Test
    void mapEntryOrderFollowsInsertion() {
        Transfer ab = Transfer.newBuilder().putLabels("a", "1").putLabels("b", "2").build();
        Transfer ba = Transfer.newBuilder().putLabels("b", "2").putLabels("a", "1").build();

        assertEquals(ab, ba);                                                 // equal messages ...
        assertFalse(Arrays.equals(ab.toByteArray(), ba.toByteArray()));       // ... different bytes
    }

    @Test
    void deterministicSerializationSortsMapKeys() throws Exception {
        Transfer ab = Transfer.newBuilder().putLabels("a", "1").putLabels("b", "2").build();
        Transfer ba = Transfer.newBuilder().putLabels("b", "2").putLabels("a", "1").build();

        assertArrayEquals(deterministic(ab), deterministic(ba));
    }

    private static byte[] deterministic(Transfer transfer) throws Exception {
        byte[] out = new byte[transfer.getSerializedSize()];
        CodedOutputStream stream = CodedOutputStream.newInstance(out);
        stream.useDeterministicSerialization();
        transfer.writeTo(stream);
        stream.checkNoSpaceLeft();
        return out;
    }
}
