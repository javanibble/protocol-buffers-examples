package com.javanibble.module_08.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.TextFormat;
import org.junit.jupiter.api.Test;

import com.javanibble.module_08.support.SampleTokens;
import com.javanibble.oauth.v1.TokenRequest;
import com.javanibble.oauth.v1.TokenResponse;

/**
 * Module 8.4 lab – {@code DynamicMessage}: a message built from a descriptor, with no generated class.
 * <ul>
 *   <li>{@code DynamicMessage.newBuilder(descriptor)} builds through the reflection API of Section 2.</li>
 *   <li>Its bytes are the same as the generated class's, so the two can read each other.</li>
 *   <li>{@code equals} compares the descriptor and the field values, so a dynamic message can equal a generated one.</li>
 * </ul>
 * Use DynamicMessage when the schema only arrives at runtime (Section 5): gateways, registries, generic tools.
 */
class DynamicMessageTest {

    private static final Descriptor TOKEN_RESPONSE = TokenResponse.getDescriptor();

    @Test
    void buildWithoutTheGeneratedClass() throws Exception {
        DynamicMessage dynamic = DynamicMessage.newBuilder(TOKEN_RESPONSE)
                .setField(TOKEN_RESPONSE.findFieldByName("token_type"), "Bearer")
                .setField(TOKEN_RESPONSE.findFieldByName("expires_in"), 3_600)
                .build();

        TokenResponse generated = TokenResponse.parseFrom(dynamic.toByteArray());   // same bytes

        assertEquals("Bearer", generated.getTokenType());
        assertEquals(3_600, generated.getExpiresIn());
    }

    @Test
    void readGeneratedBytesDynamically() throws Exception {
        DynamicMessage dynamic = DynamicMessage.parseFrom(TOKEN_RESPONSE, SampleTokens.bearer().toByteArray());

        assertEquals("Bearer", dynamic.getField(TOKEN_RESPONSE.findFieldByName("token_type")));
        assertEquals(SampleTokens.bearer().toString(), dynamic.toString());          // the same text format
    }

    @Test
    void equalToTheGeneratedMessageWithTheSameContent() throws Exception {
        DynamicMessage dynamic = DynamicMessage.parseFrom(TOKEN_RESPONSE, SampleTokens.bearer().toByteArray());

        assertEquals(SampleTokens.bearer(), dynamic);                // different classes, same descriptor and values
        assertNotEquals(SampleTokens.bearer().getClass(), dynamic.getClass());
    }

    @Test
    void unknownNamesReturnNull() {
        assertNull(TOKEN_RESPONSE.findFieldByName("acess_token"));                   // a typo is not an error ...
    }

    @Test
    void aFieldOfAnotherTypeIsRejected() {
        var otherField = TokenRequest.getDescriptor().findFieldByName("code");

        // ... but using a field of another message type is
        assertThrows(IllegalArgumentException.class,
                () -> DynamicMessage.newBuilder(TOKEN_RESPONSE).setField(otherField, "x"));
    }

    @Test
    void textFormatWorksDynamically() throws Exception {
        DynamicMessage.Builder builder = DynamicMessage.newBuilder(TOKEN_RESPONSE);

        TextFormat.merge("token_type: \"Bearer\" expires_in: 60", builder);

        assertInstanceOf(DynamicMessage.class, builder.build());
        assertEquals(60, builder.getField(TOKEN_RESPONSE.findFieldByName("expires_in")));
    }
}
