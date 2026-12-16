package com.javanibble.events;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.EnumDescriptor;
import com.google.protobuf.Descriptors.EnumValueDescriptor;
import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Descriptors.FileDescriptor;

/**
 * Checks a compiled schema against the house style, using only its descriptors (Module 10.4).
 * <p>
 * protoc accepts every one of these mistakes, so a team needs its own check. Running it on descriptors, in a unit test,
 * means it sees the schema exactly as protoc resolved it, with nested types and map entries included.
 * <table>
 *   <caption>Rules</caption>
 *   <tr><th>Rule</th><th>Checks</th></tr>
 *   <tr><td>PACKAGE_VERSION</td><td>the package ends in a version, such as {@code .v1}</td></tr>
 *   <tr><td>MESSAGE_PASCAL_CASE</td><td>message names are PascalCase</td></tr>
 *   <tr><td>FIELD_SNAKE_CASE</td><td>field names are lower_snake_case</td></tr>
 *   <tr><td>ENUM_ZERO_UNSPECIFIED</td><td>the zero value is {@code <ENUM_NAME>_UNSPECIFIED}</td></tr>
 *   <tr><td>ENUM_VALUE_PREFIX</td><td>every value starts with {@code <ENUM_NAME>_}</td></tr>
 * </table>
 */
public final class SchemaLinter {

    /** One broken rule; {@code element} is the full name of the package, message, field or enum value. */
    public record Violation(String rule, String element) {

        @Override
        public String toString() {
            return rule + ": " + element;
        }
    }

    private static final Pattern VERSIONED_PACKAGE = Pattern.compile(".*\\.v\\d+(alpha\\d*|beta\\d*)?");
    private static final Pattern PASCAL_CASE = Pattern.compile("[A-Z][A-Za-z0-9]*");
    private static final Pattern SNAKE_CASE = Pattern.compile("[a-z][a-z0-9]*(_[a-z0-9]+)*");

    private SchemaLinter() {
    }

    public static List<Violation> lint(FileDescriptor file) {
        Objects.requireNonNull(file, "file");
        List<Violation> violations = new ArrayList<>();
        if (!VERSIONED_PACKAGE.matcher(file.getPackage()).matches()) {
            violations.add(new Violation("PACKAGE_VERSION", file.getPackage()));
        }
        file.getEnumTypes().forEach(type -> lintEnum(type, violations));
        file.getMessageTypes().forEach(type -> lintMessage(type, violations));
        return List.copyOf(violations);
    }

    private static void lintMessage(Descriptor message, List<Violation> violations) {
        if (!PASCAL_CASE.matcher(message.getName()).matches()) {
            violations.add(new Violation("MESSAGE_PASCAL_CASE", message.getFullName()));
        }
        for (FieldDescriptor field : message.getFields()) {
            if (!SNAKE_CASE.matcher(field.getName()).matches()) {
                violations.add(new Violation("FIELD_SNAKE_CASE", field.getFullName()));
            }
        }
        message.getEnumTypes().forEach(type -> lintEnum(type, violations));
        message.getNestedTypes().forEach(type -> lintMessage(type, violations));
    }

    private static void lintEnum(EnumDescriptor type, List<Violation> violations) {
        String prefix = upperSnake(type.getName()) + "_";
        EnumValueDescriptor zero = type.findValueByNumber(0);
        if (zero != null && !zero.getName().equals(prefix + "UNSPECIFIED")) {
            violations.add(new Violation("ENUM_ZERO_UNSPECIFIED", zero.getFullName()));
        }
        for (EnumValueDescriptor value : type.getValues()) {
            if (!value.getName().startsWith(prefix)) {
                violations.add(new Violation("ENUM_VALUE_PREFIX", value.getFullName()));
            }
        }
    }

    /** {@code "PaymentStatus"} to {@code "PAYMENT_STATUS"}. */
    static String upperSnake(String pascalCase) {
        return pascalCase.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase();
    }
}
