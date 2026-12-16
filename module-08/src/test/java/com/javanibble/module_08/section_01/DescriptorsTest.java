package com.javanibble.module_08.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.protobuf.DescriptorProtos.DescriptorProto;
import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.EnumDescriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Descriptors.FileDescriptor;
import com.google.protobuf.Descriptors.MethodDescriptor;
import com.google.protobuf.Descriptors.ServiceDescriptor;
import com.google.protobuf.Empty;
import org.junit.jupiter.api.Test;

import com.javanibble.oauth.v1.GrantType;
import com.javanibble.oauth.v1.TokenProto;
import com.javanibble.oauth.v1.TokenRequest;
import com.javanibble.oauth.v1.TokenResponse;

/**
 * Module 8.1 lab – descriptors: the schema, available at runtime.
 * <ul>
 *   <li>{@code FileDescriptor}: one {@code .proto} file, its package, imports, messages, enums and services.</li>
 *   <li>{@code Descriptor}: one message type; {@code FieldDescriptor}: one field, with number, type and options.</li>
 *   <li>{@code EnumDescriptor} and {@code ServiceDescriptor} describe enums and RPC services.</li>
 *   <li>Every descriptor converts to a {@code ...Proto} message: the schema is itself protobuf data.</li>
 * </ul>
 * Generated code is built on descriptors; generic code (Sections 2 to 5) reads them instead of generated methods.
 */
class DescriptorsTest {

    @Test
    void aFileDescriptorDescribesTheProtoFile() {
        FileDescriptor file = TokenProto.getDescriptor();

        assertEquals("oauth/v1/token.proto", file.getName());
        assertEquals("javanibble.oauth.v1", file.getPackage());
        assertEquals(List.of("google/protobuf/empty.proto", "oauth/v1/options.proto"),
                file.getDependencies().stream().map(FileDescriptor::getName).toList());
        assertEquals(List.of("ClientCredentials", "TokenRequest", "TokenResponse", "RevokeRequest"),
                file.getMessageTypes().stream().map(Descriptor::getName).toList());
    }

    @Test
    void aFieldDescriptorDescribesOneField() {
        FieldDescriptor scopes = TokenRequest.getDescriptor().findFieldByName("scopes");

        assertEquals(3, scopes.getNumber());
        assertEquals(FieldDescriptor.Type.STRING, scopes.getType());
        assertTrue(scopes.isRepeated());
        assertEquals("javanibble.oauth.v1.TokenRequest.scopes", scopes.getFullName());
        assertSame(scopes, TokenRequest.getDescriptor().findFieldByNumber(3));
    }

    @Test
    void messageFieldsPointToTheirType() {
        FieldDescriptor client = TokenRequest.getDescriptor().findFieldByName("client");

        assertEquals(FieldDescriptor.JavaType.MESSAGE, client.getJavaType());
        assertEquals("javanibble.oauth.v1.ClientCredentials", client.getMessageType().getFullName());
    }

    @Test
    void enumDescriptors() {
        EnumDescriptor grantType = GrantType.getDescriptor();

        assertEquals(4, grantType.getValues().size());
        assertEquals("GRANT_TYPE_CLIENT_CREDENTIALS", grantType.findValueByNumber(2).getName());
        assertSame(grantType, TokenRequest.getDescriptor().findFieldByName("grant_type").getEnumType());
    }

    @Test
    void servicesAreDescribedToo() {
        ServiceDescriptor service = TokenProto.getDescriptor().findServiceByName("TokenService");

        MethodDescriptor issue = service.findMethodByName("IssueToken");
        MethodDescriptor revoke = service.findMethodByName("RevokeToken");

        assertEquals("javanibble.oauth.v1.TokenService", service.getFullName());
        assertSame(TokenRequest.getDescriptor(), issue.getInputType());
        assertSame(TokenResponse.getDescriptor(), issue.getOutputType());
        assertSame(Empty.getDescriptor(), revoke.getOutputType());          // an RPC returning nothing
    }

    @Test
    void aDescriptorIsAMessageToo() {
        DescriptorProto proto = TokenResponse.getDescriptor().toProto();

        assertEquals("TokenResponse", proto.getName());
        assertEquals(5, proto.getFieldCount());
        assertEquals("access_token", proto.getField(0).getName());
    }
}
