package com.javanibble.module_08.section_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.protobuf.DescriptorProtos.FileDescriptorSet;
import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.Empty;
import com.google.protobuf.ExtensionRegistry;
import org.junit.jupiter.api.Test;

import com.javanibble.module_08.support.SampleTokens;
import com.javanibble.oauth.DescriptorCatalog;
import com.javanibble.oauth.SensitiveFieldMasker;
import com.javanibble.oauth.v1.OptionsProto;
import com.javanibble.oauth.v1.TokenProto;
import com.javanibble.oauth.v1.TokenRequest;

/**
 * Module 8.5 lab – descriptor sets: compiled schemas you can ship and load.
 * <ul>
 *   <li>protoc can write a {@code FileDescriptorSet} next to the Java code (see this module's {@code pom.xml}).</li>
 *   <li>A set is a protobuf message holding {@code FileDescriptorProto}s; {@code FileDescriptor.buildFrom} makes them live.</li>
 *   <li>With imports included, the set is self-contained, down to {@code google/protobuf/empty.proto}.</li>
 *   <li>A loaded descriptor plus {@code DynamicMessage} reads bytes without any generated class.</li>
 *   <li>Custom options are extensions: parse the set with an {@code ExtensionRegistry}, or they stay unknown fields.</li>
 * </ul>
 * Schema registries, API gateways and gRPC server reflection all pass schemas around this way.
 */
class DescriptorSetTest {

    private static final DescriptorCatalog CATALOG = DescriptorCatalog.fromClasspath("/descriptors/oauth.desc");

    @Test
    void theBuildWroteASelfContainedSet() {
        assertEquals(List.of("google/protobuf/empty.proto", "google/protobuf/descriptor.proto",
                "oauth/v1/options.proto", "oauth/v1/token.proto"), CATALOG.fileNames());   // dependencies first
    }

    @Test
    void itHoldsEveryMessageType() {
        List<String> types = CATALOG.messageTypes();

        assertTrue(types.contains("javanibble.oauth.v1.TokenRequest"));
        assertTrue(types.contains("google.protobuf.Empty"));
    }

    @Test
    void parseBytesWithoutTheGeneratedClass() throws Exception {
        byte[] bytes = SampleTokens.codeRequest().toByteArray();

        DynamicMessage request = CATALOG.parse("javanibble.oauth.v1.TokenRequest", bytes);

        Descriptor type = request.getDescriptorForType();
        assertEquals(SampleTokens.CODE, request.getField(type.findFieldByName("code")));
        assertEquals(SampleTokens.codeRequest().toString(), request.toString());
    }

    @Test
    void aLoadedDescriptorDescribesTheSameType() {
        Descriptor loaded = CATALOG.findMessage("javanibble.oauth.v1.TokenRequest");

        assertNotSame(TokenRequest.getDescriptor(), loaded);                     // another object ...
        assertEquals(TokenRequest.getDescriptor().getFullName(), loaded.getFullName());
        assertEquals(fieldNames(TokenRequest.getDescriptor()), fieldNames(loaded));  // ... the same fields
        assertEquals("redirectUri", loaded.toProto().getField(4).getJsonName());      // protoc fills in json_name
    }

    private static List<String> fieldNames(Descriptor descriptor) {
        return descriptor.getFields().stream().map(FieldDescriptor::getName).toList();
    }

    @Test
    void customOptionsNeedAnExtensionRegistry() {
        FieldDescriptor code = CATALOG.findMessage("javanibble.oauth.v1.TokenRequest").findFieldByName("code");

        assertFalse(SensitiveFieldMasker.isSensitive(code));                          // the option is not seen ...
        assertTrue(code.getOptions().getUnknownFields().hasField(50001));             // ... it is an unknown field
    }

    @Test
    void withTheRegistryTheOptionsAreReadable() {
        ExtensionRegistry registry = ExtensionRegistry.newInstance();
        OptionsProto.registerAllExtensions(registry);
        DescriptorCatalog catalog = DescriptorCatalog.fromClasspath("/descriptors/oauth.desc", registry);

        FieldDescriptor code = catalog.findMessage("javanibble.oauth.v1.TokenRequest").findFieldByName("code");

        assertTrue(SensitiveFieldMasker.isSensitive(code));
    }

    @Test
    void anUnknownTypeIsAnError() {
        var e = assertThrows(IllegalArgumentException.class, () -> CATALOG.findMessage("javanibble.oauth.v1.Nope"));

        assertEquals("unknown message type javanibble.oauth.v1.Nope", e.getMessage());
    }

    @Test
    void buildASetFromGeneratedCode() {
        FileDescriptorSet set = FileDescriptorSet.newBuilder()
                .addFile(Empty.getDescriptor().getFile().toProto())
                .addFile(TokenProto.getDescriptor().getDependencies().get(1).getDependencies().getFirst().toProto())
                .addFile(TokenProto.getDescriptor().getDependencies().get(1).toProto())
                .addFile(TokenProto.getDescriptor().toProto())
                .build();

        DescriptorCatalog catalog = DescriptorCatalog.of(set);                  // the same, without a file

        assertEquals(CATALOG.messageTypes().size(), catalog.messageTypes().size());
    }
}
