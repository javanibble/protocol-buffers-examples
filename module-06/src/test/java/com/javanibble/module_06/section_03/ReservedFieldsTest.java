package com.javanibble.module_06.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.Descriptors.Descriptor;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.v2.Customer;
import com.javanibble.module_06.support.SampleCustomers;

/**
 * Module 6.3 lab – removing a field, and reserving what it leaves behind.
 * <ul>
 *   <li>Removing a field is safe: old data still parses, and the removed value becomes an unknown field.</li>
 *   <li>{@code reserved 7; reserved "fax_number";} stops anyone from reusing the number or the name.</li>
 *   <li>protoc refuses to compile a schema that uses a reserved number or name.</li>
 * </ul>
 * Reserve the name too: JSON and text format use names, so a reused name breaks them just as a reused number
 * breaks binary.
 */
class ReservedFieldsTest {

    @Test
    void theReservationsAreInTheDescriptor() {
        Descriptor descriptor = Customer.getDescriptor();

        assertTrue(descriptor.isReservedNumber(7));
        assertTrue(descriptor.isReservedName("fax_number"));
        assertNull(descriptor.findFieldByNumber(7));
    }

    @Test
    void theRemovedFieldIsGoneFromTheGeneratedCode() {
        assertThrows(NoSuchMethodException.class, () -> Customer.class.getMethod("getFaxNumber"));
    }

    @Test
    void oldDataWithTheRemovedFieldStillParses() throws Exception {
        Customer v2 = Customer.parseFrom(SampleCustomers.v1Anna().toByteArray());

        assertEquals("cus-1001", v2.getCustomerId());
        assertTrue(v2.getUnknownFields().hasField(7));                        // the fax number, kept as bytes
    }

    @Test
    void aFieldRemovedWithoutReservingIsNotProtected() {
        Descriptor descriptor = Customer.getDescriptor();

        assertFalse(descriptor.isReservedNumber(15));                         // nickname: free to be reused by mistake
        // SchemaDiff in Section 6 flags it
    }
}
