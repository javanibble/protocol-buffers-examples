package com.javanibble.module_06.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;
import org.junit.jupiter.api.Test;

import com.javanibble.module_06.support.SampleCustomers;

/**
 * Module 6.4 lab – type changes that keep the wire format.
 * <ul>
 *   <li>{@code int32}, {@code uint32}, {@code int64}, {@code uint64} and {@code bool} share an encoding, but a narrower
 *       reader truncates, and a signed/unsigned change reinterprets negatives.</li>
 *   <li>{@code string} and {@code bytes} share one, as long as the bytes are valid UTF-8.</li>
 *   <li>Singular to repeated is safe for strings, bytes and messages: a singular reader keeps the last value.</li>
 *   <li>Moving a field into a new oneof is safe.</li>
 * </ul>
 * "Compatible" means the bytes still parse, not that every value survives. Check the range of real data before you
 * rely on it.
 */
class CompatibleTypeChangesTest {

    private static com.javanibble.customers.v1.Customer readAsV1(com.javanibble.customers.v2.Customer v2)
            throws InvalidProtocolBufferException {
        return com.javanibble.customers.v1.Customer.parseFrom(v2.toByteArray());
    }

    private static com.javanibble.customers.v2.Customer readAsV2(com.javanibble.customers.v1.Customer v1)
            throws InvalidProtocolBufferException {
        return com.javanibble.customers.v2.Customer.parseFrom(v1.toByteArray());
    }

    @Test
    void int32WidenedToInt64() throws Exception {
        assertEquals(1_000L, readAsV2(SampleCustomers.v1Anna()).getLoyaltyPoints());     // widening is lossless
    }

    @Test
    void anOldInt32ReaderTruncatesBigValues() throws Exception {
        var v2 = SampleCustomers.v2Anna().toBuilder().setLoyaltyPoints(5_000_000_000L).build();

        assertEquals(705_032_704, readAsV1(v2).getLoyaltyPoints());     // 5,000,000,000 cut to 32 bits, as a Java cast
    }

    @Test
    void int32ToUint32ReinterpretsNegatives() throws Exception {
        var v1 = SampleCustomers.v1Anna().toBuilder().setBranch(-1).build();

        assertEquals(-1, readAsV2(v1).getBranch());                     // Java shows uint32 as int ...
        assertEquals("4294967295", Integer.toUnsignedString(readAsV2(v1).getBranch()));   // ... it means 2^32 - 1
    }

    @Test
    void singularToRepeated() throws Exception {
        assertEquals(List.of("anna@example.com"), readAsV2(SampleCustomers.v1Anna()).getEmailsList());

        var twoEmails = SampleCustomers.v2Anna().toBuilder().addEmails("anna@work.example").build();
        assertEquals("anna@work.example", readAsV1(twoEmails).getEmail());              // the last one wins
    }

    @Test
    void stringToBytes() throws Exception {
        assertEquals(ByteString.copyFromUtf8("NL123456789B01"), readAsV2(SampleCustomers.v1Anna()).getTaxId());
    }

    @Test
    void bytesThatAreNotUtf8BreakTheStringReader() {
        var v2 = SampleCustomers.v2Anna().toBuilder().setTaxId(ByteString.copyFrom(new byte[] {(byte) 0xFF})).build();

        assertThrows(InvalidProtocolBufferException.class, () -> readAsV1(v2));          // "invalid UTF-8"
    }

    @Test
    void aFieldMovedIntoANewOneof() throws Exception {
        var v2 = readAsV2(SampleCustomers.v1Anna());

        assertEquals(com.javanibble.customers.v2.Customer.ContactCase.PHONE, v2.getContactCase());
        assertEquals("+31612345678", v2.getPhone());
    }
}
