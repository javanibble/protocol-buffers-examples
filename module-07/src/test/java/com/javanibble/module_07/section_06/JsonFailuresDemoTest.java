package com.javanibble.module_07.section_06;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.protobuf.Any;
import com.google.protobuf.util.JsonFormat;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.javanibble.consents.ConsentJson;
import com.javanibble.consents.v1.Consent;
import com.javanibble.consents.v1.ConsentEvent;
import com.javanibble.module_07.support.SampleConsents;

/**
 * Module 7.6 – every test here FAILS on purpose. Read each failure message.
 * <pre>mvn test -pl module-07 -Dtest=JsonFailuresDemoTest -DexcludedGroups=none</pre>
 * Each test expects JSON to look the way a hand-written REST API often does, which the proto3 JSON mapping does not
 * do. The run ends with {@code BUILD FAILURE} and five failed tests. That is the expected result.
 */
@Tag("expected-failure-tests")
class JsonFailuresDemoTest {

    private static final ConsentJson JSON = ConsentJson.strict();

    @Test
    void expectingInt64AsANumber() {
        // expected: <{"maxAmountCents":50000}> but was: <{"maxAmountCents":"50000"}>
        assertEquals("{\"maxAmountCents\":50000}", JSON.print(Consent.newBuilder().setMaxAmountCents(50_000)));
    }

    @Test
    void expectingSnakeCaseKeys() {
        // expected: <{"consent_id":"con-1"}> but was: <{"consentId":"con-1"}>
        assertEquals("{\"consent_id\":\"con-1\"}", JSON.print(Consent.newBuilder().setConsentId("con-1")));
    }

    @Test
    void expectingDefaultsInTheOutput() {
        // expected: <{"consentId":"con-1","frequencyPerDay":0}> but was: <{"consentId":"con-1"}>
        assertEquals("{\"consentId\":\"con-1\",\"frequencyPerDay\":0}",
                JSON.print(Consent.newBuilder().setConsentId("con-1").setFrequencyPerDay(0)));
    }

    @Test
    void sendingAnUnknownField() {
        // InvalidConsentJsonException: Cannot find field: consentStatus in message javanibble.consents.v1.Consent
        JSON.parseConsent("{\"consentStatus\": \"CONSENT_STATUS_AUTHORISED\"}");
    }

    @Test
    void printingAnAnyWithoutARegistry() throws Exception {
        ConsentEvent event = ConsentEvent.newBuilder().setPayload(Any.pack(SampleConsents.minimal())).build();

        // InvalidProtocolBufferException: Cannot find type for url: type.googleapis.com/javanibble.consents.v1.Consent
        JsonFormat.printer().print(event);
    }
}
