package com.javanibble.module_04.section_04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.protobuf.Empty;
import com.google.protobuf.Struct;
import com.google.protobuf.Value;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.Structs;
import com.google.protobuf.util.Values;
import org.junit.jupiter.api.Test;

import com.javanibble.audit.AuditLog;
import com.javanibble.audit.v1.AuditEvent;
import com.javanibble.module_04.support.TestClock;

/**
 * Module 4.4 lab – {@code google.protobuf.Struct} and {@code Value}: JSON-shaped data without a schema.
 * <ul>
 *   <li>A {@code Struct} is a {@code map<string, Value>}; a {@code Value} is a oneof of null, number, string, bool,
 *       struct and list.</li>
 *   <li>{@code Values} and {@code Structs} (protobuf-java-util) build them in one line.</li>
 *   <li>Every number is a {@code double}, as in JSON, so large longs lose precision.</li>
 * </ul>
 * Use Struct for data you only pass along or display, such as request context. Give anything you compute with a real
 * message type.
 */
class StructTest {

    @Test
    void contextBecomesAStruct() {
        AuditLog log = new AuditLog(TestClock.start());

        AuditEvent event = log.record("cus-1001", "logout", Durations.ZERO, Empty.getDefaultInstance(),
                Map.of("ip", "203.0.113.7", "mfa", true, "attempt", 3));

        Struct context = event.getContext();
        assertEquals("203.0.113.7", context.getFieldsOrThrow("ip").getStringValue());
        assertEquals(true, context.getFieldsOrThrow("mfa").getBoolValue());
        assertEquals(3.0, context.getFieldsOrThrow("attempt").getNumberValue());    // the int became a double
    }

    @Test
    void aValueIsAOneof() {
        assertEquals(Value.KindCase.STRING_VALUE, Values.of("EUR").getKindCase());
        assertEquals(Value.KindCase.NUMBER_VALUE, Values.of(42).getKindCase());
        assertEquals(Value.KindCase.NULL_VALUE, Values.ofNull().getKindCase());
        assertEquals(Value.KindCase.KIND_NOT_SET, Value.getDefaultInstance().getKindCase());
    }

    @Test
    void nullIsAValueToo() {
        Map<String, Object> context = new HashMap<>();
        context.put("user_agent", null);
        AuditLog log = new AuditLog(TestClock.start());

        AuditEvent event = log.record("cus-1001", "logout", Durations.ZERO, Empty.getDefaultInstance(), context);

        assertEquals(Value.KindCase.NULL_VALUE, event.getContext().getFieldsOrThrow("user_agent").getKindCase());
    }

    @Test
    void nestedStructsAndLists() {
        Struct device = Structs.of(
                "os", Values.of("iOS"),
                "screens", Values.of(List.of(Values.of(1), Values.of(2))),
                "location", Values.of(Structs.of("country", Values.of("NL"))));

        assertEquals(2, device.getFieldsOrThrow("screens").getListValue().getValuesCount());
        assertEquals("NL", device.getFieldsOrThrow("location").getStructValue()
                .getFieldsOrThrow("country").getStringValue());
    }

    @Test
    void largeNumbersLosePrecision() {
        long accountNumber = 9_007_199_254_740_993L;                          // 2^53 + 1

        Value value = Values.of(accountNumber);                              // stored as a double

        assertNotEquals(accountNumber, (long) value.getNumberValue());       // came back as 2^53
        // send ids as strings, in a Struct as in JSON
    }

    @Test
    void anUnsupportedValueIsRejectedAndNothingIsLogged() {
        AuditLog log = new AuditLog(TestClock.start());

        var e = assertThrows(IllegalArgumentException.class, () -> log.record("cus-1001", "logout",
                Durations.ZERO, Empty.getDefaultInstance(), Map.of("since", TestClock.START)));

        assertEquals("context value for since is a Instant", e.getMessage());
        assertEquals(0, log.events().size());
    }
}
