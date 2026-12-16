package com.javanibble.ledger;

import com.google.protobuf.Descriptors.FieldDescriptor;

/**
 * How one field behaves once protoc has resolved its syntax or features (Module 9.3).
 * <p>
 * proto2, proto3 and Editions spell these choices differently, but they all end up as the same four answers, which is
 * what makes two schema versions comparable (Module 9.5).
 *
 * @param required   proto2 {@code required}, or {@code field_presence = LEGACY_REQUIRED}
 * @param presence   whether the field tracks "set" apart from "holds the default"
 * @param packed     whether a repeated scalar is written as one length-delimited block
 * @param closedEnum whether an unknown enum number is moved to the unknown fields; {@code false} for other types
 */
public record FieldFeatures(int number, String name, boolean required, boolean presence, boolean packed,
                            boolean closedEnum) {

    public static FieldFeatures of(FieldDescriptor field) {
        boolean closed = field.getJavaType() == FieldDescriptor.JavaType.ENUM && field.getEnumType().isClosed();
        return new FieldFeatures(field.getNumber(), field.getName(), field.isRequired(), field.hasPresence(),
                field.isPacked(), closed);
    }
}
