package com.javanibble.oauth;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.Descriptors.EnumValueDescriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Message;

/**
 * Turns any message into a flat map of dotted paths to plain Java values, such as
 * {@code "client.client_id" -> "fintech-app"}.
 * <p>
 * It is the reflection API in one small class (Module 8.2): {@code getAllFields()} gives only the fields that are set,
 * each with its {@code FieldDescriptor}; the descriptor says whether a value is a message to descend into, a list, or
 * an enum (which reflection returns as an {@link EnumValueDescriptor}). Useful for logs, metrics and diffs.
 */
public final class MessageFlattener {

    private MessageFlattener() {
    }

    public static Map<String, Object> flatten(Message message) {
        Objects.requireNonNull(message, "message");
        Map<String, Object> out = new LinkedHashMap<>();
        flatten("", message, out);
        return out;
    }

    private static void flatten(String prefix, Message message, Map<String, Object> out) {
        for (Map.Entry<FieldDescriptor, Object> entry : message.getAllFields().entrySet()) {
            FieldDescriptor field = entry.getKey();
            String path = prefix + field.getName();
            Object value = entry.getValue();
            if (field.isRepeated()) {
                out.put(path, ((List<?>) value).stream().map(MessageFlattener::plain).toList());
            } else if (value instanceof Message nested) {
                flatten(path + ".", nested, out);
            } else {
                out.put(path, plain(value));
            }
        }
    }

    private static Object plain(Object value) {
        return value instanceof EnumValueDescriptor enumValue ? enumValue.getName() : value;
    }
}
