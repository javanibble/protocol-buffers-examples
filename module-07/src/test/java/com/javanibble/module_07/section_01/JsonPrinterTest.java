package com.javanibble.module_07.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.util.JsonFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.consents.ConsentJson;
import com.javanibble.module_07.support.SampleConsents;

/**
 * Module 7.1 lab – the proto3 JSON mapping, as {@code JsonFormat.printer()} writes it.
 * <ul>
 *   <li>Field names become lowerCamelCase: {@code consent_id} is {@code "consentId"}.</li>
 *   <li>Enums are written by name; {@code int64} is a JSON <em>string</em>; {@code int32} is a number.</li>
 *   <li>{@code bytes} are Base64; maps are objects; repeated fields are arrays.</li>
 *   <li>Fields without presence that hold their default are left out, as in binary.</li>
 * </ul>
 * JSON is for systems that can't use the binary format: browsers, partners, logs. It is larger and slower to parse,
 * and it depends on field names, so renaming a field breaks it (Module 6.6).
 */
class JsonPrinterTest {

    @Test
    void theDefaultPrinter() throws Exception {
        String json = JsonFormat.printer().print(SampleConsents.authorised());

        assertEquals("""
                {
                  "consentId": "con-1",
                  "clientId": "fintech-app",
                  "status": "CONSENT_STATUS_AUTHORISED",
                  "permissions": ["PERMISSION_READ_ACCOUNTS", "PERMISSION_READ_BALANCES"],
                  "createdAt": "2026-03-01T09:00:00Z",
                  "validity": "7776000s",
                  "maxAmountCents": "50000",
                  "frequencyPerDay": 4,
                  "signature": "c2ln",
                  "metadata": {
                    "channel": "mobile"
                  },
                  "thirdPartyName": "Budget Buddy",
                  "accountId": "acc-1001"
                }""", json);
    }

    @Test
    void int64IsAStringAndInt32IsANumber() {
        String json = ConsentJson.strict().print(SampleConsents.authorised());

        assertFalse(json.contains("\"maxAmountCents\":50000"));      // never a bare number ...
        assertTrue(json.contains("\"maxAmountCents\":\"50000\""));   // ... JavaScript would lose precision above 2^53
        assertTrue(json.contains("\"frequencyPerDay\":4"));
    }

    @Test
    void defaultsAreLeftOut() {
        String json = ConsentJson.strict().print(SampleConsents.minimal());

        assertEquals("{\"consentId\":\"con-1\",\"status\":\"CONSENT_STATUS_AUTHORISED\","
                + "\"permissions\":[\"PERMISSION_READ_ACCOUNTS\"]}", json);
    }

    @Test
    void keysFollowFieldNumberOrder() {
        String json = ConsentJson.strict().print(SampleConsents.authorised());

        // consent_id = 1 comes first, account_id = 17 last, whatever order the setters ran in
        assertTrue(json.startsWith("{\"consentId\""));
        assertTrue(json.endsWith("\"accountId\":\"acc-1001\"}"));
    }

    @Test
    void theCodecPrintsOneLine() {
        String json = ConsentJson.strict().print(SampleConsents.minimal());

        assertFalse(json.contains("\n"));                              // omittingInsignificantWhitespace()
    }
}
