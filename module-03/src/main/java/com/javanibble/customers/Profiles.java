package com.javanibble.customers;

import java.util.Optional;

import com.javanibble.customers.v1.CustomerProfile;

/**
 * Reads the presence-aware fields of a profile as {@link Optional}s.
 * <p>
 * Generated getters never return {@code null}, so code that wants "maybe a value" has to ask {@code has...()} first.
 * Wrapping that in an {@code Optional} keeps the check in one place (Module 3.2, 3.4).
 */
public final class Profiles {

    private Profiles() {
    }

    /** From the {@code google.protobuf.Int32Value} wrapper. */
    public static Optional<Integer> creditScore(CustomerProfile profile) {
        return profile.hasCreditScore() ? Optional.of(profile.getCreditScore().getValue()) : Optional.empty();
    }

    /** From the {@code google.protobuf.StringValue} wrapper. */
    public static Optional<String> middleName(CustomerProfile profile) {
        return profile.hasMiddleName() ? Optional.of(profile.getMiddleName().getValue()) : Optional.empty();
    }

    /** From the {@code optional string nickname} field. */
    public static Optional<String> nickname(CustomerProfile profile) {
        return profile.hasNickname() ? Optional.of(profile.getNickname()) : Optional.empty();
    }
}
