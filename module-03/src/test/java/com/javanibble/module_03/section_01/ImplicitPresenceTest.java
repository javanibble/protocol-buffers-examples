package com.javanibble.module_03.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.javanibble.customers.ProfileUpdates;
import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.module_03.support.TestProfiles;

/**
 * Module 3.1 lab – implicit presence: a plain proto3 scalar cannot say "not set".
 * <ul>
 *   <li>A plain {@code int32}, {@code bool}, {@code string} or enum field has no {@code hasX()} method.</li>
 *   <li>A field holding its default (0, false, "") is not written, so the reader cannot tell it was ever set.</li>
 *   <li>{@code mergeFrom} only copies fields that are "set", so it can never change a value back to its default.</li>
 * </ul>
 * Implicit presence is fine when the default really means "nothing": a counter of 0, an empty name.
 * When "0" and "unknown" must differ, use {@code optional} (Section 2).
 */
class ImplicitPresenceTest {

    @Test
    void thereIsNoHasMethod() {
        assertThrows(NoSuchMethodException.class, () -> CustomerProfile.class.getMethod("hasFailedLoginCount"));
        assertFalse(CustomerProfile.getDescriptor().findFieldByName("failed_login_count").hasPresence());
    }

    @Test
    void zeroAndUnsetLookTheSame() throws Exception {
        CustomerProfile zero = CustomerProfile.newBuilder().setCustomerId("cus-1").setFailedLoginCount(0).build();
        CustomerProfile unset = CustomerProfile.newBuilder().setCustomerId("cus-1").build();

        assertEquals(zero.getSerializedSize(), unset.getSerializedSize());      // 0 was not written
        assertEquals(zero, unset);
        assertEquals(zero, CustomerProfile.parseFrom(unset.toByteArray()));
    }

    @Test
    void falseIsNeverSentEither() {
        CustomerProfile optedOut = TestProfiles.anna().toBuilder().setMarketingOptIn(false).build();

        assertFalse(optedOut.toString().contains("marketing_opt_in"));          // gone, not "false"
    }

    @Test
    void mergeCannotResetToTheDefault() {
        CustomerProfile current = TestProfiles.anna();                          // opted in, 3 failed logins
        CustomerProfile patch = CustomerProfile.newBuilder()
                .setMarketingOptIn(false)                                       // meant: opt out
                .setFailedLoginCount(0)                                         // meant: reset the counter
                .build();

        CustomerProfile merged = ProfileUpdates.mergeNaively(current, patch);

        assertTrue(merged.getMarketingOptIn());                                 // still opted in!
        assertEquals(3, merged.getFailedLoginCount());                          // not reset!
    }

    @Test
    void mergeDoesCopyNonDefaultValues() {
        CustomerProfile patch = CustomerProfile.newBuilder().setDisplayName("Anna van Dijk").build();

        CustomerProfile merged = ProfileUpdates.mergeNaively(TestProfiles.anna(), patch);

        assertEquals("Anna van Dijk", merged.getDisplayName());
        assertEquals("cus-1001", merged.getCustomerId());                      // "" in the patch: left alone
    }
}
