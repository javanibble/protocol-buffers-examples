package com.javanibble.module_08.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.EnumValueDescriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Message;
import org.junit.jupiter.api.Test;

import com.javanibble.module_08.support.SampleTokens;
import com.javanibble.oauth.MessageFlattener;
import com.javanibble.oauth.v1.TokenRequest;
import com.javanibble.oauth.v1.TokenResponse;

/**
 * Module 8.2 lab – the reflection API: read and write fields through descriptors.
 * <ul>
 *   <li>{@code getField(fd)}, {@code hasField(fd)} and {@code getAllFields()} read any message.</li>
 *   <li>{@code builder.setField(fd, value)}, {@code addRepeatedField} and {@code clearField} write it.</li>
 *   <li>Values come back as Java objects: {@code String}, {@code Integer}, {@code List}, {@code Message} and, for enums,
 *       {@code EnumValueDescriptor}.</li>
 * </ul>
 * Reflection is slower than generated getters and is checked at runtime only. Use it for generic tools (masking,
 * mapping, diffing), not for ordinary business code.
 */
class ReflectionTest {

    private static final Descriptor TOKEN_RESPONSE = TokenResponse.getDescriptor();

    @Test
    void readAFieldByDescriptor() {
        Message response = SampleTokens.bearer();                            // as a plain Message
        FieldDescriptor tokenType = TOKEN_RESPONSE.findFieldByName("token_type");

        assertEquals("Bearer", response.getField(tokenType));
        assertTrue(response.hasField(tokenType));
    }

    @Test
    void getAllFieldsHasOnlyTheSetFields() {
        TokenResponse response = TokenResponse.newBuilder().setTokenType("Bearer").setExpiresIn(60).build();

        Map<FieldDescriptor, Object> fields = response.getAllFields();

        assertEquals(List.of("token_type", "expires_in"), fields.keySet().stream().map(FieldDescriptor::getName).toList());
    }

    @Test
    void writeThroughTheBuilder() {
        Message.Builder builder = TokenResponse.newBuilder();

        builder.setField(TOKEN_RESPONSE.findFieldByName("expires_in"), 3_600);
        builder.addRepeatedField(TOKEN_RESPONSE.findFieldByName("scopes"), "accounts");

        TokenResponse response = (TokenResponse) builder.build();
        assertEquals(3_600, response.getExpiresIn());
        assertEquals(List.of("accounts"), response.getScopesList());
    }

    @Test
    void theValueTypeMustMatch() {
        Message.Builder builder = TokenResponse.newBuilder();
        FieldDescriptor expiresIn = TOKEN_RESPONSE.findFieldByName("expires_in");

        // checked at runtime, not by the compiler
        assertThrows(IllegalArgumentException.class, () -> builder.setField(expiresIn, "3600"));
    }

    @Test
    void enumsComeBackAsValueDescriptors() {
        FieldDescriptor grantType = TokenRequest.getDescriptor().findFieldByName("grant_type");

        Object value = SampleTokens.codeRequest().getField(grantType);

        assertEquals("GRANT_TYPE_AUTHORIZATION_CODE", ((EnumValueDescriptor) value).getName());
    }

    @Test
    void clearAFieldGenerically() {
        Message.Builder builder = SampleTokens.bearer().toBuilder();

        builder.clearField(TOKEN_RESPONSE.findFieldByName("refresh_token"));

        assertFalse(builder.build().hasField(TOKEN_RESPONSE.findFieldByName("refresh_token")));
    }

    @Test
    void oneGenericMethodForEveryType() {
        assertEquals(Map.of(
                        "grant_type", "GRANT_TYPE_AUTHORIZATION_CODE",
                        "client.client_id", "fintech-app",
                        "client.client_secret", SampleTokens.CLIENT_SECRET,
                        "scopes", List.of("accounts", "payments"),
                        "code", SampleTokens.CODE,
                        "redirect_uri", "https://fintech.example/callback"),
                MessageFlattener.flatten(SampleTokens.codeRequest()));
        assertEquals(3_600, MessageFlattener.flatten(SampleTokens.bearer()).get("expires_in"));
    }
}
