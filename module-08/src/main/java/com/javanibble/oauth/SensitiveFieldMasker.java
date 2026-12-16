package com.javanibble.oauth;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.ByteString;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Message;
import com.google.protobuf.TextFormat;

import com.javanibble.oauth.v1.OptionsProto;

/**
 * Hides every field marked {@code [(sensitive) = true]}, in any message, at any depth.
 * <p>
 * The masker knows no message type: it walks {@code getAllFields()} with the reflection API (Module 8.2) and reads the
 * custom options {@code sensitive} and {@code mask_with} from each field's descriptor (Module 8.3). A new secret field
 * in any schema is masked as soon as it carries the option, without a code change here.
 */
public final class SensitiveFieldMasker {

    public static final String DEFAULT_MASK = "****";

    private SensitiveFieldMasker() {
    }

    /** A copy of {@code message} with every sensitive string replaced by its mask and every sensitive bytes cleared. */
    @SuppressWarnings("unchecked")
    public static <T extends Message> T mask(T message) {
        Objects.requireNonNull(message, "message");
        Message.Builder builder = message.toBuilder();
        for (Map.Entry<FieldDescriptor, Object> entry : message.getAllFields().entrySet()) {
            FieldDescriptor field = entry.getKey();
            if (isSensitive(field)) {
                builder.setField(field, maskFor(field));
            } else if (field.getJavaType() == FieldDescriptor.JavaType.MESSAGE) {
                if (field.isRepeated()) {
                    List<?> values = (List<?>) entry.getValue();
                    for (int i = 0; i < values.size(); i++) {
                        builder.setRepeatedField(field, i, mask((Message) values.get(i)));
                    }
                } else {
                    builder.setField(field, mask((Message) entry.getValue()));
                }
            }
        }
        return (T) builder.build();
    }

    /** The masked message on one line, safe for a log. */
    public static String toLogLine(Message message) {
        return TextFormat.printer().emittingSingleLine(true).printToString(mask(message));
    }

    public static boolean isSensitive(FieldDescriptor field) {
        return field.getOptions().getExtension(OptionsProto.sensitive);
    }

    private static Object maskFor(FieldDescriptor field) {
        return switch (field.getJavaType()) {
            case STRING -> {
                String maskWith = field.getOptions().getExtension(OptionsProto.maskWith);
                yield maskWith.isEmpty() ? DEFAULT_MASK : maskWith;
            }
            case BYTE_STRING -> ByteString.EMPTY;
            default -> throw new IllegalStateException(
                    field.getFullName() + " is marked sensitive, but only string and bytes fields can be masked");
        };
    }
}
