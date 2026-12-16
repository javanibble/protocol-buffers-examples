package com.javanibble.module_04.section_01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.google.protobuf.Empty;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Durations;
import com.google.protobuf.util.Timestamps;
import org.junit.jupiter.api.Test;

import com.javanibble.audit.AuditLog;
import com.javanibble.audit.TimeConversions;
import com.javanibble.audit.v1.AuditEvent;
import com.javanibble.module_04.support.TestClock;

/**
 * Module 4.1 lab – {@code google.protobuf.Timestamp}: a point in time.
 * <ul>
 *   <li>A Timestamp is {@code seconds} since the Unix epoch plus {@code nanos}, always in UTC, like {@link Instant}.</li>
 *   <li>{@code Timestamps} (protobuf-java-util) formats and parses RFC 3339, compares and validates.</li>
 *   <li>The message accepts invalid values; only {@code Timestamps.checkValid} catches them.</li>
 *   <li>Valid timestamps run from year 0001 to 9999.</li>
 * </ul>
 * Convert to {@code Instant} at the edge and keep {@code java.time} in your own code.
 */
class TimestampTest {

    @Test
    void secondsAndNanosSinceTheEpoch() {
        Timestamp timestamp = TimeConversions.toTimestamp(Instant.parse("2026-03-01T09:00:00.250Z"));

        assertEquals(1_772_355_600L, timestamp.getSeconds());
        assertEquals(250_000_000, timestamp.getNanos());
    }

    @Test
    void rfc3339TextForm() throws Exception {
        Timestamp timestamp = TimeConversions.toTimestamp(TestClock.START);

        assertEquals("2026-03-01T09:00:00Z", Timestamps.toString(timestamp));          // always UTC, "Z"
        assertEquals(timestamp, Timestamps.parse("2026-03-01T10:00:00+01:00"));       // an offset is converted
    }

    @Test
    void theRoundTripThroughInstantIsExact() {
        Instant instant = Instant.parse("2026-03-01T09:00:00.123456789Z");

        assertEquals(instant, TimeConversions.toInstant(TimeConversions.toTimestamp(instant)));
    }

    @Test
    void theMessageAcceptsInvalidValues() {
        Timestamp invalid = Timestamp.newBuilder().setSeconds(0).setNanos(1_000_000_000).build();   // builds fine

        assertFalse(Timestamps.isValid(invalid));
        assertThrows(IllegalArgumentException.class, () -> TimeConversions.toInstant(invalid));
    }

    @Test
    void theRangeEndsInTheYear9999() {
        Instant tooLate = Instant.parse("+10000-01-01T00:00:00Z");                   // fine for java.time

        assertThrows(IllegalArgumentException.class, () -> TimeConversions.toTimestamp(tooLate));
        assertEquals("9999-12-31T23:59:59.999999999Z", Timestamps.toString(Timestamps.MAX_VALUE));
    }

    @Test
    void timestampsAreNotComparable() {
        Timestamp earlier = Timestamps.fromSeconds(100);
        Timestamp later = Timestamps.fromSeconds(200);

        assertFalse(Comparable.class.isAssignableFrom(Timestamp.class));            // use the helpers instead
        assertTrue(Timestamps.compare(earlier, later) < 0);
        assertEquals(List.of(earlier, later), List.of(later, earlier).stream().sorted(Timestamps.comparator()).toList());
        assertEquals(Durations.fromSeconds(100), Timestamps.between(earlier, later));
    }

    @Test
    void theLogStampsEventsWithItsClock() {
        TestClock clock = TestClock.start();
        AuditLog log = new AuditLog(clock);

        AuditEvent first = log.record("cus-1001", "logout", Durations.ZERO, Empty.getDefaultInstance(), Map.of());
        clock.advance(Duration.ofMinutes(5));
        AuditEvent second = log.record("cus-1001", "logout", Durations.ZERO, Empty.getDefaultInstance(), Map.of());

        assertEquals("2026-03-01T09:00:00Z", Timestamps.toString(first.getOccurredAt()));
        assertEquals("2026-03-01T09:05:00Z", Timestamps.toString(second.getOccurredAt()));
        assertInstanceOf(Timestamp.class, second.getOccurredAt());
    }

    @Test
    void queryByTime() {
        TestClock clock = TestClock.start();
        AuditLog log = new AuditLog(clock);
        log.record("cus-1001", "login.succeeded", Durations.ZERO, Empty.getDefaultInstance(), Map.of());
        clock.advance(Duration.ofHours(1));
        log.record("cus-1001", "logout", Durations.ZERO, Empty.getDefaultInstance(), Map.of());

        List<AuditEvent> firstHalfHour = log.between(TestClock.START, TestClock.START.plus(Duration.ofMinutes(30)));

        assertEquals(List.of("login.succeeded"), firstHalfHour.stream().map(AuditEvent::getAction).toList());
    }
}
