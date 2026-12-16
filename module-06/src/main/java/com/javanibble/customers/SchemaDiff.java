package com.javanibble.customers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Descriptors.FieldDescriptor.Type;

/**
 * Compares two versions of a message, field number by field number, and says which changes are safe on the wire.
 * <p>
 * The rules are the ones in the protobuf language guide's "Updating a Message Type": some type changes keep the same
 * wire format (int32 → int64), others do not (int32 → sint32, string → int64). A rename is safe for binary data but
 * not for JSON or text format. A removed field must be reserved, or a later change may reuse its number. It is a tiny
 * version of what tools such as {@code buf breaking} do in CI (Module 6.6).
 */
public final class SchemaDiff {

    public enum Kind { ADDED, REMOVED_AND_RESERVED, REMOVED_NOT_RESERVED, RENAMED, TYPE_CHANGED, CARDINALITY_CHANGED }

    /** One change to one field number. {@code wireSafe} is false when old and new code would disagree on the bytes. */
    public record Change(int number, Kind kind, boolean wireSafe, String detail) {
    }

    // Groups of types that share a wire encoding: a value written as one reads correctly as another of the group.
    private static final List<Set<Type>> COMPATIBLE = List.of(
            Set.of(Type.INT32, Type.UINT32, Type.INT64, Type.UINT64, Type.BOOL, Type.ENUM),
            Set.of(Type.SINT32, Type.SINT64),
            Set.of(Type.FIXED32, Type.SFIXED32),
            Set.of(Type.FIXED64, Type.SFIXED64),
            Set.of(Type.STRING, Type.BYTES, Type.MESSAGE));

    private SchemaDiff() {
    }

    public static List<Change> compare(Descriptor before, Descriptor after) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        List<Change> changes = new ArrayList<>();
        for (FieldDescriptor old : before.getFields()) {
            FieldDescriptor now = after.findFieldByNumber(old.getNumber());
            if (now == null) {
                boolean reserved = after.isReservedNumber(old.getNumber());
                changes.add(new Change(old.getNumber(),
                        reserved ? Kind.REMOVED_AND_RESERVED : Kind.REMOVED_NOT_RESERVED, reserved,
                        old.getName() + (reserved ? " removed, number reserved" : " removed, number NOT reserved")));
                continue;
            }
            if (!old.getName().equals(now.getName())) {
                changes.add(new Change(old.getNumber(), Kind.RENAMED, true,
                        old.getName() + " -> " + now.getName() + " (breaks JSON and text format)"));
            }
            if (old.getType() != now.getType()) {
                changes.add(new Change(old.getNumber(), Kind.TYPE_CHANGED, compatible(old.getType(), now.getType()),
                        now.getName() + ": " + typeName(old) + " -> " + typeName(now)));
            }
            if (old.isRepeated() != now.isRepeated()) {
                boolean lengthDelimited = old.getType().getJavaType() == FieldDescriptor.JavaType.STRING
                        || old.getType().getJavaType() == FieldDescriptor.JavaType.BYTE_STRING
                        || old.getType().getJavaType() == FieldDescriptor.JavaType.MESSAGE;
                changes.add(new Change(old.getNumber(), Kind.CARDINALITY_CHANGED, lengthDelimited,
                        now.getName() + ": " + (old.isRepeated() ? "repeated -> singular" : "singular -> repeated")));
            }
        }
        for (FieldDescriptor now : after.getFields()) {
            if (before.findFieldByNumber(now.getNumber()) == null) {
                changes.add(new Change(now.getNumber(), Kind.ADDED, true, now.getName() + " added"));
            }
        }
        changes.sort(Comparator.comparingInt(Change::number).thenComparing(Change::kind));
        return List.copyOf(changes);
    }

    /** Only the changes that old and new code would read differently. */
    public static List<Change> breaking(Descriptor before, Descriptor after) {
        return compare(before, after).stream().filter(change -> !change.wireSafe()).toList();
    }

    private static boolean compatible(Type a, Type b) {
        return COMPATIBLE.stream().anyMatch(group -> group.contains(a) && group.contains(b));
    }

    private static String typeName(FieldDescriptor field) {
        return field.getType().name().toLowerCase();
    }
}
