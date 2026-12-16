package com.javanibble.module_03.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import com.google.protobuf.Descriptors.FieldDescriptor;
import org.junit.jupiter.api.Test;

import com.javanibble.customers.DailyLimitExceededException;
import com.javanibble.customers.ProfileUpdates;
import com.javanibble.customers.Profiles;
import com.javanibble.customers.TransferLimits;
import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.ProfileUpdate;
import com.javanibble.module_03.support.TestProfiles;

/**
 * Module 3.2 lab – explicit presence with {@code optional}.
 * <ul>
 *   <li>An {@code optional} scalar gets {@code hasX()} and {@code clearX()}.</li>
 *   <li>A value set to its default is still written, so the reader sees it as present.</li>
 *   <li>The getter still never returns {@code null}: ask {@code hasX()} first.</li>
 *   <li>Under the hood, {@code optional} is a one-field "synthetic" oneof.</li>
 * </ul>
 * Use {@code optional} whenever the default is a meaningful value, and for every field of a sparse update message.
 */
class OptionalFieldsTest {

    @Test
    void hasTellsZeroFromUnset() {
        CustomerProfile unset = TestProfiles.anna();
        CustomerProfile zero = TestProfiles.anna().toBuilder().setDailyLimitCents(0).build();

        assertFalse(unset.hasDailyLimitCents());
        assertTrue(zero.hasDailyLimitCents());
        assertEquals(0, unset.getDailyLimitCents());                    // both getters return 0
        assertEquals(0, zero.getDailyLimitCents());
    }

    @Test
    void aPresentDefaultIsWritten() throws Exception {
        CustomerProfile zero = CustomerProfile.newBuilder().setDailyLimitCents(0).build();

        assertEquals(2, zero.getSerializedSize());                      // tag + a 0 byte
        assertTrue(CustomerProfile.parseFrom(zero.toByteArray()).hasDailyLimitCents());
    }

    @Test
    void clearMakesItUnsetAgain() {
        CustomerProfile profile = TestProfiles.anna().toBuilder()
                .setNickname("Annie")
                .clearNickname()
                .build();

        assertFalse(profile.hasNickname());
        assertEquals(Optional.empty(), Profiles.nickname(profile));
    }

    @Test
    void threeStatesDriveTheTransferLimit() {
        CustomerProfile noLimitSet = TestProfiles.anna();
        CustomerProfile blocked = noLimitSet.toBuilder().setDailyLimitCents(0).build();
        CustomerProfile custom = noLimitSet.toBuilder().setDailyLimitCents(50_000).build();

        assertEquals(TransferLimits.BANK_DEFAULT_LIMIT_CENTS, TransferLimits.effectiveLimitCents(noLimitSet));
        assertEquals(0, TransferLimits.effectiveLimitCents(blocked));
        assertEquals(50_000, TransferLimits.effectiveLimitCents(custom));
    }

    @Test
    void aZeroLimitBlocksEveryTransfer() {
        CustomerProfile blocked = TestProfiles.anna().toBuilder().setDailyLimitCents(0).build();

        var e = assertThrows(DailyLimitExceededException.class, () -> TransferLimits.check(blocked, 1));

        assertEquals(0, e.limitCents());
        assertEquals("cus-1001", e.customerId());
    }

    @Test
    void anUpdateCanSetFalseAndZero() {
        ProfileUpdate update = ProfileUpdate.newBuilder()
                .setCustomerId("cus-1001")
                .setMarketingOptIn(false)                                // present, so it is applied
                .setDailyLimitCents(0)
                .build();

        CustomerProfile updated = ProfileUpdates.apply(TestProfiles.anna(), update);

        assertFalse(updated.getMarketingOptIn());                        // compare ImplicitPresenceTest
        assertTrue(updated.hasDailyLimitCents());
        assertEquals("Anna de Vries", updated.getDisplayName());        // not in the update: untouched
    }

    @Test
    void anInvalidUpdateChangesNothing() {
        CustomerProfile before = TestProfiles.anna();
        ProfileUpdate update = ProfileUpdate.newBuilder()
                .setCustomerId("cus-1001")
                .setDisplayName("Anna van Dijk")
                .setDailyLimitCents(-1)
                .build();

        var e = assertThrows(IllegalArgumentException.class, () -> ProfileUpdates.apply(before, update));

        assertEquals("daily limit must not be negative: -1", e.getMessage());
        assertEquals("Anna de Vries", before.getDisplayName());         // the name was not applied either
    }

    @Test
    void optionalIsASyntheticOneof() {
        FieldDescriptor field = CustomerProfile.getDescriptor().findFieldByName("daily_limit_cents");

        assertTrue(field.hasPresence());
        assertNotNull(field.getContainingOneof());                       // named _daily_limit_cents
        assertEquals("_daily_limit_cents", field.getContainingOneof().getName());
        assertNull(field.getRealContainingOneof());                      // but not a real oneof (Section 3)
    }
}
