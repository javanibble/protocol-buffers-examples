package com.javanibble.module_06.support;

import com.javanibble.customers.v1.Segment;
import com.javanibble.customers.v2.Address;

/** The same customer, Anna, as the old (v1) and the new (v2) application would write her. */
public final class SampleCustomers {

    private SampleCustomers() {
    }

    /** Anna as v1 writes her: every v1 field set, including the ones v2 changes or removes. */
    public static com.javanibble.customers.v1.Customer v1Anna() {
        return com.javanibble.customers.v1.Customer.newBuilder()
                .setCustomerId("cus-1001")
                .setFullName("Anna de Vries")
                .setLoyaltyPoints(1_000)
                .setSegment(Segment.SEGMENT_PRIVATE)
                .setEmail("anna@example.com")
                .setBranch(42)
                .setFaxNumber("+31301234567")
                .setRiskScore(10)
                .setLegacyCode("ABC")
                .setTaxId("NL123456789B01")
                .setPhone("+31612345678")
                .setNickname("Annie")
                .build();
    }

    /** Anna as v2 writes her: with the fields v1 does not know (preferred_language, address). */
    public static com.javanibble.customers.v2.Customer v2Anna() {
        return com.javanibble.customers.v2.Customer.newBuilder()
                .setCustomerId("cus-1001")
                .setDisplayName("Anna de Vries")
                .setLoyaltyPoints(1_000)
                .setSegment(com.javanibble.customers.v2.Segment.SEGMENT_PRIVATE)
                .addEmails("anna@example.com")
                .setBranch(42)
                .setPreferredLanguage("nl")
                .setAddress(Address.newBuilder().setStreet("Oudegracht 1").setCity("Utrecht").setCountryCode("NL"))
                .build();
    }
}
