package com.javanibble.module_06.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.javanibble.customers.v1.Customer;
import com.javanibble.module_06.support.SampleCustomers;

/**
 * Module 6.1 lab – adding fields is the safe change.
 * <ul>
 *   <li>Backward compatible: new code reads old data, and the new fields get their defaults.</li>
 *   <li>Forward compatible: old code reads new data, and simply doesn't see the new fields.</li>
 *   <li>Neither side needs to be deployed first.</li>
 * </ul>
 * Give a new field a number that was never used before, and make sure its default is a sensible "not provided".
 */
class AddingFieldsTest {

    @Test
    void newCodeReadsOldData() throws Exception {
        byte[] fromV1 = SampleCustomers.v1Anna().toByteArray();

        var v2 = com.javanibble.customers.v2.Customer.parseFrom(fromV1);

        assertEquals("cus-1001", v2.getCustomerId());
        assertEquals("", v2.getPreferredLanguage());                 // added in v2: the default
        assertFalse(v2.hasAddress());
    }

    @Test
    void oldCodeReadsNewData() throws Exception {
        byte[] fromV2 = SampleCustomers.v2Anna().toByteArray();

        Customer v1 = Customer.parseFrom(fromV2);                    // no error

        assertEquals("cus-1001", v1.getCustomerId());
        assertEquals("Anna de Vries", v1.getFullName());             // same number, so it arrives
        assertEquals(1_000, v1.getLoyaltyPoints());
    }

    @Test
    void oldCodeDoesNotSeeTheNewFields() throws Exception {
        Customer v1 = Customer.parseFrom(SampleCustomers.v2Anna().toByteArray());

        // v1 has no getter for preferred_language or address; the bytes are kept aside (Section 2)
        assertEquals(2, v1.getUnknownFields().asMap().size());
    }
}
