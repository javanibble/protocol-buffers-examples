package com.javanibble.module_07.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.util.JsonFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.consents.ConsentJson;
import com.javanibble.consents.InvalidConsentJsonException;
import com.javanibble.consents.v1.Consent;

/**
 * Module 7.5 lab – field names in JSON, {@code json_name}, and oneofs.
 * <ul>
 *   <li>{@code [json_name = "thirdPartyName"]} replaces the generated lowerCamelCase name in JSON only.</li>
 *   <li>The parser accepts the JSON name and the proto name, but not the default camelCase name it replaced.</li>
 *   <li>Only the oneof member that is set appears; two members in one JSON object is an error.</li>
 * </ul>
 * {@code json_name} lets the JSON follow a partner's naming without renaming the proto field (which would break
 * the text format).
 */
class JsonNamesTest {

    private static final ConsentJson JSON = ConsentJson.strict();

    @Test
    void theDescriptorKnowsTheJsonName() {
        FieldDescriptor tppName = Consent.getDescriptor().findFieldByName("tpp_name");
        FieldDescriptor clientId = Consent.getDescriptor().findFieldByName("client_id");

        assertEquals("thirdPartyName", tppName.getJsonName());
        assertEquals("clientId", clientId.getJsonName());                   // generated from the proto name
    }

    @Test
    void jsonNameIsUsedWhenPrinting() {
        assertEquals("{\"thirdPartyName\":\"Budget Buddy\"}",
                JSON.print(Consent.newBuilder().setTppName("Budget Buddy")));
    }

    @Test
    void theParserAcceptsTheJsonNameAndTheProtoName() {
        Consent expected = Consent.newBuilder().setTppName("Budget Buddy").build();

        assertEquals(expected, JSON.parseConsent("{\"thirdPartyName\": \"Budget Buddy\"}"));
        assertEquals(expected, JSON.parseConsent("{\"tpp_name\": \"Budget Buddy\"}"));
        assertThrows(InvalidConsentJsonException.class, () -> JSON.parseConsent("{\"tppName\": \"Budget Buddy\"}"));
    }

    @Test
    void preservingProtoFieldNamesIgnoresJsonName() throws Exception {
        String json = JsonFormat.printer().preservingProtoFieldNames().omittingInsignificantWhitespace()
                .print(Consent.newBuilder().setTppName("Budget Buddy"));

        assertEquals("{\"tpp_name\":\"Budget Buddy\"}", json);
    }

    @Test
    void onlyTheSetOneofMemberAppears() {
        assertEquals("{\"allAccounts\":false}", JSON.print(Consent.newBuilder().setAllAccounts(false)));  // even false
    }

    @Test
    void twoOneofMembersAreAnError() {
        var e = assertThrows(InvalidConsentJsonException.class,
                () -> JSON.parseConsent("{\"accountId\": \"acc-1001\", \"allAccounts\": true}"));

        assertTrue(e.getMessage().startsWith("Cannot set field javanibble.consents.v1.Consent.all_accounts because "
                + "another field javanibble.consents.v1.Consent.account_id belonging to the same oneof"));
    }
}
