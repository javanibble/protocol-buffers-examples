package com.javanibble.module_04.section_02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.google.protobuf.Duration;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.Timestamps;
import org.junit.jupiter.api.Test;

import com.javanibble.audit.AuditDetails;
import com.javanibble.audit.AuditLog;
import com.javanibble.audit.TimeConversions;
import com.javanibble.audit.v1.AuditEvent;
import com.javanibble.audit.v1.TokenIssued;
import com.javanibble.module_04.support.TestClock;

/**
 * Module 4.2 lab – {@code google.protobuf.Duration}: a signed length of time.
 * <ul>
 *   <li>A Duration is {@code seconds} plus {@code nanos}, where both must have the same sign.</li>
 *   <li>Its text form is seconds with an {@code s}: {@code "1.500s"}, {@code "3600s"}.</li>
 *   <li>A day is exactly 86,400 seconds: Duration knows nothing of calendars or time zones.</li>
 *   <li>{@code java.time.Duration} stores negatives differently, so convert with care.</li>
 * </ul>
 * Timestamp + Duration = Timestamp, and Timestamp - Timestamp = Duration, just like Instant and java.time.Duration.
 */
class DurationTest {

    @Test
    void secondsAndNanos() {
        Duration duration = Durations.fromMillis(1_500);

        assertEquals(1, duration.getSeconds());
        assertEquals(500_000_000, duration.getNanos());
        assertEquals("1.500s", Durations.toString(duration));
    }

    @Test
    void parseTheTextForm() throws Exception {
        assertEquals(Durations.fromMinutes(90), Durations.parse("5400s"));
        assertEquals(86_400, Durations.fromDays(1).getSeconds());                    // no daylight saving here
    }

    @Test
    void negativeDurationsHaveTwoNegativeParts() {
        Duration minusOneAndAHalf = Durations.fromMillis(-1_500);

        assertEquals(-1, minusOneAndAHalf.getSeconds());
        assertEquals(-500_000_000, minusOneAndAHalf.getNanos());
    }

    @Test
    void javaTimeStoresNegativesDifferently() {
        java.time.Duration javaDuration = java.time.Duration.ofMillis(-1_500);

        assertEquals(-2, javaDuration.getSeconds());                                // -2s ...
        assertEquals(500_000_000, javaDuration.getNano());                           // ... + 0.5s
        assertEquals(Durations.fromMillis(-1_500), TimeConversions.toProtoDuration(javaDuration));
        assertEquals(javaDuration, TimeConversions.toJavaDuration(Durations.fromMillis(-1_500)));
    }

    @Test
    void mixedSignsAreInvalid() {
        Duration invalid = Duration.newBuilder().setSeconds(1).setNanos(-1).build();     // builds fine

        assertFalse(Durations.isValid(invalid));
        var e = assertThrows(IllegalArgumentException.class, () -> TimeConversions.toJavaDuration(invalid));
        assertTrue(e.getMessage().endsWith("Nanos must have the same sign as seconds"));
    }

    @Test
    void addADurationToATimestamp() {
        var issuedAt = TimeConversions.toTimestamp(TestClock.START);

        var expiresAt = Timestamps.add(issuedAt, Durations.fromHours(1));

        assertEquals("2026-03-01T10:00:00Z", Timestamps.toString(expiresAt));
    }

    @Test
    void durationsInsideDetailMessages() {
        AuditLog log = new AuditLog(TestClock.start());
        TokenIssued detail = TokenIssued.newBuilder()
                .setClientId("fintech-app")
                .addAllScopes(List.of("accounts", "payments"))
                .setExpiresIn(Durations.fromHours(1))
                .build();

        AuditEvent event = log.record("fintech-app", "token.issued", Durations.fromMillis(42), detail, Map.of());

        assertEquals("0.042s", Durations.toString(event.getLatency()));
        assertEquals("token for fintech-app [accounts, payments], expires in 3600s", AuditDetails.describe(event));
    }
}
