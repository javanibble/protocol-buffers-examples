package com.javanibble.module_10.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.protobuf.Descriptors.FileDescriptor;

import com.javanibble.events.SchemaLinter;
import com.javanibble.events.SchemaLinter.Violation;
import com.javanibble.events.v1.EventsProto;
import com.javanibble.legacy.LegacyCustomerProto;

/**
 * Module 10.4 lab – house rules for schemas, checked from descriptors in a unit test.
 * <ul>
 *   <li>protoc accepts names in any style; a linter keeps a team's schemas consistent.</li>
 *   <li>Descriptors (Module 8.1) give the linter the schema exactly as protoc resolved it.</li>
 *   <li>A zero enum value named {@code ..._UNSPECIFIED} keeps "not set" apart from a real value (Module 1.4).</li>
 *   <li>Enum values are scoped like their enum, not inside it (C++ rules), so each needs the enum's name as a prefix.</li>
 *   <li>A versioned package ({@code .v1}) leaves room for a {@code .v2} beside it (Module 6).</li>
 * </ul>
 * Tools such as buf lint do this across a whole repository; a test like this one is the smallest version.
 */
class SchemaRulesTest {

    private static final List<Violation> LEGACY = SchemaLinter.lint(LegacyCustomerProto.getDescriptor());

    @Test
    void theEventsSchemaFollowsEveryRule() {
        assertEquals(List.of(), SchemaLinter.lint(EventsProto.getDescriptor()));
    }

    @Test
    void theLegacySchemaBreaksThem() {
        assertEquals(List.of(
                        "PACKAGE_VERSION: javanibble.legacy",
                        "ENUM_ZERO_UNSPECIFIED: javanibble.legacy.Status.ACTIVE",
                        "ENUM_VALUE_PREFIX: javanibble.legacy.Status.ACTIVE",
                        "ENUM_VALUE_PREFIX: javanibble.legacy.Status.CLOSED",
                        "MESSAGE_PASCAL_CASE: javanibble.legacy.customer_record",
                        "FIELD_SNAKE_CASE: javanibble.legacy.customer_record.firstName",
                        "ENUM_VALUE_PREFIX: javanibble.legacy.customer_record.Tier.GOLD"),
                LEGACY.stream().map(Violation::toString).toList());
    }

    @Test
    void oneValueCanBreakTwoRules() {
        List<String> rules = LEGACY.stream()
                .filter(violation -> violation.element().equals("javanibble.legacy.Status.ACTIVE"))
                .map(Violation::rule)
                .toList();

        assertEquals(List.of("ENUM_ZERO_UNSPECIFIED", "ENUM_VALUE_PREFIX"), rules);   // STATUS_UNSPECIFIED would fix both
    }

    @Test
    void nestedTypesAreCheckedToo() {
        assertTrue(LEGACY.contains(new Violation("ENUM_VALUE_PREFIX", "javanibble.legacy.customer_record.Tier.GOLD")));
    }

    @Test
    void mapEntriesFollowTheRules() {
        FileDescriptor events = EventsProto.getDescriptor();

        // map<string, string> headers is compiled to a nested message HeadersEntry with fields key and value
        assertEquals("HeadersEntry", events.findMessageTypeByName("EventEnvelope").getNestedTypes().getFirst().getName());
    }
}
