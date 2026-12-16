package com.javanibble.oauth;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.DescriptorProtos.FileDescriptorProto;
import com.google.protobuf.DescriptorProtos.FileDescriptorSet;
import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.DescriptorValidationException;
import com.google.protobuf.Descriptors.FileDescriptor;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.ExtensionRegistry;
import com.google.protobuf.InvalidProtocolBufferException;

/**
 * Schemas loaded at runtime from a {@link FileDescriptorSet}, the compiled form of {@code .proto} files.
 * <p>
 * protoc writes the set during the build (see this module's {@code pom.xml}), and it is itself a protobuf message. The
 * catalog turns each {@link FileDescriptorProto} into a live {@link FileDescriptor}, in dependency order, and can
 * then parse bytes of any type it holds into a {@link DynamicMessage}, without generated classes (Module 8.4, 8.5).
 * This is how gateways, schema registries and tools such as grpcurl work with types they were not compiled with.
 * Custom options are extensions, so they are only readable if the set is parsed with an {@link ExtensionRegistry}
 * that knows them (Module 8.5).
 */
public final class DescriptorCatalog {

    private final Map<String, FileDescriptor> files = new LinkedHashMap<>();

    private DescriptorCatalog(FileDescriptorSet set) {
        Map<String, FileDescriptorProto> protos = new LinkedHashMap<>();
        for (FileDescriptorProto proto : set.getFileList()) {
            protos.put(proto.getName(), proto);
        }
        for (String name : protos.keySet()) {
            build(name, protos);
        }
    }

    /**
     * Loads a descriptor set from the classpath, such as {@code "/descriptors/oauth.desc"}. Custom options stay unknown
     * fields of the options messages, so {@code getExtension} cannot see them.
     */
    public static DescriptorCatalog fromClasspath(String resource) {
        return fromClasspath(resource, ExtensionRegistry.getEmptyRegistry());
    }

    /** Loads a descriptor set and parses the custom options that {@code registry} knows into real extensions. */
    public static DescriptorCatalog fromClasspath(String resource, ExtensionRegistry registry) {
        Objects.requireNonNull(registry, "registry");
        try (InputStream in = DescriptorCatalog.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException("no descriptor set on the classpath at " + resource);
            }
            return new DescriptorCatalog(FileDescriptorSet.parseFrom(in, registry));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static DescriptorCatalog of(FileDescriptorSet set) {
        return new DescriptorCatalog(Objects.requireNonNull(set, "set"));
    }

    /** The {@code .proto} file names in the set, such as {@code "oauth/v1/token.proto"}. */
    public List<String> fileNames() {
        return List.copyOf(files.keySet());
    }

    /** Every top-level message type, by full name. */
    public List<String> messageTypes() {
        List<String> names = new ArrayList<>();
        for (FileDescriptor file : files.values()) {
            file.getMessageTypes().forEach(type -> names.add(type.getFullName()));
        }
        return List.copyOf(names);
    }

    public Descriptor findMessage(String fullName) {
        for (FileDescriptor file : files.values()) {
            Descriptor found = file.findMessageTypeByName(fullName.substring(fullName.lastIndexOf('.') + 1));
            if (found != null && found.getFullName().equals(fullName)) {
                return found;
            }
        }
        throw new IllegalArgumentException("unknown message type " + fullName);
    }

    /** Parses bytes of the named type without its generated class. */
    public DynamicMessage parse(String fullName, byte[] bytes) throws InvalidProtocolBufferException {
        return DynamicMessage.parseFrom(findMessage(fullName), bytes);
    }

    private FileDescriptor build(String name, Map<String, FileDescriptorProto> protos) {
        FileDescriptor built = files.get(name);
        if (built != null) {
            return built;
        }
        FileDescriptorProto proto = protos.get(name);
        if (proto == null) {
            throw new IllegalStateException("the set does not contain " + name + "; build it with includeImports");
        }
        List<FileDescriptor> dependencies = new ArrayList<>();
        for (String dependency : proto.getDependencyList()) {
            dependencies.add(build(dependency, protos));              // dependencies first
        }
        try {
            FileDescriptor file = FileDescriptor.buildFrom(proto, dependencies.toArray(FileDescriptor[]::new));
            files.put(name, file);
            return file;
        } catch (DescriptorValidationException e) {
            throw new IllegalStateException("invalid descriptor " + name, e);
        }
    }
}
