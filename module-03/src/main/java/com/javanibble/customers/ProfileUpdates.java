package com.javanibble.customers;

import java.util.Objects;

import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.ProfileUpdate;

/**
 * Two ways to apply a change to a profile: one that is broken by implicit presence, and one that works.
 * <p>
 * {@link #mergeNaively} merges a sparse {@code CustomerProfile} into the current one. Because {@code false} and
 * {@code 0} are never sent, it can never switch marketing off or reset a counter (Module 3.1). {@link #apply} uses
 * {@code ProfileUpdate}, whose fields are {@code optional}, so "set to false" and "leave alone" are different things
 * (Module 3.2).
 */
public final class ProfileUpdates {

    private ProfileUpdates() {
    }

    /** {@code current.toBuilder().mergeFrom(patch)}: fields at their default in the patch are silently ignored. */
    public static CustomerProfile mergeNaively(CustomerProfile current, CustomerProfile patch) {
        return current.toBuilder().mergeFrom(patch).build();
    }

    /** Applies every field that is present in the update, including {@code false} and {@code 0}. */
    public static CustomerProfile apply(CustomerProfile current, ProfileUpdate update) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(update, "update");
        if (!current.getCustomerId().equals(update.getCustomerId())) {
            throw new IllegalArgumentException(
                    "update is for " + update.getCustomerId() + ", not for " + current.getCustomerId());
        }
        if (update.hasDailyLimitCents() && update.getDailyLimitCents() < 0) {
            throw new IllegalArgumentException("daily limit must not be negative: " + update.getDailyLimitCents());
        }
        CustomerProfile.Builder builder = current.toBuilder();
        if (update.hasDisplayName()) {
            builder.setDisplayName(update.getDisplayName());
        }
        if (update.hasDailyLimitCents()) {
            builder.setDailyLimitCents(update.getDailyLimitCents());
        }
        if (update.hasMarketingOptIn()) {
            builder.setMarketingOptIn(update.getMarketingOptIn());
        }
        return builder.build();
    }
}
