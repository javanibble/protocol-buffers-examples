package com.javanibble.module_08.section_03;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.protobuf.Descriptors.FieldDescriptor;
import org.junit.jupiter.api.Test;

import com.javanibble.module_08.support.SampleTokens;
import com.javanibble.oauth.SensitiveFieldMasker;
import com.javanibble.oauth.v1.OptionsProto;
import com.javanibble.oauth.v1.RevokeRequest;
import com.javanibble.oauth.v1.TokenRequest;
import com.javanibble.oauth.v1.TokenResponse;

/**
 * Module 8.3 lab – custom options: your own metadata in the schema.
 * <ul>
 *   <li>A custom option extends {@code google.protobuf.FieldOptions} (or MessageOptions, ...) in a {@code .proto} file.</li>
 *   <li>Code reads it with {@code descriptor.getOptions().getExtension(OptionsProto.sensitive)}.</li>
 *   <li>Combined with reflection, one generic class can act on every message that uses the option.</li>
 * </ul>
 * Options are how tools such as protovalidate and gRPC gateway attach rules to a schema; the schema stays the single
 * place where the rule is written down.
 */
class CustomOptionsTest {

    @Test
    void readAFieldOption() {
        FieldDescriptor secret = TokenRequest.getDescriptor().findFieldByName("code");
        FieldDescriptor scopes = TokenRequest.getDescriptor().findFieldByName("scopes");

        assertTrue(secret.getOptions().getExtension(OptionsProto.sensitive));
        assertEquals("<code>", secret.getOptions().getExtension(OptionsProto.maskWith));
        assertFalse(scopes.getOptions().getExtension(OptionsProto.sensitive));        // the default: false
    }

    @Test
    void readAMessageOption() {
        assertEquals("token.request", TokenRequest.getDescriptor().getOptions().getExtension(OptionsProto.auditName));
        assertEquals("", RevokeRequest.getDescriptor().getOptions().getExtension(OptionsProto.auditName));
    }

    @Test
    void findEverySensitiveField() {
        List<String> sensitive = TokenRequest.getDescriptor().getFields().stream()
                .filter(SensitiveFieldMasker::isSensitive)
                .map(FieldDescriptor::getName)
                .toList();

        assertEquals(List.of("code", "refresh_token"), sensitive);         // client_secret is one level down
    }

    @Test
    void theMaskerHidesSecretsAtAnyDepth() {
        TokenRequest masked = SensitiveFieldMasker.mask(SampleTokens.codeRequest());

        assertEquals("****", masked.getClient().getClientSecret());        // nested in ClientCredentials
        assertEquals("<code>", masked.getCode());                         // mask_with
        assertEquals("fintech-app", masked.getClient().getClientId());     // not sensitive: kept
    }

    @Test
    void theOriginalIsUntouched() {
        TokenRequest request = SampleTokens.codeRequest();

        SensitiveFieldMasker.mask(request);

        assertEquals(SampleTokens.CLIENT_SECRET, request.getClient().getClientSecret());
    }

    @Test
    void unsetSecretsStayUnset() {
        TokenRequest masked = SensitiveFieldMasker.mask(SampleTokens.codeRequest());

        assertEquals("", masked.getRefreshToken());                        // not set, so nothing to mask
    }

    @Test
    void theSameMaskerWorksForAnyMessage() {
        String line = SensitiveFieldMasker.toLogLine(SampleTokens.bearer());

        assertEquals("access_token: \"****\" token_type: \"Bearer\" expires_in: 3600 refresh_token: \"****\" "
                + "scopes: \"accounts\"", line);
        assertFalse(line.contains(SampleTokens.ACCESS_TOKEN));
        assertEquals(TokenResponse.class, SensitiveFieldMasker.mask(SampleTokens.bearer()).getClass());
    }
}
