package com.javanibble.module_07.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.util.JsonFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.consents.ConsentJson;
import com.javanibble.consents.InvalidConsentJsonException;
import com.javanibble.consents.v1.Consent;
import com.javanibble.consents.v1.ConsentStatus;
import com.javanibble.consents.v1.Permission;
import com.javanibble.module_07.support.SampleConsents;

/**
 * Module 7.3 lab – {@code JsonFormat.parser()}: generous in what it accepts, strict about what it knows.
 * <ul>
 *   <li>It accepts the lowerCamelCase name and the original proto name of every field.</li>
 *   <li>It accepts enums by name or number, and {@code int64} as a string or a number.</li>
 *   <li>{@code null} means "the default".</li>
 *   <li>Unknown fields are an error, unless you call {@code ignoringUnknownFields()}.</li>
 * </ul>
 * A client should ignore unknown fields so that a server can add new ones; a server may want to be strict.
 */
class JsonParserTest {

    @Test
    void theRoundTripIsExact() {
        ConsentJson json = ConsentJson.strict();

        assertEquals(SampleConsents.authorised(), json.parseConsent(json.print(SampleConsents.authorised())));
    }

    @Test
    void bothNamesAreAccepted() throws Exception {
        Consent.Builder camel = Consent.newBuilder();
        Consent.Builder snake = Consent.newBuilder();

        JsonFormat.parser().merge("{\"consentId\": \"con-1\"}", camel);
        JsonFormat.parser().merge("{\"consent_id\": \"con-1\"}", snake);

        assertEquals(camel.build(), snake.build());
    }

    @Test
    void flexibleValues() {
        Consent consent = ConsentJson.strict().parseConsent("""
                {"status": 2, "permissions": ["PERMISSION_READ_ACCOUNTS", 3], "maxAmountCents": 50000}
                """);                                      // enum by number, a mixed array, int64 as a number

        assertEquals(ConsentStatus.CONSENT_STATUS_AUTHORISED, consent.getStatus());
        assertEquals(List.of(Permission.PERMISSION_READ_ACCOUNTS, Permission.PERMISSION_READ_TRANSACTIONS),
                consent.getPermissionsList());
        assertEquals(50_000, consent.getMaxAmountCents());
    }

    @Test
    void nullMeansTheDefault() {
        Consent consent = ConsentJson.strict().parseConsent("{\"clientId\": null, \"frequencyPerDay\": null}");

        assertEquals(Consent.getDefaultInstance(), consent);
    }

    @Test
    void unknownFieldsAreRejectedByDefault() {
        var e = assertThrows(InvalidConsentJsonException.class,
                () -> ConsentJson.strict().parseConsent("{\"consentId\": \"con-1\", \"foo\": 1}"));

        assertEquals("Cannot find field: foo in message javanibble.consents.v1.Consent", e.getMessage());
    }

    @Test
    void aLenientParserSkipsThem() {
        Consent consent = ConsentJson.lenient().parseConsent("{\"consentId\": \"con-1\", \"foo\": 1}");

        assertEquals("con-1", consent.getConsentId());
    }

    @Test
    void aLenientParserAlsoSkipsUnknownEnumNames() {
        Consent consent = ConsentJson.lenient().parseConsent("""
                {"status": "CONSENT_STATUS_EXPIRED", "permissions": ["PERMISSION_READ_ACCOUNTS", "PERMISSION_PAY"]}
                """);

        assertEquals(ConsentStatus.CONSENT_STATUS_UNSPECIFIED, consent.getStatus());          // left at the default
        assertEquals(List.of(Permission.PERMISSION_READ_ACCOUNTS), consent.getPermissionsList()); // dropped
    }

    @Test
    void wrongValuesAreRejected() {
        var e = assertThrows(InvalidConsentJsonException.class,
                () -> ConsentJson.strict().parseConsent("{\"maxAmountCents\": \"12.5\"}"));

        assertEquals("Not an int64 value: \"12.5\"", e.getMessage());
    }

    @Test
    void mergeFillsFieldsThatAreNotSetYet() throws InvalidProtocolBufferException {
        Consent.Builder builder = SampleConsents.minimal().toBuilder();

        JsonFormat.parser().merge("{\"clientId\": \"fintech-app\"}", builder);

        assertEquals("fintech-app", builder.getClientId());
        assertEquals("con-1", builder.getConsentId());                 // the rest stays
    }

    @Test
    void mergeRefusesFieldsThatAreAlreadySet() {
        Consent.Builder builder = SampleConsents.minimal().toBuilder();   // status is AUTHORISED

        var e = assertThrows(InvalidProtocolBufferException.class,
                () -> JsonFormat.parser().merge("{\"status\": \"CONSENT_STATUS_REVOKED\"}", builder));

        // unlike mergeFrom (Module 1.2), the JSON parser will not overwrite a value
        assertEquals("Field javanibble.consents.v1.Consent.status has already been set.", e.getMessage());
    }
}
