package com.javanibble.customers;

import com.javanibble.customers.v1.CustomerProfile;

/**
 * Picks the channel for a notification from the {@code contact} oneof.
 * <p>
 * A oneof generates a {@code ContactCase} enum with one constant per member plus {@code CONTACT_NOT_SET}, which makes
 * an exhaustive {@code switch} the natural way to read it (Module 3.3).
 */
public final class ContactRouter {

    private ContactRouter() {
    }

    /** {@code "email:<address>"}, {@code "sms:<number>"} or {@code "post:<city>"}. */
    public static String channelFor(CustomerProfile profile) {
        return switch (profile.getContactCase()) {
            case EMAIL -> "email:" + profile.getEmail();
            case PHONE -> "sms:" + profile.getPhone();
            case POSTAL -> "post:" + profile.getPostal().getCity();
            case CONTACT_NOT_SET -> throw new NoContactException(profile.getCustomerId());
        };
    }
}
