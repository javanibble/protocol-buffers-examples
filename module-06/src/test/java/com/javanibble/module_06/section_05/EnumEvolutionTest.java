package com.javanibble.module_06.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.javanibble.customers.CustomerArchive;
import com.javanibble.customers.v1.Customer;
import com.javanibble.customers.v1.Segment;
import com.javanibble.module_06.support.SampleCustomers;

/**
 * Module 6.5 lab – adding an enum value.
 * <ul>
 *   <li>An old reader sees the new value as {@code UNRECOGNIZED}, with the number still available.</li>
 *   <li>proto3 enums are open, so the number survives a read-change-write by old code.</li>
 *   <li>The zero value is what an unset field reads as: keep it meaning "unspecified", never a real segment.</li>
 * </ul>
 * Adding values is safe; removing or renumbering them is not. Reserve removed numbers, as with fields.
 */
class EnumEvolutionTest {

    private static final com.javanibble.customers.v2.Customer BUSINESS = SampleCustomers.v2Anna().toBuilder()
            .setSegment(com.javanibble.customers.v2.Segment.SEGMENT_BUSINESS)
            .build();

    @Test
    void anOldReaderSeesUnrecognized() throws Exception {
        Customer v1 = Customer.parseFrom(BUSINESS.toByteArray());

        assertEquals(Segment.UNRECOGNIZED, v1.getSegment());
        assertEquals(3, v1.getSegmentValue());
    }

    @Test
    void theNumberSurvivesAnOldWriter() {
        CustomerArchive archive = CustomerArchive.preservingUnknownFields();
        archive.put("cus-1001", BUSINESS);

        archive.update("cus-1001", Customer.parser(), c -> c.toBuilder().setLoyaltyPoints(2_000).build());

        var v2 = archive.read("cus-1001", com.javanibble.customers.v2.Customer.parser());
        assertEquals(com.javanibble.customers.v2.Segment.SEGMENT_BUSINESS, v2.getSegment());
    }

    @Test
    void newCodeReadsOldValuesUnchanged() throws Exception {
        var v2 = com.javanibble.customers.v2.Customer.parseFrom(SampleCustomers.v1Anna().toByteArray());

        assertEquals(com.javanibble.customers.v2.Segment.SEGMENT_PRIVATE, v2.getSegment());
    }
}
