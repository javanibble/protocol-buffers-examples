package com.javanibble.module_07.support;

import com.google.protobuf.ByteString;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.Timestamps;

import com.javanibble.consents.v1.Consent;
import com.javanibble.consents.v1.ConsentStatus;
import com.javanibble.consents.v1.Permission;

/** Ready-made consents, so tests only spell out what they change. */
public final class SampleConsents {

    private SampleConsents() {
    }

    /** The smallest interesting consent: an id, a status and one permission. */
    public static Consent minimal() {
        return Consent.newBuilder()
                .setConsentId("con-1")
                .setStatus(ConsentStatus.CONSENT_STATUS_AUTHORISED)
                .addPermissions(Permission.PERMISSION_READ_ACCOUNTS)
                .build();
    }

    /** An authorised consent for the "fintech-app" client, valid for 90 days from 1 March 2026. */
    public static Consent authorised() {
        return Consent.newBuilder()
                .setConsentId("con-1")
                .setClientId("fintech-app")
                .setStatus(ConsentStatus.CONSENT_STATUS_AUTHORISED)
                .addPermissions(Permission.PERMISSION_READ_ACCOUNTS)
                .addPermissions(Permission.PERMISSION_READ_BALANCES)
                .setCreatedAt(Timestamps.parseUnchecked("2026-03-01T09:00:00Z"))
                .setValidity(Durations.fromDays(90))
                .setMaxAmountCents(50_000)
                .setFrequencyPerDay(4)
                .setSignature(ByteString.copyFromUtf8("sig"))
                .putMetadata("channel", "mobile")
                .setTppName("Budget Buddy")
                .setAccountId("acc-1001")
                .build();
    }
}
