package com.javanibble.ledger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;

/**
 * Compares the resolved behaviour of two versions of a message, field by field (Module 9.3 and 9.5).
 * <p>
 * A migration from proto2 to Editions is safe when nothing but new fields shows up here. A move to proto3 is not: the
 * report lists every lost {@code required}, every lost presence bit, every enum that became open and every repeated
 * field that became packed.
 */
public final class FeatureReport {

    private FeatureReport() {
    }

    /** The resolved features of every field, by field number. */
    public static Map<Integer, FieldFeatures> of(Descriptor message) {
        Objects.requireNonNull(message, "message");
        Map<Integer, FieldFeatures> features = new LinkedHashMap<>();
        for (FieldDescriptor field : message.getFields()) {
            features.put(field.getNumber(), FieldFeatures.of(field));
        }
        return features;
    }

    /** Each difference as {@code "name.feature: before -> after"}, in field-number order. */
    public static List<String> differences(Descriptor before, Descriptor after) {
        Map<Integer, FieldFeatures> old = of(before);
        Map<Integer, FieldFeatures> now = of(after);
        List<String> out = new ArrayList<>();
        for (FieldFeatures field : old.values()) {
            FieldFeatures changed = now.get(field.number());
            if (changed == null) {
                out.add(field.name() + ": removed");
                continue;
            }
            compare(out, field.name() + ".required", field.required(), changed.required());
            compare(out, field.name() + ".presence", field.presence(), changed.presence());
            compare(out, field.name() + ".packed", field.packed(), changed.packed());
            compare(out, field.name() + ".closedEnum", field.closedEnum(), changed.closedEnum());
        }
        for (FieldFeatures field : now.values()) {
            if (!old.containsKey(field.number())) {
                out.add(field.name() + ": added");
            }
        }
        return List.copyOf(out);
    }

    private static void compare(List<String> out, String what, boolean before, boolean after) {
        if (before != after) {
            out.add(what + ": " + before + " -> " + after);
        }
    }
}
