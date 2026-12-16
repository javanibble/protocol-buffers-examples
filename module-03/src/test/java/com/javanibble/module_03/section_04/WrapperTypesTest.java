package com.javanibble.module_03.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import com.google.protobuf.Int32Value;
import com.google.protobuf.StringValue;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.Profiles;
import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.module_03.support.TestProfiles;

/**
 * Module 3.4 lab – wrapper types: {@code google.protobuf.Int32Value}, {@code StringValue} and friends.
 * <ul>
 *   <li>A wrapper is a message with one {@code value} field, so the field holding it has presence.</li>
 *   <li>{@code Int32Value.of(0)} is present; an unset wrapper field is not.</li>
 *   <li>A wrapper costs two extra bytes on the wire: the nested message's tag and length.</li>
 *   <li>In JSON a wrapper is written as a plain value or {@code null} (Module 7.4).</li>
 * </ul>
 * Wrappers came before proto3 {@code optional}. Prefer {@code optional} in new schemas; you will meet wrappers in
 * existing APIs.
 */
class WrapperTypesTest {

    @Test
    void anUnsetWrapperIsAbsent() {
        CustomerProfile profile = TestProfiles.anna();

        assertFalse(profile.hasCreditScore());
        assertEquals(Optional.empty(), Profiles.creditScore(profile));
    }

    @Test
    void aWrappedZeroIsPresent() {
        CustomerProfile profile = TestProfiles.anna().toBuilder().setCreditScore(Int32Value.of(0)).build();

        assertTrue(profile.hasCreditScore());
        assertEquals(Optional.of(0), Profiles.creditScore(profile));
    }

    @Test
    void readingGoesThroughValue() {
        CustomerProfile profile = TestProfiles.anna().toBuilder()
                .setMiddleName(StringValue.of("Maria"))
                .build();

        assertEquals("Maria", profile.getMiddleName().getValue());         // getMiddleName() is a StringValue
        assertEquals(Optional.of("Maria"), Profiles.middleName(profile));
    }

    @Test
    void anUnsetWrapperReturnsTheDefaultWrapper() {
        CustomerProfile profile = TestProfiles.anna();

        assertEquals(StringValue.getDefaultInstance(), profile.getMiddleName());
        assertEquals("", profile.getMiddleName().getValue());               // looks like a value: check has first
    }

    @Test
    void wrappersCostMoreThanOptional() {
        int wrapped = CustomerProfile.newBuilder().setCreditScore(Int32Value.of(700)).build().getSerializedSize();
        int optional = CustomerProfile.newBuilder().setDailyLimitCents(700).build().getSerializedSize();

        assertEquals(5, wrapped);          // tag + length + (tag + 2-byte varint)
        assertEquals(3, optional);         // tag + 2-byte varint
    }
}
