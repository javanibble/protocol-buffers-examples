package com.javanibble.module_06.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import com.google.protobuf.UnknownFieldSet;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.CustomerArchive;
import com.javanibble.customers.v1.Customer;
import com.javanibble.module_06.support.SampleCustomers;

/**
 * Module 6.2 lab – unknown fields: the bytes a reader keeps but cannot interpret.
 * <ul>
 *   <li>A field number the schema doesn't know is stored in {@code getUnknownFields()}, by number.</li>
 *   <li>Unknown fields are written out again, so old code passes new data through unharmed.</li>
 *   <li>A {@code DiscardUnknownFieldsParser}, or clearing them, loses that data on the next write.</li>
 *   <li>Unknown fields take part in {@code equals}.</li>
 * </ul>
 * Any service that reads, changes and writes back messages must keep unknown fields, or a deploy of an older
 * version silently erases data written by a newer one.
 */
class UnknownFieldsTest {

    @Test
    void unknownFieldsAreKeptByNumber() throws Exception {
        Customer v1 = Customer.parseFrom(SampleCustomers.v2Anna().toByteArray());

        UnknownFieldSet unknown = v1.getUnknownFields();

        assertEquals(Set.of(10, 11), unknown.asMap().keySet());              // preferred_language, address
        assertEquals("nl", unknown.getField(10).getLengthDelimitedList().getFirst().toStringUtf8());
    }

    @Test
    void anOldServicePassesNewDataThrough() {
        CustomerArchive archive = CustomerArchive.preservingUnknownFields();
        archive.put("cus-1001", SampleCustomers.v2Anna());

        // the old (v1) application changes the loyalty points and writes the record back
        archive.update("cus-1001", Customer.parser(), c -> c.toBuilder().setLoyaltyPoints(1_500).build());

        var v2 = archive.read("cus-1001", com.javanibble.customers.v2.Customer.parser());
        assertEquals(1_500, v2.getLoyaltyPoints());                          // the change arrived
        assertEquals("nl", v2.getPreferredLanguage());                       // and nothing was lost
        assertEquals("Utrecht", v2.getAddress().getCity());
    }

    @Test
    void discardingUnknownFieldsLosesData() {
        CustomerArchive archive = CustomerArchive.discardingUnknownFields();
        archive.put("cus-1001", SampleCustomers.v2Anna());

        archive.update("cus-1001", Customer.parser(), c -> c.toBuilder().setLoyaltyPoints(1_500).build());

        var v2 = archive.read("cus-1001", com.javanibble.customers.v2.Customer.parser());
        assertEquals("", v2.getPreferredLanguage());                         // gone
        assertFalse(v2.hasAddress());
    }

    @Test
    void unknownFieldsCanBeClearedOnPurpose() throws Exception {
        Customer v1 = Customer.parseFrom(SampleCustomers.v2Anna().toByteArray());

        Customer cleaned = v1.toBuilder().setUnknownFields(UnknownFieldSet.getDefaultInstance()).build();

        assertTrue(cleaned.getUnknownFields().asMap().isEmpty());
        assertTrue(cleaned.getSerializedSize() < v1.getSerializedSize());
    }

    @Test
    void unknownFieldsCountForEquality() throws Exception {
        Customer withUnknown = Customer.parseFrom(SampleCustomers.v2Anna().toByteArray());
        Customer without = withUnknown.toBuilder().setUnknownFields(UnknownFieldSet.getDefaultInstance()).build();

        assertEquals(withUnknown.getFullName(), without.getFullName());     // every known field is the same ...
        assertNotEquals(withUnknown, without);                               // ... but they are not equal
    }

    @Test
    void theTextFormatShowsThemByNumber() throws Exception {
        Customer v1 = Customer.parseFrom(SampleCustomers.v2Anna().toByteArray());

        assertTrue(v1.toString().contains("10: \"nl\""));
    }
}
