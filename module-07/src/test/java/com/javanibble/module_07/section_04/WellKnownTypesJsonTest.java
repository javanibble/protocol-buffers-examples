package com.javanibble.module_07.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.protobuf.Any;
import com.google.protobuf.Empty;
import com.google.protobuf.Int32Value;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.FieldMaskUtil;
import com.google.protobuf.util.JsonFormat;
import com.google.protobuf.util.Structs;
import com.google.protobuf.util.Timestamps;
import com.google.protobuf.util.Values;
import org.junit.jupiter.api.Test;

import com.javanibble.consents.ConsentJson;
import com.javanibble.consents.v1.Consent;
import com.javanibble.consents.v1.ConsentEvent;
import com.javanibble.consents.v1.ConsentRevoked;
import com.javanibble.module_07.support.SampleConsents;

/**
 * Module 7.4 lab – the well-known types have their own JSON forms.
 * <ul>
 *   <li>{@code Timestamp} is an RFC 3339 string; {@code Duration} is seconds with an {@code s}.</li>
 *   <li>{@code FieldMask} is one comma-separated string of lowerCamelCase paths.</li>
 *   <li>Wrappers are plain values; {@code Struct} is a plain JSON object; {@code Empty} is {@code {}}.</li>
 *   <li>{@code Any} is an object with an {@code "@type"} key, and needs a {@code TypeRegistry} both ways.</li>
 * </ul>
 * These forms are why the JSON of a well-designed proto API looks hand-written. Module 4 covers the types themselves.
 */
class WellKnownTypesJsonTest {

    private static final ConsentJson JSON = ConsentJson.strict();

    @Test
    void timeTypes() {
        Consent consent = Consent.newBuilder()
                .setExpiresAt(Timestamps.parseUnchecked("2026-05-30T09:00:00.500Z"))
                .setValidity(Durations.fromMillis(1_500))
                .build();

        assertEquals("{\"expiresAt\":\"2026-05-30T09:00:00.500Z\",\"validity\":\"1.500s\"}", JSON.print(consent));
    }

    @Test
    void aFieldMaskIsOneString() {
        Consent consent = Consent.newBuilder()
                .setSharedFields(FieldMaskUtil.fromString("account_id,max_amount_cents"))
                .build();

        assertEquals("{\"sharedFields\":\"accountId,maxAmountCents\"}", JSON.print(consent));
    }

    @Test
    void wrappersArePlainValues() {
        Consent zero = Consent.newBuilder().setTransactionLimit(Int32Value.of(0)).build();

        assertEquals("{\"transactionLimit\":0}", JSON.print(zero));           // present, so printed, even as 0
        assertEquals(zero, JSON.parseConsent("{\"transactionLimit\": 0}"));
    }

    @Test
    void structIsPlainJson() {
        Consent consent = Consent.newBuilder()
                .setRiskSignals(Structs.of("ip", Values.of("203.0.113.7"), "newDevice", Values.of(true)))
                .build();

        assertEquals("{\"riskSignals\":{\"ip\":\"203.0.113.7\",\"newDevice\":true}}", JSON.print(consent));
    }

    @Test
    void emptyIsAnEmptyObject() throws Exception {
        assertEquals("{}", JsonFormat.printer().omittingInsignificantWhitespace().print(Empty.getDefaultInstance()));
    }

    @Test
    void anyCarriesItsTypeInJson() {
        ConsentEvent event = ConsentEvent.newBuilder()
                .setEventId("evt-1")
                .setPayload(Any.pack(ConsentRevoked.newBuilder().setConsentId("con-1").setReason("user").build()))
                .build();

        assertEquals("{\"eventId\":\"evt-1\",\"payload\":{"
                + "\"@type\":\"type.googleapis.com/javanibble.consents.v1.ConsentRevoked\","
                + "\"consentId\":\"con-1\",\"reason\":\"user\"}}", JSON.print(event));
    }

    @Test
    void anyNeedsATypeRegistry() {
        ConsentEvent event = ConsentEvent.newBuilder().setPayload(Any.pack(SampleConsents.minimal())).build();

        var e = assertThrows(InvalidProtocolBufferException.class, () -> JsonFormat.printer().print(event));

        assertEquals("Cannot find type for url: type.googleapis.com/javanibble.consents.v1.Consent", e.getMessage());
    }

    @Test
    void anyParsesBackWithTheRegistry() throws Exception {
        ConsentEvent event = ConsentEvent.newBuilder().setPayload(Any.pack(SampleConsents.minimal())).build();

        ConsentEvent parsed = JSON.parseEvent(JSON.print(event));

        assertEquals(SampleConsents.minimal(), parsed.getPayload().unpack(Consent.class));
    }
}
