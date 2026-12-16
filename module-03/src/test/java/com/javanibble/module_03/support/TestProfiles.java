package com.javanibble.module_03.support;

import com.javanibble.customers.v1.CustomerProfile;
import com.javanibble.customers.v1.KycLevel;

/** Ready-made customer profiles, so tests only spell out what they change. */
public final class TestProfiles {

    private TestProfiles() {
    }

    /**
     * Anna ({@code cus-1001}): email contact, opted in to marketing, 3 failed logins, fully verified.
     * No daily limit, nickname, credit score or middle name is set.
     */
    public static CustomerProfile anna() {
        return CustomerProfile.newBuilder()
                .setCustomerId("cus-1001")
                .setDisplayName("Anna de Vries")
                .setFailedLoginCount(3)
                .setMarketingOptIn(true)
                .setKycLevel(KycLevel.KYC_LEVEL_FULL)
                .setEmail("anna@example.com")
                .build();
    }
}
