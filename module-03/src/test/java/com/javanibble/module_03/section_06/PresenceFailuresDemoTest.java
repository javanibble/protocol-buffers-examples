package com.javanibble.module_03.section_06;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.util.FieldMaskUtil;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.PartialUpdates;
import com.javanibble.customers.ProfileUpdates;
import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.UpdateProfileRequest;
import com.javanibble.module_03.support.TestProfiles;

/**
 * Module 3.6 – every test here FAILS on purpose. Read each failure message.
 * <pre>mvn test -pl module-03 -Dtest=PresenceFailuresDemoTest -DexcludedGroups=none</pre>
 * Each test makes an assumption about presence that protobuf does not share. Together they are the most common
 * presence bugs; the passing versions are in Sections 1 to 5. The run ends with {@code BUILD FAILURE} and four failed
 * tests. That is the expected result.
 */
@Tag("expected-failure-tests")
class PresenceFailuresDemoTest {

    @Test
    void expectingMergeToOptOut() {
        CustomerProfile patch = CustomerProfile.newBuilder().setMarketingOptIn(false).build();

        CustomerProfile merged = ProfileUpdates.mergeNaively(TestProfiles.anna(), patch);

        // expected: <false> but was: <true> – false was never sent, so there was nothing to merge
        assertFalse(merged.getMarketingOptIn());
    }

    @Test
    void expectingTwoOneofMembers() {
        CustomerProfile profile = TestProfiles.anna().toBuilder().setPhone("+31612345678").build();

        // expected: <anna@example.com> but was: <> – setting the phone cleared the email
        assertEquals("anna@example.com", profile.getEmail());
    }

    @Test
    void readingAnUnsetOptionalAsAValue() {
        CustomerProfile profile = TestProfiles.anna();

        // expected: <1000000> but was: <0> – the getter returns 0; only has...() knows it is unset
        assertEquals(1_000_000, profile.getDailyLimitCents());
    }

    @Test
    void aMaskPathInJsonCase() {
        UpdateProfileRequest request = UpdateProfileRequest.newBuilder()
                .setProfile(CustomerProfile.newBuilder().setDisplayName("Anna van Dijk"))
                .setUpdateMask(FieldMaskUtil.fromString("displayName"))     // the proto name is display_name
                .build();

        // IllegalArgumentException: update_mask has an unknown path: [displayName]
        CustomerProfile updated = PartialUpdates.apply(TestProfiles.anna(), request);
        assertTrue(updated.getDisplayName().startsWith("Anna van"));
    }
}
